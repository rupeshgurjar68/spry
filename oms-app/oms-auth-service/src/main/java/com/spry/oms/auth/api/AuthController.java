package com.spry.oms.auth.api;

import com.spry.oms.auth.domain.AppUser;
import com.spry.oms.auth.repository.AppUserRepository;
import com.spry.oms.auth.security.JwtService;
import com.spry.oms.common.api.ApiResponse;
import com.spry.oms.common.api.OmsApiPaths;
import com.spry.oms.common.security.OmsHttpAuth;
import com.spry.oms.common.exception.ConflictException;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
@RequestMapping(OmsApiPaths.AUTH)
public class AuthController {
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final AppUserRepository appUserRepository;
    private final PasswordEncoder encoder;

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<AuthDtos.LoginResponse>> login(@Valid @RequestBody AuthDtos.LoginRequest req) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(req.username(), req.password())
        );
        AppUser user = appUserRepository.findByUsername(req.username()).orElseThrow();
        String token = jwtService.generateToken(user.getUsername(), user.getRole());
        return ResponseEntity.ok(ApiResponse.ok(new AuthDtos.LoginResponse(token, OmsHttpAuth.BEARER_SCHEME), "Login successful"));
    }

    @PostMapping("/register")
    public ResponseEntity<ApiResponse<String>> register(@Valid @RequestBody AuthDtos.LoginRequest req) {
        if (appUserRepository.existsByUsername(req.username())) {
            throw new ConflictException("Username already exists");
        }
        AppUser user = new AppUser();
        user.setUsername(req.username());
        user.setPassword(encoder.encode(req.password()));
        user.setRole("USER");
        appUserRepository.save(user);
        return ResponseEntity.ok(ApiResponse.ok("registered", "User registered"));
    }
}
