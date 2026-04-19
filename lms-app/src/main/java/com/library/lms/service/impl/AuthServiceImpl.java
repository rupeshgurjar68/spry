package com.library.lms.service.impl;

import com.library.lms.config.JwtProperties;
import com.library.lms.dto.AuthRequest;
import com.library.lms.dto.AuthResponse;
import com.library.lms.exception.BadRequestException;
import com.library.lms.model.AppUser;
import com.library.lms.repository.AppUserRepository;
import com.library.lms.security.JwtService;
import com.library.lms.service.AuthService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class AuthServiceImpl implements AuthService {
    private final AuthenticationManager authenticationManager;
    private final AppUserRepository appUserRepository;
    private final JwtService jwtService;
    private final JwtProperties jwtProperties;

    public AuthServiceImpl(
            AuthenticationManager authenticationManager,
            AppUserRepository appUserRepository,
            JwtService jwtService,
            JwtProperties jwtProperties) {
        this.authenticationManager = authenticationManager;
        this.appUserRepository = appUserRepository;
        this.jwtService = jwtService;
        this.jwtProperties = jwtProperties;
    }

    @Override
    public AuthResponse authenticate(AuthRequest request) {
        log.info("Authenticating user username={}", request.getUsername());
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getUsername(), request.getPassword()));
        AppUser user = appUserRepository.findByUsername(request.getUsername())
                .orElseThrow(() -> new BadRequestException("Invalid credentials"));
        log.info("Authentication successful username={} role={}", user.getUsername(), user.getRole());
        return AuthResponse.builder()
                .token(jwtService.generateToken(user.getUsername(), user.getRole().name()))
                .tokenType("Bearer")
                .expiresInSeconds(jwtProperties.expirationMinutes() * 60)
                .build();
    }
}
