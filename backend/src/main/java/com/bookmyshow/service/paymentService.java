package com.bookmyshow.service;

import com.bookmyshow.dto.paymentRequestDto;
import com.bookmyshow.dto.paymentResponseDto;
import com.bookmyshow.exception.PaymentFailedException;
import com.bookmyshow.exception.SeatHoldExpiredException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Optional;

/**
 * Pays for a booking: record the start, charge, record the result.
 * The charge runs outside any database transaction, so nothing stays locked while the
 * provider answers, and undoing a database change can never hide a payment.
 */
@Service
public class paymentService {

    private static final Logger log = LoggerFactory.getLogger(paymentService.class);

    private final PaymentRecords records;
    private final PaymentGateway gateway;
    private final RefundService refunds;

    public paymentService(PaymentRecords records, PaymentGateway gateway, RefundService refunds) {
        this.records = records;
        this.gateway = gateway;
        this.refunds = refunds;
    }

    public paymentResponseDto processPayment(String userEmail, paymentRequestDto request) {
        Long bookingId = request.getBookingId();
        BigDecimal amount = records.start(userEmail, request);

        String transactionReference;
        try {
            transactionReference = gateway.charge(request.getPaymentMethod(), bookingId, amount);
        } catch (PaymentFailedException e) {
            records.failed(bookingId);
            throw e;
        } catch (RuntimeException e) {
            log.error("Payment failed for booking {}", bookingId, e);
            records.failed(bookingId);
            throw new PaymentFailedException("The payment did not go through. Your seats are still held, so you can try again.");
        }

        Optional<paymentResponseDto> confirmed;
        try {
            confirmed = records.succeeded(bookingId, transactionReference);
        } catch (RuntimeException e) {
            log.error("Booking {} was charged (transaction {}) but could not be confirmed", bookingId, transactionReference, e);
            throw e;
        }
        return confirmed.orElseThrow(() -> {
            refunds.refundPending();
            return new SeatHoldExpiredException("Your seat hold ran out while paying. The money goes back to you.");
        });
    }

    public paymentResponseDto getPaymentByBookingId(String userEmail, Long bookingId) {
        return records.find(userEmail, bookingId);
    }
}
