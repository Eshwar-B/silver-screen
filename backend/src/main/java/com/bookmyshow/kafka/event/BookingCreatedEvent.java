package com.bookmyshow.kafka.event;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record BookingCreatedEvent(
        Long bookingId,
        String bookingReference,
        Long userId,
        String userEmail,
        String userName,
        Long showId,
        String movieTitle,
        String theatreName,
        LocalDateTime showStartTime,
        List<String> seatLabels,
        BigDecimal totalAmount,
        LocalDateTime createdAt
) {}
