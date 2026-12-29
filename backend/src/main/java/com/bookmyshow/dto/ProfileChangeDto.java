package com.bookmyshow.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ProfileChangeDto(@NotBlank @Size(max = 100) String name) {}
