package com.bookmyshow.service;

import com.bookmyshow.dto.paymentRequestDto;
import com.bookmyshow.dto.paymentResponseDto;
import com.bookmyshow.entity.*;
import com.bookmyshow.exception.BookingNotFoundException;
import com.bookmyshow.exception.SeatHoldExpiredException;
import com.bookmyshow.kafka.BookingEventProducer;
import com.bookmyshow.kafka.event.NotificationEvent;
import com.bookmyshow.kafka.event.PaymentCompletedEvent;
import com.bookmyshow.repository.bookingRepository;
import com.bookmyshow.repository.bookingSeatRepository;
import com.bookmyshow.repository.paymentRepository;
import com.bookmyshow.repository.showSeatInventoryRepository;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.retry.annotation.Retryable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * What the database knows about a payment. Each step is saved on its own, so a payment that
 * fails stays on record. Every step locks the booking first, so only one runs at a time.
 */
@Component
public class PaymentRecords {

    /** The hold lasts at least this long once paying starts, so it cannot run out in the middle. */
    private static final int MINUTES_TO_PAY = 2;

    private final paymentRepository payments;
    private final bookingRepository bookings;
    private final bookingSeatRepository bookingSeats;
    private final showSeatInventoryRepository inventory;
    private final BookingEventProducer events;

    public PaymentRecords(paymentRepository payments, bookingRepository bookings, bookingSeatRepository bookingSeats,
                          showSeatInventoryRepository inventory, BookingEventProducer events) {
        this.payments = payments;
        this.bookings = bookings;
        this.bookingSeats = bookingSeats;
        this.inventory = inventory;
        this.events = events;
    }

    /** Checks that the booking can be paid for, and records that paying has started. Returns the amount. */
    @Transactional
    public BigDecimal start(String userEmail, paymentRequestDto request) {
        bookingEntity booking = lockOwnBooking(userEmail, request.getBookingId());
        if (booking.getBookingStatus() == bookingStatusEnum.EXPIRED) throw holdExpired();
        if (booking.getBookingStatus() != bookingStatusEnum.INITIATED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This booking cannot be paid for: it is already " + booking.getBookingStatus().name().toLowerCase());
        }

        // Check before charging: the seats may have gone to someone else since they were locked
        LocalDateTime now = LocalDateTime.now();
        List<showSeatInventoryEntity> held = heldSeats(booking);
        if (!held.stream().allMatch(seat -> seat.isLockedBy(booking.getId(), now))) throw holdExpired();

        paymentEntity payment = payments.findByBookingId(booking.getId()).orElseGet(paymentEntity::new);
        if (payment.getId() != null && payment.getPaymentStatus() == paymentStatusEnum.PENDING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "A payment for this booking is already running. Look under My bookings in a minute.");
        }
        payment.setBooking(booking);
        payment.setPaymentMethod(request.getPaymentMethod());
        payment.setAmount(booking.getTotalAmount());
        payment.setPaymentStatus(paymentStatusEnum.PENDING);
        payments.save(payment);

        LocalDateTime longEnough = now.plusMinutes(MINUTES_TO_PAY);
        held.stream().filter(seat -> seat.getLockExpiresAt().isBefore(longEnough))
                .forEach(seat -> seat.setLockExpiresAt(longEnough));
        return booking.getTotalAmount();
    }

    /** Confirms the booking. Empty if its seats were lost meanwhile: the money then goes back. */
    @Transactional
    @Retryable(retryFor = ConcurrencyFailureException.class) // the money is taken, so this must be saved
    public Optional<paymentResponseDto> succeeded(Long bookingId, String transactionReference) {
        bookingEntity booking = bookings.findForUpdate(bookingId).orElseThrow();
        paymentEntity payment = payments.findByBookingId(bookingId).orElseThrow();
        payment.setTransactionReference(transactionReference);
        payment.setPaidAt(LocalDateTime.now());

        List<showSeatInventoryEntity> held = heldSeats(booking);
        if (booking.getBookingStatus() != bookingStatusEnum.INITIATED
                || !held.stream().allMatch(seat -> seat.isHeldBy(bookingId))) {
            payment.setPaymentStatus(paymentStatusEnum.REFUND_PENDING);
            return Optional.empty();
        }

        payment.setPaymentStatus(paymentStatusEnum.SUCCESS);
        booking.setBookingStatus(bookingStatusEnum.CONFIRMED);
        held.forEach(seat -> {
            seat.setStatus(seatInventoryStatusEnum.BOOKED);
            seat.setLockExpiresAt(null);
        });

        userEntity user = booking.getUser();
        showEntity show = booking.getShow();
        events.publishPaymentCompleted(new PaymentCompletedEvent(payment.getId(), bookingId,
                booking.getBookingReference(), user.getEmail(), user.getName(), payment.getPaymentMethod().name(),
                transactionReference, payment.getAmount(), payment.getPaidAt(),
                show.getMovie().getTitle(), show.getScreen().getTheatre().getName(), show.getScreen().getName(), show.getShowStartTime(),
                held.stream().map(row -> row.getSeat().getSeatRow() + row.getSeat().getSeatNumber()).toList()));
        events.publishNotification(new NotificationEvent("PAYMENT_SUCCESS", user.getEmail(), user.getName(),
                "Payment Successful - " + booking.getBookingReference(),
                "Your payment of ₹" + payment.getAmount() + " was successful. Enjoy the show!", LocalDateTime.now()));
        return Optional.of(toDto(payment, booking));
    }

    /** The booking stays open, so its owner can try again while the seats are held. */
    @Transactional
    public void failed(Long bookingId) {
        bookings.findForUpdate(bookingId).orElseThrow();
        payments.findByBookingId(bookingId).orElseThrow().setPaymentStatus(paymentStatusEnum.FAILED);
    }

    @Transactional(readOnly = true)
    public paymentResponseDto find(String userEmail, Long bookingId) {
        // Check the owner first, so nobody else can tell whether the booking is paid
        bookingEntity booking = requireOwner(userEmail, bookings.findById(bookingId), bookingId);
        paymentEntity payment = payments.findByBookingId(bookingId)
                .orElseThrow(() -> new BookingNotFoundException("Payment not found for booking: " + bookingId));
        return toDto(payment, booking);
    }

    private bookingEntity lockOwnBooking(String userEmail, Long bookingId) {
        return requireOwner(userEmail, bookings.findForUpdate(bookingId), bookingId);
    }

    private static bookingEntity requireOwner(String userEmail, Optional<bookingEntity> found, Long bookingId) {
        bookingEntity booking = found.orElseThrow(() -> new BookingNotFoundException("Booking not found: " + bookingId));
        if (!booking.getUser().getEmail().equals(userEmail)) {
            throw new AccessDeniedException("Not your booking");
        }
        return booking;
    }

    private List<showSeatInventoryEntity> heldSeats(bookingEntity booking) {
        List<Long> seatIds = bookingSeats.findByBookingId(booking.getId()).stream().map(s -> s.getSeat().getId()).toList();
        return inventory.findByShowIdAndSeatIdIn(booking.getShow().getId(), seatIds);
    }

    private static SeatHoldExpiredException holdExpired() {
        return new SeatHoldExpiredException("Your seat hold has expired. Please choose your seats again.");
    }

    private static paymentResponseDto toDto(paymentEntity payment, bookingEntity booking) {
        paymentResponseDto dto = new paymentResponseDto();
        dto.setId(payment.getId());
        dto.setBookingId(booking.getId());
        dto.setBookingReference(booking.getBookingReference());
        dto.setPaymentMethod(payment.getPaymentMethod());
        dto.setPaymentStatus(payment.getPaymentStatus());
        dto.setTransactionReference(payment.getTransactionReference());
        dto.setAmount(payment.getAmount());
        dto.setPaidAt(payment.getPaidAt());
        return dto;
    }
}
