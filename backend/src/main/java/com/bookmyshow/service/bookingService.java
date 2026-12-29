package com.bookmyshow.service;

import com.bookmyshow.designpattern.builder.BookingBuilder;
import com.bookmyshow.dto.bookingRequestDto;
import com.bookmyshow.dto.bookingResponseDto;
import com.bookmyshow.entity.*;
import com.bookmyshow.exception.BookingNotFoundException;
import com.bookmyshow.exception.ResourceNotFoundException;
import com.bookmyshow.exception.SeatAlreadyBookedException;
import com.bookmyshow.kafka.BookingEventProducer;
import com.bookmyshow.kafka.event.BookingCancelledEvent;
import com.bookmyshow.kafka.event.BookingCreatedEvent;
import com.bookmyshow.repository.*;
import com.bookmyshow.util.IndiaTime;
import com.bookmyshow.util.Masked;
import jakarta.persistence.OptimisticLockException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * WHY OPTIMISTIC LOCKING over pessimistic?
 * - In a ticket-booking system, seat conflicts are RARE (most users pick different seats).
 * - Pessimistic locking holds DB locks for the entire transaction, killing throughput under load.
 * - Optimistic locking (@Version) detects conflicts at commit time with ZERO lock overhead.
 * - On conflict, we retry with backoff — transparent to the user and far more scalable.
 * - This is identical to how BookMyShow, Ticketmaster handle concurrent seat selection.
 */
@Service
public class bookingService {

    private static final Logger log = LoggerFactory.getLogger(bookingService.class);
    static final int SEAT_LOCK_MINUTES = 10;
    static final int REFUND_HOURS = 2;
    private static final int MAX_SEATS = 10;

    private final bookingRepository bookingRepository;
    private final bookingSeatRepository bookingSeatRepository;
    private final showRepository showRepository;
    private final seatRepository seatRepository;
    private final showSeatInventoryRepository inventoryRepository;
    private final userRepository userRepository;
    private final paymentRepository paymentRepository;
    private final BookingEventProducer eventProducer;

    public bookingService(bookingRepository bookingRepository,
                          bookingSeatRepository bookingSeatRepository,
                          showRepository showRepository,
                          seatRepository seatRepository,
                          showSeatInventoryRepository inventoryRepository,
                          userRepository userRepository,
                          paymentRepository paymentRepository,
                          BookingEventProducer eventProducer) {
        this.bookingRepository = bookingRepository;
        this.bookingSeatRepository = bookingSeatRepository;
        this.showRepository = showRepository;
        this.seatRepository = seatRepository;
        this.inventoryRepository = inventoryRepository;
        this.userRepository = userRepository;
        this.paymentRepository = paymentRepository;
        this.eventProducer = eventProducer;
    }

    /**
     * RETRYABLE: If two users pick the same seat simultaneously,
     * one of them gets a ConcurrencyFailureException at commit.
     * Spring Retry transparently retries up to 3 times with 200ms backoff.
     */
    @Transactional
    @Retryable(
            retryFor = {ConcurrencyFailureException.class, OptimisticLockException.class},
            maxAttempts = 3,
            backoff = @Backoff(delay = 200, multiplier = 2)
    )
    public bookingResponseDto initiateBooking(String userEmail, bookingRequestDto request) {
        log.info("Initiating booking for user={} show={} seats={}", Masked.email(userEmail), request.getShowId(), request.getSeatIds());

        userEntity user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new UsernameNotFoundException("User not found: " + userEmail));

        // Otherwise one person could hold a whole theatre, with one booking or with many
        if (request.getSeatIds().size() > MAX_SEATS) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "You can book up to " + MAX_SEATS + " seats at a time");
        }
        long unpaid = bookingSeatRepository.countUnpaidSeats(user.getId(), LocalDateTime.now().minusMinutes(SEAT_LOCK_MINUTES));
        if (unpaid + request.getSeatIds().size() > MAX_SEATS) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You already hold " + unpaid
                    + (unpaid == 1 ? " seat that is" : " seats that are") + " not paid for, and " + MAX_SEATS
                    + " is the most. Cancel that booking under My bookings, or wait " + SEAT_LOCK_MINUTES + " minutes.");
        }

        showEntity show = showRepository.findById(request.getShowId())
                .orElseThrow(() -> new ResourceNotFoundException("Show not found: " + request.getShowId()));

        if (show.getStatus() != showStatusEnum.SCHEDULED) {
            throw showClosed();
        }
        if (!show.getShowStartTime().isAfter(IndiaTime.now())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This show has already started");
        }

        // Always in the same order, so two bookings cannot wait for each other's seats
        List<seatEntity> seats = seatRepository.findAllById(request.getSeatIds()).stream()
                .sorted(Comparator.comparing(seatEntity::getId)).toList();
        if (seats.size() != request.getSeatIds().size()) {
            throw new ResourceNotFoundException("One or more seats not found");
        }

        // Lock seats in inventory — OPTIMISTIC LOCKING happens here
        List<showSeatInventoryEntity> lockedInventory = new ArrayList<>();
        BigDecimal totalAmount = BigDecimal.ZERO;

        for (seatEntity seat : seats) {
            showSeatInventoryEntity inventory = inventoryRepository
                    .findByShowIdAndSeatId(show.getId(), seat.getId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Seat inventory not found for seat " + seat.getId()));

            // Release expired locks before checking
            if (inventory.getStatus() == seatInventoryStatusEnum.LOCKED
                    && inventory.getLockExpiresAt() != null
                    && inventory.getLockExpiresAt().isBefore(LocalDateTime.now())) {
                inventory.release();
            }

            if (inventory.getStatus() != seatInventoryStatusEnum.AVAILABLE) {
                throw new SeatAlreadyBookedException(
                        "Seat " + seat.getSeatRow() + seat.getSeatNumber() + " is not available");
            }

            inventory.setStatus(seatInventoryStatusEnum.LOCKED);
            inventory.setLockExpiresAt(LocalDateTime.now().plusMinutes(SEAT_LOCK_MINUTES));
            // @Version triggers optimistic lock check on save — concurrent requests fail here
            inventoryRepository.save(inventory);
            lockedInventory.add(inventory);

            // Price calculation: PREMIUM = 1.5x, RECLINER = 2x base price
            BigDecimal seatPrice = calculateSeatPrice(show.getBasePrice(), seat.getSeatType());
            totalAmount = totalAmount.add(seatPrice);
        }

        // Asked again, now that the seats are read: the show may have been cancelled since the first look.
        // If it is cancelled after this, the seats get a new version and this booking starts again.
        if (showRepository.findStatus(show.getId()) != showStatusEnum.SCHEDULED) throw showClosed();

        // BUILDER PATTERN: Construct booking aggregate
        bookingEntity booking = BookingBuilder.newBooking()
                .forUser(user)
                .forShow(show)
                .withTotalAmount(totalAmount)
                .withStatus(bookingStatusEnum.INITIATED)
                .build();

        bookingEntity savedBooking = bookingRepository.save(booking);

        // Record who holds each seat, so only this booking can pay for or release it
        lockedInventory.forEach(inventory -> inventory.setHeldByBookingId(savedBooking.getId()));

        // Save individual seat associations
        List<String> seatLabels = new ArrayList<>();
        for (int i = 0; i < seats.size(); i++) {
            seatEntity seat = seats.get(i);
            bookingSeatEntity bookingSeat = new bookingSeatEntity();
            bookingSeat.setBooking(savedBooking);
            bookingSeat.setSeat(seat);
            bookingSeat.setSeatPrice(calculateSeatPrice(show.getBasePrice(), seat.getSeatType()));
            bookingSeatRepository.save(bookingSeat);
            seatLabels.add(seat.getSeatRow() + seat.getSeatNumber());
        }

        log.info("Booking initiated: ref={} userId={} total={}", savedBooking.getBookingReference(), user.getId(), totalAmount);

        // OBSERVER PATTERN: Publish event — notification/audit consumers react independently
        eventProducer.publishBookingCreated(new BookingCreatedEvent(
                savedBooking.getId(),
                savedBooking.getBookingReference(),
                user.getId(),
                user.getEmail(),
                user.getName(),
                show.getId(),
                show.getMovie().getTitle(),
                show.getScreen().getTheatre().getName(),
                show.getShowStartTime(),
                seatLabels,
                totalAmount,
                LocalDateTime.now()
        ));

        bookingResponseDto response = toDto(savedBooking, show, seats);
        response.setSecondsToPay(SEAT_LOCK_MINUTES * 60L);
        return response;
    }

    @Transactional
    public bookingResponseDto cancelBooking(String userEmail, Long bookingId) {
        bookingEntity booking = bookingRepository.findForUpdate(bookingId)
                .orElseThrow(() -> new BookingNotFoundException("Booking not found: " + bookingId));

        if (!booking.getUser().getEmail().equals(userEmail)) {
            throw new org.springframework.security.access.AccessDeniedException("Not your booking");
        }

        BigDecimal refundAmount = null;
        switch (booking.getBookingStatus()) {
            case CANCELLED -> throw new ResponseStatusException(HttpStatus.CONFLICT, "This booking is already cancelled");
            case EXPIRED, FAILED -> throw new ResponseStatusException(HttpStatus.CONFLICT, "This booking is already closed");
            case CONFIRMED -> {
                if (IndiaTime.now().isAfter(booking.getShow().getShowStartTime().minusHours(REFUND_HOURS))) {
                    throw new ResponseStatusException(HttpStatus.CONFLICT,
                            "A paid booking can be cancelled until " + REFUND_HOURS + " hours before the show");
                }
                refundAmount = refund(booking);
            }
            case INITIATED -> { }
        }

        // Release only the seats this booking still holds; others may have been booked since
        List<bookingSeatEntity> bookingSeats = bookingSeatRepository.findByBookingId(bookingId);
        for (bookingSeatEntity bs : bookingSeats) {
            inventoryRepository.findByShowIdAndSeatId(booking.getShow().getId(), bs.getSeat().getId())
                    .filter(inv -> inv.isHeldBy(bookingId))
                    .ifPresent(inv -> {
                        inv.release();
                        inventoryRepository.save(inv);
                    });
        }

        markCancelled(booking, refundAmount);
        showEntity show = booking.getShow();
        List<seatEntity> seats = bookingSeats.stream().map(bookingSeatEntity::getSeat).toList();
        return toDto(booking, show, seats);
    }

    private static ResponseStatusException showClosed() {
        return new ResponseStatusException(HttpStatus.CONFLICT, "This show can no longer be booked");
    }

    /**
     * Cancels a show and all its bookings, and returns how many there were. Paid ones are refunded, whatever the
     * time. A booking made at the same moment either gets cancelled here or finds the show closed.
     */
    @Transactional
    @Retryable(retryFor = ConcurrencyFailureException.class, maxAttempts = 3, backoff = @Backoff(delay = 200, multiplier = 2))
    public int cancelShow(Long showId) {
        bookingRepository.findOpenForUpdate(showId); // same order as a payment: first the booking, then its seats
        inventoryRepository.releaseAll(showId, LocalDateTime.now());
        List<bookingEntity> open = bookingRepository.findOpenForUpdate(showId);

        showEntity show = showRepository.findById(showId)
                .orElseThrow(() -> new ResourceNotFoundException("Show not found: " + showId));
        if (show.getStatus() != showStatusEnum.SCHEDULED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This show is already closed");
        }
        if (!show.getShowStartTime().isAfter(IndiaTime.now())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This show has already started");
        }
        show.setStatus(showStatusEnum.CANCELLED);
        open.forEach(booking -> markCancelled(booking, refund(booking)));
        log.info("Show {} cancelled with {} bookings", showId, open.size());
        return open.size();
    }

    private void markCancelled(bookingEntity booking, BigDecimal refundAmount) {
        booking.setBookingStatus(bookingStatusEnum.CANCELLED);
        bookingRepository.save(booking);
        eventProducer.publishBookingCancelled(new BookingCancelledEvent(
                booking.getId(), booking.getBookingReference(),
                booking.getUser().getEmail(), booking.getUser().getName(), LocalDateTime.now(),
                booking.getShow().getMovie().getTitle(), booking.getShow().getShowStartTime(), refundAmount
        ));
        log.info("Booking cancelled: ref={}", booking.getBookingReference());
    }

    /** RefundService sends the money back once the cancellation is saved. Returns the amount, or null if nothing was paid. */
    private BigDecimal refund(bookingEntity booking) {
        return paymentRepository.findByBookingId(booking.getId())
                .filter(payment -> payment.getPaymentStatus() == paymentStatusEnum.SUCCESS)
                .map(payment -> {
                    payment.setPaymentStatus(paymentStatusEnum.REFUND_PENDING);
                    return payment.getAmount();
                }).orElse(null);
    }

    /** Newest first. Seats and payments are read for the whole page at once, not per booking. */
    @Transactional(readOnly = true)
    public List<bookingResponseDto> getUserBookings(String userEmail, int page, int size) {
        userEntity user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));
        List<bookingEntity> bookings = bookingRepository.findByUserIdOrderByBookedAtDescIdDesc(user.getId(), PageRequest.of(page, size));
        List<Long> ids = bookings.stream().map(bookingEntity::getId).toList();
        Map<Long, List<seatEntity>> seats = bookingSeatRepository.findByBookingIdIn(ids).stream()
                .collect(Collectors.groupingBy(s -> s.getBooking().getId(),
                        Collectors.mapping(bookingSeatEntity::getSeat, Collectors.toList())));
        Map<Long, paymentStatusEnum> payments = paymentRepository.findByBookingIdIn(ids).stream()
                .collect(Collectors.toMap(p -> p.getBooking().getId(), paymentEntity::getPaymentStatus));
        Map<Long, Long> secondsLeft = secondsToPay(bookings);
        return bookings.stream().map(booking -> {
            bookingResponseDto dto = toDto(booking, booking.getShow(), seats.getOrDefault(booking.getId(), List.of()));
            dto.setPaymentStatus(payments.get(booking.getId()));
            dto.setSecondsToPay(secondsLeft.get(booking.getId()));
            return dto;
        }).toList();
    }

    @Transactional(readOnly = true)
    public bookingResponseDto getBookingById(String userEmail, Long bookingId) {
        bookingEntity booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new BookingNotFoundException("Booking not found: " + bookingId));
        if (!booking.getUser().getEmail().equals(userEmail)) {
            throw new org.springframework.security.access.AccessDeniedException("Not your booking");
        }
        List<bookingSeatEntity> bookingSeats = bookingSeatRepository.findByBookingId(bookingId);
        bookingResponseDto dto = toDto(booking, booking.getShow(), bookingSeats.stream().map(bookingSeatEntity::getSeat).toList());
        paymentRepository.findByBookingId(bookingId).ifPresent(payment -> dto.setPaymentStatus(payment.getPaymentStatus()));
        dto.setSecondsToPay(secondsToPay(List.of(booking)).get(bookingId));
        return dto;
    }

    /** The website counts down from this. Seconds, because the visitor's clock may be wrong. */
    private Map<Long, Long> secondsToPay(List<bookingEntity> bookings) {
        List<bookingEntity> unpaid = bookings.stream().filter(b -> b.getBookingStatus() == bookingStatusEnum.INITIATED).toList();
        if (unpaid.isEmpty()) return Map.of();
        Map<Long, Long> seconds = new HashMap<>();
        for (Object[] hold : inventoryRepository.findHoldEnds(
                unpaid.stream().map(b -> b.getShow().getId()).collect(Collectors.toSet()),
                unpaid.stream().map(bookingEntity::getId).toList())) {
            long left = Duration.between(LocalDateTime.now(), (LocalDateTime) hold[1]).toSeconds();
            if (left > 0) seconds.put((Long) hold[0], left);
        }
        return seconds;
    }

    private BigDecimal calculateSeatPrice(BigDecimal basePrice, seatTypeEnum type) {
        return switch (type) {
            case REGULAR  -> basePrice;
            case PREMIUM  -> basePrice.multiply(new BigDecimal("1.5"));
            case RECLINER -> basePrice.multiply(new BigDecimal("2.0"));
        };
    }

    private bookingResponseDto toDto(bookingEntity booking, showEntity show, List<seatEntity> seats) {
        bookingResponseDto dto = new bookingResponseDto();
        dto.setId(booking.getId());
        dto.setBookingReference(booking.getBookingReference());
        dto.setShowId(show.getId());
        dto.setMovieTitle(show.getMovie().getTitle());
        dto.setTheatreName(show.getScreen().getTheatre().getName());
        dto.setScreenName(show.getScreen().getName());
        dto.setShowStartTime(show.getShowStartTime());
        dto.setShowEndTime(show.getShowEndTime());
        dto.setTotalAmount(booking.getTotalAmount());
        dto.setBookingStatus(booking.getBookingStatus());
        dto.setBookedAt(booking.getBookedAt());

        List<bookingResponseDto.SeatInfoDto> seatDtos = new ArrayList<>();
        for (seatEntity seat : seats) {
            bookingResponseDto.SeatInfoDto s = new bookingResponseDto.SeatInfoDto();
            s.setSeatId(seat.getId());
            s.setSeatRow(seat.getSeatRow());
            s.setSeatNumber(seat.getSeatNumber());
            s.setSeatType(seat.getSeatType().name());
            s.setPrice(calculateSeatPrice(show.getBasePrice(), seat.getSeatType()));
            seatDtos.add(s);
        }
        dto.setSeats(seatDtos);
        return dto;
    }
}
