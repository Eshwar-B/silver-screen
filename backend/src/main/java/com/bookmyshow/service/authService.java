package com.bookmyshow.service;
import com.bookmyshow.mail.Emails;
import com.bookmyshow.dto.*;
import com.bookmyshow.entity.*;
import com.bookmyshow.repository.userRepository;
import com.bookmyshow.security.jwtService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
@Service
public class authService {
    private static final Logger log = LoggerFactory.getLogger(authService.class);
    private final userRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final jwtService jwtService;
    private final Emails emails;
    public authService(userRepository ur, PasswordEncoder pe, AuthenticationManager am, jwtService js, Emails emails){
        this.userRepository=ur; this.passwordEncoder=pe; this.authenticationManager=am; this.jwtService=js; this.emails=emails;
    }
    public authResponseDto register(registerRequestDto req){
        if(userRepository.findByEmail(req.getEmail()).isPresent())
            throw new ResponseStatusException(HttpStatus.CONFLICT,"Email already registered");
        userEntity user=new userEntity();
        user.setName(req.getName()); user.setEmail(req.getEmail());
        user.setPassword(passwordEncoder.encode(req.getPassword()));
        user.setRole(userRoleEnum.USER); user.setIsActive(true);
        userEntity saved=userRepository.save(user);
        log.info("New user registered: id={}", saved.getId());
        emails.confirmAddress(saved);
        return loggedIn(saved);
    }
    public authResponseDto login(loginRequestDto req){
        authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(req.getEmail(),req.getPassword()));
        userEntity user=userRepository.findByEmail(req.getEmail())
                .orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"User not found"));
        log.info("User logged in: id={}", user.getId());
        return loggedIn(user);
    }
    /** A new login for this user. */
    authResponseDto loggedIn(userEntity user){
        authResponseDto r=new authResponseDto();
        r.setToken(jwtService.generateToken(user)); r.setTokenType("Bearer");
        r.setUserId(user.getId()); r.setEmail(user.getEmail()); r.setRole(user.getRole().name());
        return r;
    }
}
