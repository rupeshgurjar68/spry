package com.library.lms.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.library.lms.config.JwtProperties;
import com.library.lms.dto.AuthRequest;
import com.library.lms.dto.AuthResponse;
import com.library.lms.exception.BadRequestException;
import com.library.lms.model.AppUser;
import com.library.lms.model.Role;
import com.library.lms.repository.AppUserRepository;
import com.library.lms.security.JwtService;
import com.library.lms.service.impl.AuthServiceImpl;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.core.Authentication;

@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    @Mock
    private AuthenticationManager authenticationManager;
    @Mock
    private AppUserRepository appUserRepository;
    @Mock
    private JwtService jwtService;
    @Mock
    private JwtProperties jwtProperties;

    @InjectMocks
    private AuthServiceImpl authService;

    @Test
    void shouldAuthenticateAndReturnToken() {
        AuthRequest request = new AuthRequest();
        request.setUsername("admin");
        request.setPassword("secret");
        AppUser user = new AppUser();
        user.setUsername("admin");
        user.setRole(Role.ADMIN);
        when(authenticationManager.authenticate(any())).thenReturn(org.mockito.Mockito.mock(Authentication.class));
        when(appUserRepository.findByUsername("admin")).thenReturn(Optional.of(user));
        when(jwtService.generateToken("admin", "ADMIN")).thenReturn("jwt-token");
        when(jwtProperties.expirationMinutes()).thenReturn(60L);

        AuthResponse response = authService.authenticate(request);

        assertThat(response.token()).isEqualTo("jwt-token");
        assertThat(response.tokenType()).isEqualTo("Bearer");
        assertThat(response.expiresInSeconds()).isEqualTo(3600L);
        verify(authenticationManager).authenticate(any());
    }

    @Test
    void shouldThrowWhenUserVanishesAfterAuthentication() {
        AuthRequest request = new AuthRequest();
        request.setUsername("ghost");
        request.setPassword("secret");
        when(authenticationManager.authenticate(any())).thenReturn(org.mockito.Mockito.mock(Authentication.class));
        when(appUserRepository.findByUsername("ghost")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.authenticate(request))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Invalid credentials");
    }
}
