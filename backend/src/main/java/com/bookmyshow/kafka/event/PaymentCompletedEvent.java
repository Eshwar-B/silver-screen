package com.bookmyshow.kafka.event;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record PaymentCompletedEvent(
        Long paymentId,
        Long bookingId,
        String bookingReference,
        String userEmail,
        String userName,
        String paymentMethod,
        String transactionReference,
        BigDecimal amount,
        LocalDateTime paidAt,
        String movieTitle,
        String theatreName,
        String screenName,
        LocalDateTime showStartTime,
        List<String> seatLabels
) {}
