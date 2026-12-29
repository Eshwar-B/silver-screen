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
    /** All theatres, or those of one city. */
    @GetMapping
    public List<theatreResponseDto> getAll(@RequestParam(required=false) String city){
        return city==null?theatreService.getAll():theatreService.getByCity(city);
    }
    @PutMapping("/{id}")
    public theatreResponseDto update(@PathVariable Long id, @Valid @RequestBody theatreCreateRequestDto req){return theatreService.update(id,req);}
    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@PathVariable Long id){theatreService.remove(id);}
    @GetMapping("/{id}")
    public theatreResponseDto getById(@PathVariable Long id){return theatreService.getById(id);}
}
