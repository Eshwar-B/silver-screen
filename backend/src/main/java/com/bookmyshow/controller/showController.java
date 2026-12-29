package com.bookmyshow.controller;
import com.bookmyshow.dto.*;
import com.bookmyshow.service.bookingService;
import com.bookmyshow.service.showService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;
@RestController @RequestMapping("/shows")
public class showController {
    private final showService showService;
    private final bookingService bookingService;
    public showController(showService showService, bookingService bookingService){
        this.showService=showService; this.bookingService=bookingService;
    }
    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public showResponseDto create(@Valid @RequestBody showCreateRequestDto req){return showService.create(req);}
    @GetMapping
    public List<showResponseDto> getUpcoming(@RequestParam(required=false) Long movieId){
        return movieId==null?showService.getUpcoming():showService.getUpcomingByMovie(movieId);
    }
    @GetMapping("/{id}")
    public showResponseDto getById(@PathVariable Long id){return showService.getById(id);}
    /** Only while nobody has booked it. */
    @PutMapping("/{id}")
    public showResponseDto update(@PathVariable Long id, @Valid @RequestBody showCreateRequestDto req){return showService.update(id,req);}
    /** Cancels the show and its bookings. Payments go back within a minute. */
    @DeleteMapping("/{id}")
    public Map<String,Integer> cancel(@PathVariable Long id){return Map.of("cancelledBookings",bookingService.cancelShow(id));}
}
