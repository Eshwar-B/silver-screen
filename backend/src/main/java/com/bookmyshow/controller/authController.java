package com.bookmyshow.controller;
import com.bookmyshow.service.userService;
import com.bookmyshow.mail.Mailer;
import com.bookmyshow.dto.*;
import com.bookmyshow.security.TryLimiter;
import com.bookmyshow.service.authService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.time.Duration;
import java.util.Locale;
import java.util.Map;
@RestController @RequestMapping("/auth")
public class authController {
    private static final Duration LOGIN_WINDOW=Duration.ofMinutes(15);
    private final authService authService;
    private final userService userService;
    private final Mailer mailer;
    private final TryLimiter limiter;
    public authController(authService authService, userService userService, Mailer mailer, TryLimiter limiter){
        this.authService=authService; this.userService=userService; this.mailer=mailer; this.limiter=limiter;
    }
    /** What this site can do, so that the website only offers what works. */
    @GetMapping("/features")
    public Map<String,Boolean> features(){return Map.of("emails",mailer.isOn());}
    /** The answer is the same with and without such an account. */
    @PostMapping("/forgot-password") @ResponseStatus(HttpStatus.ACCEPTED)
    public void forgotPassword(@Valid @RequestBody EmailAddressDto req, HttpServletRequest http){
        limiter.take("forgot "+limiter.addressOf(http),10,Duration.ofHours(1));
        limiter.take("forgot "+req.email().trim().toLowerCase(Locale.ROOT),3,Duration.ofHours(1));
        userService.sendResetLink(req.email());
    }
    @PostMapping("/reset-password")
    public authResponseDto resetPassword(@Valid @RequestBody PasswordResetDto req){return userService.resetPassword(req);}
    @PostMapping("/confirm-email") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void confirmEmail(@Valid @RequestBody LinkTokenDto req){userService.confirmEmail(req.token());}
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
