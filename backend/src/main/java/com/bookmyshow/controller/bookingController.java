package com.bookmyshow.controller;

import com.bookmyshow.dto.bookingRequestDto;
import com.bookmyshow.dto.bookingResponseDto;
import com.bookmyshow.service.bookingService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/bookings")
public class bookingController {

    private final bookingService bookingService;

    public bookingController(bookingService bookingService) {
        this.bookingService = bookingService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public bookingResponseDto initiateBooking(Authentication auth,
                                              @Valid @RequestBody bookingRequestDto request) {
        return bookingService.initiateBooking(auth.getName(), request);
    }

    @GetMapping
    public List<bookingResponseDto> getMyBookings(Authentication auth) {
        return bookingService.getUserBookings(auth.getName());
    }

    @GetMapping("/{id}")
    public bookingResponseDto getBooking(Authentication auth, @PathVariable Long id) {
        return bookingService.getBookingById(auth.getName(), id);
    }

    @DeleteMapping("/{id}/cancel")
    public bookingResponseDto cancelBooking(Authentication auth, @PathVariable Long id) {
        return bookingService.cancelBooking(auth.getName(), id);
    }
}
