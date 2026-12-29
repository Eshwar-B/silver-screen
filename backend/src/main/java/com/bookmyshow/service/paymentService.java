package com.bookmyshow.service;

import com.bookmyshow.designpattern.factory.PaymentStrategyFactory;
import com.bookmyshow.designpattern.strategy.PaymentStrategy;
import com.bookmyshow.dto.paymentRequestDto;
import com.bookmyshow.dto.paymentResponseDto;
import com.bookmyshow.entity.*;
import com.bookmyshow.exception.BookingNotFoundException;
import com.bookmyshow.exception.PaymentFailedException;
import com.bookmyshow.exception.SeatHoldExpiredException;
import com.bookmyshow.kafka.BookingEventProducer;
import com.bookmyshow.kafka.event.NotificationEvent;
import com.bookmyshow.kafka.event.PaymentCompletedEvent;
import com.bookmyshow.repository.bookingRepository;
import com.bookmyshow.repository.bookingSeatRepository;
import com.bookmyshow.repository.paymentRepository;
import com.bookmyshow.repository.showSeatInventoryRepository;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

/**
 * PaymentService uses:
 * - STRATEGY PATTERN: PaymentStrategy interface hides UPI/Card/Wallet differences
 * - FACTORY PATTERN: PaymentStrategyFactory selects the right strategy
 * - CIRCUIT BREAKER (Resilience4j): If payment gateway is down, fallback activates
 *   instead of cascading failures. After threshold failures, circuit OPENS and fast-fails.
 */
@Service
public class paymentService {

    private static final Logger log = LoggerFactory.getLogger(paymentService.class);

    private final paymentRepository paymentRepository;
    private final bookingRepository bookingRepository;
    private final bookingSeatRepository bookingSeatRepository;
    private final showSeatInventoryRepository inventoryRepository;
    private final PaymentStrategyFactory strategyFactory;
    private final BookingEventProducer eventProducer;

    public paymentService(paymentRepository paymentRepository,
                          bookingRepository bookingRepository,
                          bookingSeatRepository bookingSeatRepository,
                          showSeatInventoryRepository inventoryRepository,
                          PaymentStrategyFactory strategyFactory,
                          BookingEventProducer eventProducer) {
        this.paymentRepository = paymentRepository;
        this.bookingRepository = bookingRepository;
        this.bookingSeatRepository = bookingSeatRepository;
        this.inventoryRepository = inventoryRepository;
        this.strategyFactory = strategyFactory;
        this.eventProducer = eventProducer;
    }

    @Transactional
    @CircuitBreaker(name = "paymentService", fallbackMethod = "paymentFallback")
    @Retry(name = "paymentService")
    public paymentResponseDto processPayment(String userEmail, paymentRequestDto request) {
        log.info("Processing payment for booking={} method={}", request.getBookingId(), request.getPaymentMethod());

        bookingEntity booking = requireOwnBooking(userEmail, request.getBookingId());

        if (booking.getBookingStatus() != bookingStatusEnum.INITIATED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "This booking cannot be paid for: it is already " + booking.getBookingStatus().name().toLowerCase());
        }

        // Check before charging: the seats may have gone to someone else since they were locked
        List<showSeatInventoryEntity> heldSeats = requireHeldSeats(booking);

        // FACTORY + STRATEGY: Get the right payment processor without if/else chains
        PaymentStrategy strategy = strategyFactory.getStrategy(request.getPaymentMethod());

        paymentEntity payment = new paymentEntity();
        payment.setBooking(booking);
        payment.setPaymentMethod(request.getPaymentMethod());
        payment.setAmount(booking.getTotalAmount());
        payment.setPaymentStatus(paymentStatusEnum.PENDING);
        paymentEntity savedPayment = paymentRepository.save(payment);

        try {
            String txnRef = strategy.processPayment(booking.getId(), booking.getTotalAmount());

            savedPayment.setTransactionReference(txnRef);
            savedPayment.setPaymentStatus(paymentStatusEnum.SUCCESS);
            savedPayment.setPaidAt(LocalDateTime.now());
            paymentRepository.save(savedPayment);

            // Confirm booking and permanently book seats
            booking.setBookingStatus(bookingStatusEnum.CONFIRMED);
            bookingRepository.save(booking);

            // Transition seat status: LOCKED → BOOKED
            confirmSeatsBooked(heldSeats);

            log.info("Payment successful: booking={} txn={}", booking.getBookingReference(), txnRef);

            // OBSERVER: Emit events — notification and audit consumers react
            eventProducer.publishPaymentCompleted(new PaymentCompletedEvent(
                    savedPayment.getId(),
                    booking.getId(),
                    booking.getBookingReference(),
                    booking.getUser().getEmail(),
                    booking.getUser().getName(),
                    request.getPaymentMethod().name(),
                    txnRef,
                    booking.getTotalAmount(),
                    savedPayment.getPaidAt()
            ));

            eventProducer.publishNotification(new NotificationEvent(
                    "PAYMENT_SUCCESS",
                    booking.getUser().getEmail(),
                    booking.getUser().getName(),
                    "Payment Successful - " + booking.getBookingReference(),
                    "Your payment of ₹" + booking.getTotalAmount() + " was successful. Enjoy the show!",
                    LocalDateTime.now()
            ));

            return toDto(savedPayment, booking);

        } catch (Exception e) {
            log.error("Payment processing failed for booking={}: {}", booking.getBookingReference(), e.getMessage());
            savedPayment.setPaymentStatus(paymentStatusEnum.FAILED);
            paymentRepository.save(savedPayment);
            booking.setBookingStatus(bookingStatusEnum.FAILED);
            bookingRepository.save(booking);
            throw new PaymentFailedException("Payment failed: " + e.getMessage());
        }
    }

    /**
     * CIRCUIT BREAKER FALLBACK: Called only while the circuit is open, i.e. the payment
     * gateway is unavailable. Other errors reach the user with their own message.
     */
    public paymentResponseDto paymentFallback(String userEmail, paymentRequestDto request, CallNotPermittedException ex) {
        log.error("Payment circuit breaker OPEN - fallback for booking={}: {}",
                request.getBookingId(), ex.getMessage());
        throw new PaymentFailedException("Payment gateway temporarily unavailable. Please try again shortly.");
    }

    @Transactional(readOnly = true)
    public paymentResponseDto getPaymentByBookingId(String userEmail, Long bookingId) {
        // Check the owner first, so nobody else can tell whether the booking is paid
        bookingEntity booking = requireOwnBooking(userEmail, bookingId);
        paymentEntity payment = paymentRepository.findByBookingId(bookingId)
                .orElseThrow(() -> new BookingNotFoundException("Payment not found for booking: " + bookingId));
        return toDto(payment, booking);
    }

    private bookingEntity requireOwnBooking(String userEmail, Long bookingId) {
        bookingEntity booking = bookingRepository.findById(bookingId)
                .orElseThrow(() -> new BookingNotFoundException("Booking not found: " + bookingId));
        if (!booking.getUser().getEmail().equals(userEmail)) {
            throw new AccessDeniedException("Not your booking");
        }
        return booking;
    }

    /** Returns the booking's seats, or refuses if its lock on any of them has run out. */
    private List<showSeatInventoryEntity> requireHeldSeats(bookingEntity booking) {
        LocalDateTime now = LocalDateTime.now();
        return bookingSeatRepository.findByBookingId(booking.getId()).stream()
                .map(bs -> inventoryRepository
                        .findByShowIdAndSeatId(booking.getShow().getId(), bs.getSeat().getId())
                        .filter(inv -> inv.isLockedBy(booking.getId(), now))
                        .orElseThrow(() -> new SeatHoldExpiredException(
                                "Your seat hold has expired. Please choose your seats again.")))
                .toList();
    }

    private void confirmSeatsBooked(List<showSeatInventoryEntity> heldSeats) {
        // @Version makes this fail if another booking took a seat while the payment was running
        heldSeats.forEach(inv -> {
            inv.setStatus(seatInventoryStatusEnum.BOOKED);
            inv.setLockExpiresAt(null);
            inventoryRepository.save(inv);
        });
    }

    private paymentResponseDto toDto(paymentEntity payment, bookingEntity booking) {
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
