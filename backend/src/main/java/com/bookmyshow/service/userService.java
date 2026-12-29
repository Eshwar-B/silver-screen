package com.bookmyshow.service;

import com.bookmyshow.dto.userProfileDto;
import com.bookmyshow.entity.bookingStatusEnum;
import com.bookmyshow.entity.userEntity;
import com.bookmyshow.repository.bookingRepository;
import com.bookmyshow.repository.userRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class userService {

    private final userRepository userRepository;
    private final bookingRepository bookingRepository;

    public userService(userRepository userRepository, bookingRepository bookingRepository) {
        this.userRepository = userRepository;
        this.bookingRepository = bookingRepository;
    }

    public userProfileDto getProfile(String email) {
        userEntity user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        return new userProfileDto(user.getName(), user.getEmail(), user.getRole().name(), user.getCreatedAt(),
                bookingRepository.countByUserIdAndBookingStatus(user.getId(), bookingStatusEnum.CONFIRMED));
    }
}
