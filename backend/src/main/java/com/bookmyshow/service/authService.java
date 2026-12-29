package com.bookmyshow.service;
import com.bookmyshow.dto.*;
import com.bookmyshow.entity.*;
import com.bookmyshow.repository.userRepository;
import com.bookmyshow.security.jwtService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.*;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;
@Service
public class authService {
    private static final Logger log = LoggerFactory.getLogger(authService.class);
    private final userRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final jwtService jwtService;
    public authService(userRepository ur, PasswordEncoder pe, AuthenticationManager am, jwtService js){
        this.userRepository=ur; this.passwordEncoder=pe; this.authenticationManager=am; this.jwtService=js;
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
        User su=new User(saved.getEmail(),saved.getPassword(),List.of());
        String token=jwtService.generateToken(su,Map.of("role",saved.getRole().name(),"userId",saved.getId()));
        return buildResponse(token,saved);
    }
    public authResponseDto login(loginRequestDto req){
        authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(req.getEmail(),req.getPassword()));
        userEntity user=userRepository.findByEmail(req.getEmail())
                .orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"User not found"));
        log.info("User logged in: id={}", user.getId());
        User su=new User(user.getEmail(),user.getPassword(),List.of());
        String token=jwtService.generateToken(su,Map.of("role",user.getRole().name(),"userId",user.getId()));
        return buildResponse(token,user);
    }
    private authResponseDto buildResponse(String token, userEntity user){
        authResponseDto r=new authResponseDto();
        r.setToken(token); r.setTokenType("Bearer");
        r.setUserId(user.getId()); r.setEmail(user.getEmail()); r.setRole(user.getRole().name());
        return r;
    }
}
