package com.library.lms.security;

import static org.assertj.core.api.Assertions.assertThat;

import com.library.lms.config.JwtProperties;
import org.junit.jupiter.api.Test;

class JwtServiceTest {

    private static final String SECRET_BASE64 = "dmVyeXNlY3VyZXZlcnlzZWN1cmV2ZXJ5c2VjdXJldmVyeXNlY3VyZTEyMzQ1Ng==";

    @Test
    void shouldGenerateAndValidateToken() {
        JwtProperties props = new JwtProperties(SECRET_BASE64, 60L);
        JwtService jwtService = new JwtService(props);

        String token = jwtService.generateToken("alice", "ADMIN");

        assertThat(jwtService.extractUsername(token)).isEqualTo("alice");
        assertThat(jwtService.isTokenValid(token, "alice")).isTrue();
        assertThat(jwtService.isTokenValid(token, "bob")).isFalse();
    }
}
