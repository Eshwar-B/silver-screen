package com.bookmyshow.service;

import com.bookmyshow.dto.PasswordChangeDto;
import com.bookmyshow.dto.authResponseDto;
import com.bookmyshow.dto.userProfileDto;
import com.bookmyshow.entity.bookingStatusEnum;
import com.bookmyshow.entity.userEntity;
import com.bookmyshow.repository.bookingRepository;
import com.bookmyshow.repository.userRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class userService {

    private final userRepository userRepository;
    private final bookingRepository bookingRepository;
    private final PasswordEncoder passwordEncoder;
    private final authService authService;

    public userService(userRepository userRepository, bookingRepository bookingRepository,
                       PasswordEncoder passwordEncoder, authService authService) {
        this.userRepository = userRepository;
        this.bookingRepository = bookingRepository;
        this.passwordEncoder = passwordEncoder;
        this.authService = authService;
    }

    public userProfileDto getProfile(String email) {
        userEntity user = find(email);
        return new userProfileDto(user.getName(), user.getEmail(), user.getRole().name(), user.getCreatedAt(),
                bookingRepository.countByUserIdAndBookingStatus(user.getId(), bookingStatusEnum.CONFIRMED));
    }

    @Transactional
    public void rename(String email, String name) {
        find(email).setName(name.strip());
    }

    /** Ends every other login, in case someone else knew the old password. Returns a new login for this device. */
    @Transactional
    public authResponseDto changePassword(String email, PasswordChangeDto request) {
        userEntity user = find(email);
        // Not 401: that would mean the login itself is no longer valid
        if (!passwordEncoder.matches(request.currentPassword(), user.getPassword())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The current password is not right");
        }
        user.setPassword(passwordEncoder.encode(request.newPassword()));
        user.endAllLogins();
        return authService.loggedIn(user);
    }

    @Transactional
    public void signOutEverywhere(String email) {
        find(email).endAllLogins();
    }

    private userEntity find(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }
}
