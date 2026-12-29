package com.bookmyshow.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ScreenNameDto(@NotBlank @Size(max = 80) String name) {}
