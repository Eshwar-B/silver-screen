package com.bookmyshow.kafka.event;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record PaymentCompletedEvent(
        Long paymentId,
        Long bookingId,
        String bookingReference,
        String userEmail,
        String userName,
        String paymentMethod,
        String transactionReference,
        BigDecimal amount,
        LocalDateTime paidAt
) {}
