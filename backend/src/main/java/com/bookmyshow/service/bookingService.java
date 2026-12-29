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
import jakarta.persistence.OptimisticLockException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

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
    private static final int SEAT_LOCK_MINUTES = 10;
    private static final int MAX_SEATS = 10;

    private final bookingRepository bookingRepository;
    private final bookingSeatRepository bookingSeatRepository;
    private final showRepository showRepository;
    private final seatRepository seatRepository;
    private final showSeatInventoryRepository inventoryRepository;
    private final userRepository userRepository;
    private final BookingEventProducer eventProducer;

    public bookingService(bookingRepository bookingRepository,
                          bookingSeatRepository bookingSeatRepository,
                          showRepository showRepository,
                          seatRepository seatRepository,
                          showSeatInventoryRepository inventoryRepository,
                          userRepository userRepository,
                          BookingEventProducer eventProducer) {
        this.bookingRepository = bookingRepository;
        this.bookingSeatRepository = bookingSeatRepository;
        this.showRepository = showRepository;
        this.seatRepository = seatRepository;
        this.inventoryRepository = inventoryRepository;
        this.userRepository = userRepository;
        this.eventProducer = eventProducer;
    }

    /**
     * RETRYABLE: If two users pick the same seat simultaneously,
     * ObjectOptimisticLockingFailureException is thrown at commit.
     * Spring Retry transparently retries up to 3 times with 200ms backoff.
     */
    @Transactional
    @Retryable(
            retryFor = {ObjectOptimisticLockingFailureException.class, OptimisticLockException.class},
            maxAttempts = 3,
            backoff = @Backoff(delay = 200, multiplier = 2)
    )
    public bookingResponseDto initiateBooking(String userEmail, bookingRequestDto request) {
        log.info("Initiating booking for user={} show={} seats={}", userEmail, request.getShowId(), request.getSeatIds());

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
            throw new IllegalStateException("Show is not available for booking");
        }
        if (!show.getShowStartTime().isAfter(IndiaTime.now())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This show has already started");
        }

        List<seatEntity> seats = seatRepository.findAllById(request.getSeatIds());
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

        log.info("Booking initiated: ref={} user={} total={}", savedBooking.getBookingReference(), userEmail, totalAmount);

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

        return toDto(savedBooking, show, seats, seatLabels);
    }

    @Transactional
    public bookingResponseDto cancelBooking(String userEmail, Long bookingId) {
        bookingEntity booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new BookingNotFoundException("Booking not found: " + bookingId));

        if (!booking.getUser().getEmail().equals(userEmail)) {
            throw new org.springframework.security.access.AccessDeniedException("Not your booking");
        }

        if (booking.getBookingStatus() == bookingStatusEnum.CANCELLED) {
            throw new IllegalStateException("Booking already cancelled");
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

        booking.setBookingStatus(bookingStatusEnum.CANCELLED);
        bookingRepository.save(booking);

        eventProducer.publishBookingCancelled(new BookingCancelledEvent(
                booking.getId(), booking.getBookingReference(),
                booking.getUser().getEmail(), booking.getUser().getName(), LocalDateTime.now()
        ));

        log.info("Booking cancelled: ref={}", booking.getBookingReference());
        showEntity show = booking.getShow();
        List<seatEntity> seats = bookingSeats.stream().map(bookingSeatEntity::getSeat).toList();
        List<String> seatLabels = seats.stream()
                .map(s -> s.getSeatRow() + s.getSeatNumber()).toList();
        return toDto(booking, show, seats, seatLabels);
    }

    @Transactional(readOnly = true)
    public List<bookingResponseDto> getUserBookings(String userEmail) {
        userEntity user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));
        List<bookingEntity> bookings = bookingRepository.findByUserIdOrderByBookedAtDesc(user.getId());
        return bookings.stream().map(booking -> {
            List<bookingSeatEntity> bookingSeats = bookingSeatRepository.findByBookingId(booking.getId());
            List<seatEntity> seats = bookingSeats.stream().map(bookingSeatEntity::getSeat).toList();
            List<String> labels = seats.stream().map(s -> s.getSeatRow() + s.getSeatNumber()).toList();
            return toDto(booking, booking.getShow(), seats, labels);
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
        List<seatEntity> seats = bookingSeats.stream().map(bookingSeatEntity::getSeat).toList();
        List<String> labels = seats.stream().map(s -> s.getSeatRow() + s.getSeatNumber()).toList();
        return toDto(booking, booking.getShow(), seats, labels);
    }

    private BigDecimal calculateSeatPrice(BigDecimal basePrice, seatTypeEnum type) {
        return switch (type) {
            case REGULAR  -> basePrice;
            case PREMIUM  -> basePrice.multiply(new BigDecimal("1.5"));
            case RECLINER -> basePrice.multiply(new BigDecimal("2.0"));
        };
    }

    private bookingResponseDto toDto(bookingEntity booking, showEntity show,
                                     List<seatEntity> seats, List<String> seatLabels) {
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
