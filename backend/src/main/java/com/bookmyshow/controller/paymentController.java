package com.bookmyshow.controller;

import com.bookmyshow.dto.paymentRequestDto;
import com.bookmyshow.dto.paymentResponseDto;
import com.bookmyshow.service.paymentService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/payments")
public class paymentController {

    private final paymentService paymentService;

    public paymentController(paymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping
    public paymentResponseDto processPayment(Authentication auth,
                                             @Valid @RequestBody paymentRequestDto request) {
        return paymentService.processPayment(auth.getName(), request);
    }

    @GetMapping("/booking/{bookingId}")
    public paymentResponseDto getByBooking(Authentication auth, @PathVariable Long bookingId) {
        return paymentService.getPaymentByBookingId(auth.getName(), bookingId);
    }
}
