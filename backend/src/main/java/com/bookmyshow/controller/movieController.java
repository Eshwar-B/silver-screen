package com.bookmyshow.controller;

import com.bookmyshow.dto.*;
import com.bookmyshow.service.movieService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController @RequestMapping("/movies")
public class movieController {
    private final movieService movieService;
    public movieController(movieService movieService){this.movieService=movieService;}

    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public movieResponseDto create(@Valid @RequestBody movieCreateRequestDto req){return movieService.create(req);}

    @GetMapping
    public List<movieResponseDto> getAll(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String language,
            @RequestParam(required = false) String genre,
            @RequestParam(required = false) BigDecimal minRating,
            @RequestParam(required = false) String status) {
        if (search != null || language != null || genre != null || minRating != null || status != null) {
            return movieService.searchMovies(search, language, genre, minRating, status);
        }
        return movieService.getAllActive();
    }

    @GetMapping("/{id}")
    public movieResponseDto getById(@PathVariable Long id){return movieService.getById(id);}

    /** Replaces every field. Without "details" the saved cast and directors stay. */
    @PutMapping("/{id}")
    public movieResponseDto update(@PathVariable Long id, @Valid @RequestBody movieCreateRequestDto req){return movieService.update(id,req);}

    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@PathVariable Long id){movieService.remove(id);}
}
