package com.bookmyshow.controller;

import com.bookmyshow.dto.ScreenNameDto;
import com.bookmyshow.dto.screenCreateRequestDto;
import com.bookmyshow.dto.screenResponseDto;
import com.bookmyshow.dto.seatAvailabilityDto;
import com.bookmyshow.service.screenService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/screens")
public class screenController {

    private final screenService screenService;

    public screenController(screenService screenService) {
        this.screenService = screenService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public screenResponseDto create(@Valid @RequestBody screenCreateRequestDto request) {
        return screenService.createScreen(request);
    }

    @GetMapping
    public List<screenResponseDto> getByTheatre(@RequestParam Long theatreId) {
        return screenService.getByTheatre(theatreId);
    }

    /** Only the name: the seats are already made, and people may have booked them. */
    @PutMapping("/{id}")
    public screenResponseDto rename(@PathVariable Long id, @Valid @RequestBody ScreenNameDto request) {
        return screenService.rename(id, request.name());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@PathVariable Long id) {
        screenService.remove(id);
    }

    @GetMapping("/{screenId}/shows/{showId}/seats")
    public List<seatAvailabilityDto> getSeatAvailability(@PathVariable Long screenId,
                                                         @PathVariable Long showId) {
        return screenService.getSeatAvailability(showId, screenId);
    }
}
