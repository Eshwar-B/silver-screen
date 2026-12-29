package com.bookmyshow.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PasswordResetDto(@NotBlank @Size(max = 1000) String token,
                               @NotBlank @Size(min = 8, max = 100) String newPassword) {}
