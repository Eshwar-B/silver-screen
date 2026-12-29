package com.bookmyshow.controller;
import com.bookmyshow.dto.*;
import com.bookmyshow.security.TryLimiter;
import com.bookmyshow.service.authService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.time.Duration;
import java.util.Locale;
@RestController @RequestMapping("/auth")
public class authController {
    private static final Duration LOGIN_WINDOW=Duration.ofMinutes(15);
    private final authService authService;
    private final TryLimiter limiter;
    public authController(authService authService, TryLimiter limiter){this.authService=authService; this.limiter=limiter;}
    @PostMapping("/register") @ResponseStatus(HttpStatus.CREATED)
    public authResponseDto register(@Valid @RequestBody registerRequestDto req, HttpServletRequest http){
        limiter.take("register "+limiter.addressOf(http),20,Duration.ofHours(1));
        return authService.register(req);
    }
    /** Only failed logins count: 5 for one account and 30 in all, per visitor address. */
    @PostMapping("/login")
    public authResponseDto login(@Valid @RequestBody loginRequestDto req, HttpServletRequest http){
        String address="login "+limiter.addressOf(http);
        String account=address+" "+req.getEmail().trim().toLowerCase(Locale.ROOT);
        limiter.take(address,30,LOGIN_WINDOW);
        limiter.take(account,5,LOGIN_WINDOW);
        authResponseDto response=authService.login(req);
        limiter.giveBack(address);
        limiter.forget(account);
        return response;
    }
}
