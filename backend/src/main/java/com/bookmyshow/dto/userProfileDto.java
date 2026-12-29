package com.bookmyshow.dto;

import java.time.LocalDateTime;

public record userProfileDto(String name, String email, String role, LocalDateTime memberSince, long confirmedBookings,
                             boolean emailToConfirm) {
}
