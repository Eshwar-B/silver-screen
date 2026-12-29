package com.bookmyshow.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** The part after # in a link that was sent by email. */
public record LinkTokenDto(@NotBlank @Size(max = 1000) String token) {}
