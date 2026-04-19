package com.spry.oms.auth.api;

import com.spry.oms.auth.domain.AppUser;
import com.spry.oms.auth.repository.AppUserRepository;
import com.spry.oms.auth.security.JwtService;
import com.spry.oms.common.api.OmsApiPaths;
import com.spry.oms.common.error.ApiGlobalExceptionHandler;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = AuthController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(ApiGlobalExceptionHandler.class)
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private AuthenticationManager authenticationManager;
    @MockBean
    private JwtService jwtService;
    @MockBean
    private AppUserRepository appUserRepository;
    @MockBean
    private PasswordEncoder passwordEncoder;

    @Test
    void login_returnsToken() throws Exception {
        AppUser user = new AppUser();
        user.setUsername("u1");
        user.setRole("USER");
        when(appUserRepository.findByUsername("u1")).thenReturn(Optional.of(user));
        when(jwtService.generateToken("u1", "USER")).thenReturn("jwt-token");

        mockMvc.perform(post(OmsApiPaths.AUTH + "/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AuthDtos.LoginRequest("u1", "p1"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.token").value("jwt-token"));

        verify(authenticationManager).authenticate(any());
    }

    @Test
    void register_createsUser() throws Exception {
        when(appUserRepository.existsByUsername("new")).thenReturn(false);
        when(passwordEncoder.encode("secret")).thenReturn("hash");

        mockMvc.perform(post(OmsApiPaths.AUTH + "/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AuthDtos.LoginRequest("new", "secret"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").value("registered"));

        verify(appUserRepository).save(any(AppUser.class));
    }

    @Test
    void register_conflict_returns409() throws Exception {
        when(appUserRepository.existsByUsername("taken")).thenReturn(true);

        mockMvc.perform(post(OmsApiPaths.AUTH + "/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AuthDtos.LoginRequest("taken", "p"))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("resource-conflict"));
    }
}
