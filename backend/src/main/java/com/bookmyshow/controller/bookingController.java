package com.bookmyshow.controller;

import com.bookmyshow.dto.BookingHistoryDto;
import com.bookmyshow.dto.bookingRequestDto;
import com.bookmyshow.dto.bookingResponseDto;
import com.bookmyshow.mongo.BookingHistoryStore;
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
    private final BookingHistoryStore history;

    public bookingController(bookingService bookingService, BookingHistoryStore history) {
        this.bookingService = bookingService;
        this.history = history;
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

    @GetMapping("/{id}/history")
    public BookingHistoryDto getHistory(Authentication auth, @PathVariable Long id) {
        bookingService.getBookingById(auth.getName(), id); // refuses other people's bookings
        return history.find(id);
    }

    @DeleteMapping("/{id}/cancel")
    public bookingResponseDto cancelBooking(Authentication auth, @PathVariable Long id) {
        return bookingService.cancelBooking(auth.getName(), id);
    }
}
