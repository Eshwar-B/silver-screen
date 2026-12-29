package com.bookmyshow.dto;

import java.time.LocalDateTime;

/** What happened to a booking and when. A step that did not happen is null. */
public record BookingHistoryDto(
        LocalDateTime bookedAt,
        LocalDateTime paidAt,
        String paymentMethod,
        LocalDateTime cancelledAt
) {}
