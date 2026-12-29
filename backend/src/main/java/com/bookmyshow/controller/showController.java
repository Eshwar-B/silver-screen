package com.bookmyshow.controller;
import com.bookmyshow.dto.*;
import com.bookmyshow.service.showService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;
@RestController @RequestMapping("/shows")
public class showController {
    private final showService showService;
    public showController(showService showService){this.showService=showService;}
    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public showResponseDto create(@Valid @RequestBody showCreateRequestDto req){return showService.create(req);}
    @GetMapping
    public List<showResponseDto> getUpcoming(@RequestParam(required=false) Long movieId){
        return movieId==null?showService.getUpcoming():showService.getUpcomingByMovie(movieId);
    }
    @GetMapping("/{id}")
    public showResponseDto getById(@PathVariable Long id){return showService.getById(id);}
}
