package com.bookmyshow.kafka.event;

import java.time.LocalDateTime;

public record BookingCancelledEvent(
        Long bookingId,
        String bookingReference,
        String userEmail,
        String userName,
        LocalDateTime cancelledAt
) {}
