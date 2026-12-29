package com.bookmyshow.controller;
import com.bookmyshow.dto.*;
import com.bookmyshow.service.theatreService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;
@RestController @RequestMapping("/theatres")
public class theatreController {
    private final theatreService theatreService;
    public theatreController(theatreService theatreService){this.theatreService=theatreService;}
    @PostMapping @ResponseStatus(HttpStatus.CREATED)
    public theatreResponseDto create(@Valid @RequestBody theatreCreateRequestDto req){return theatreService.create(req);}
    @GetMapping
    public List<theatreResponseDto> getByCity(@RequestParam String city){return theatreService.getByCity(city);}
    @GetMapping("/{id}")
    public theatreResponseDto getById(@PathVariable Long id){return theatreService.getById(id);}
}
