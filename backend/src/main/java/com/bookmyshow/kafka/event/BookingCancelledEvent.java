package com.bookmyshow.kafka.event;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record BookingCancelledEvent(
        Long bookingId,
        String bookingReference,
        String userEmail,
        String userName,
        LocalDateTime cancelledAt,
        String movieTitle,
        LocalDateTime showStartTime,
        /** What goes back to the user; null when nothing was paid. */
        BigDecimal refundAmount
) {}
