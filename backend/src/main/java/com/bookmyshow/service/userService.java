package com.bookmyshow.service;

import com.bookmyshow.security.jwtService;
import com.bookmyshow.security.EmailLink;
import com.bookmyshow.mail.Mailer;
import com.bookmyshow.mail.Emails;
import com.bookmyshow.dto.PasswordResetDto;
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
    private final jwtService jwtService;
    private final Mailer mailer;
    private final Emails emails;

    public userService(userRepository userRepository, bookingRepository bookingRepository,
                       PasswordEncoder passwordEncoder, authService authService,
                       jwtService jwtService, Mailer mailer, Emails emails) {
        this.userRepository = userRepository;
        this.bookingRepository = bookingRepository;
        this.passwordEncoder = passwordEncoder;
        this.authService = authService;
        this.jwtService = jwtService;
        this.mailer = mailer;
        this.emails = emails;
    }

    public userProfileDto getProfile(String email) {
        userEntity user = find(email);
        return new userProfileDto(user.getName(), user.getEmail(), user.getRole().name(), user.getCreatedAt(),
                bookingRepository.countByUserIdAndBookingStatus(user.getId(), bookingStatusEnum.CONFIRMED),
                mailer.isOn() && !user.isEmailConfirmed());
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
        return setPassword(user, request.newPassword());
    }

    /** Never says whether there is such an account: nobody should find out who is registered here. */
    public void sendResetLink(String email) {
        needsEmails();
        userRepository.findByEmail(email.strip()).filter(userEntity::getIsActive).ifPresent(emails::resetPassword);
    }

    /** Whoever opened the link can read the emails of this address, so the address is confirmed as well. */
    @Transactional
    public authResponseDto resetPassword(PasswordResetDto request) {
        userEntity user = open(request.token(), EmailLink.RESET_PASSWORD);
        user.setEmailConfirmed(true);
        return setPassword(user, request.newPassword());
    }

    public void sendConfirmLink(String email) {
        needsEmails();
        userEntity user = find(email);
        if (!user.isEmailConfirmed()) emails.confirmAddress(user);
    }

    @Transactional
    public void confirmEmail(String link) {
        open(link, EmailLink.CONFIRM_EMAIL).setEmailConfirmed(true);
    }

    private authResponseDto setPassword(userEntity user, String password) {
        user.setPassword(passwordEncoder.encode(password));
        user.endAllLogins();
        emails.passwordChanged(user);
        return authService.loggedIn(user);
    }

    private userEntity open(String link, EmailLink kind) {
        return jwtService.readLink(link, kind, userRepository::findById)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "This link is too old or was already used. Please ask for a new one."));
    }

    private void needsEmails() {
        if (!mailer.isOn()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "This site cannot send emails at the moment");
        }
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
