package com.bookmyshow.controller;

import com.bookmyshow.dto.userProfileDto;
import com.bookmyshow.service.userService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/users")
public class userController {

    private final userService userService;

    public userController(userService userService) {
        this.userService = userService;
    }

    /** The logged-in user's own details, for the account box in the menu bar. */
    @GetMapping("/me")
    public userProfileDto getMyProfile(Authentication auth) {
        return userService.getProfile(auth.getName());
    }
}
