package com.spry.oms.security.starter;

import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private static final String SECRET = "0123456789abcdef0123456789abcdef";

    @Test
    void extractClaims_roundTrip() {
        JwtService jwtService = new JwtService(SECRET);
        String token = io.jsonwebtoken.Jwts.builder()
                .subject("alice")
                .claim("role", "ADMIN")
                .signWith(io.jsonwebtoken.security.Keys.hmacShaKeyFor(SECRET.getBytes(java.nio.charset.StandardCharsets.UTF_8)))
                .compact();

        Claims claims = jwtService.extractClaims(token);
        assertThat(claims.getSubject()).isEqualTo("alice");
        assertThat(claims.get("role", String.class)).isEqualTo("ADMIN");
    }

    @Test
    void extractClaims_rejectsGarbage() {
        JwtService jwtService = new JwtService(SECRET);
        assertThatThrownBy(() -> jwtService.extractClaims("not-a-jwt"))
                .isInstanceOf(Exception.class);
    }
}
