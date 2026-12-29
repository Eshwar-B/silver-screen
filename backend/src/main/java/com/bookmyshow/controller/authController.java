package com.bookmyshow.controller;
import com.bookmyshow.dto.*;
import com.bookmyshow.service.authService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/auth")
public class authController {
    private final authService authService;
    public authController(authService authService){this.authService=authService;}
    @PostMapping("/register") @ResponseStatus(HttpStatus.CREATED)
    public authResponseDto register(@Valid @RequestBody registerRequestDto req){return authService.register(req);}
    @PostMapping("/login")
    public authResponseDto login(@Valid @RequestBody loginRequestDto req){return authService.login(req);}
}
