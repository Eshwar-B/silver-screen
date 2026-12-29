package com.bookmyshow.controller;

import com.bookmyshow.dto.PasswordChangeDto;
import com.bookmyshow.dto.ProfileChangeDto;
import com.bookmyshow.dto.authResponseDto;
import com.bookmyshow.dto.userProfileDto;
import com.bookmyshow.security.TryLimiter;
import com.bookmyshow.service.userService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;

@RestController
@RequestMapping("/users")
public class userController {

    private final userService userService;
    private final TryLimiter limiter;

    public userController(userService userService, TryLimiter limiter) {
        this.userService = userService;
        this.limiter = limiter;
    }

    /** The logged-in user's own details, for the account box in the menu bar. */
    @GetMapping("/me")
    public userProfileDto getMyProfile(Authentication auth) {
        return userService.getProfile(auth.getName());
    }

    @PutMapping("/me")
    public userProfileDto rename(Authentication auth, @Valid @RequestBody ProfileChangeDto request) {
        userService.rename(auth.getName(), request.name());
        return userService.getProfile(auth.getName());
    }

    /** Limited like a login: otherwise a stolen login could be used to guess the password. */
    @PutMapping("/me/password")
    public authResponseDto changePassword(Authentication auth, @Valid @RequestBody PasswordChangeDto request) {
        String tries = "password " + auth.getName();
        limiter.take(tries, 5, Duration.ofMinutes(15));
        authResponseDto login = userService.changePassword(auth.getName(), request);
        limiter.forget(tries);
        return login;
    }

    /** Sends the link that confirms the email address once more. */
    @PostMapping("/me/confirm-email")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void sendConfirmLink(Authentication auth) {
        limiter.take("confirm " + auth.getName(), 3, Duration.ofHours(1));
        userService.sendConfirmLink(auth.getName());
    }

    /** Also ends the login that sends this request. */
    @PostMapping("/me/sign-out-everywhere")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void signOutEverywhere(Authentication auth) {
        userService.signOutEverywhere(auth.getName());
    }
}
