package com.spry.oms.security.starter;

import com.spry.oms.common.error.OmsProblemDetailPropertyKeys;
import com.spry.oms.common.security.OmsHttpAuth;
import com.spry.oms.common.security.OmsJwtClaims;
import com.spry.oms.common.security.OmsSecurityAuthorities;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ProblemDetail;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class JwtAuthFilterTest {

    private static final String SECRET = "0123456789abcdef0123456789abcdef";

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void noAuthorizationHeader_continuesUnauthenticated() throws Exception {
        JwtService jwtService = new JwtService(SECRET);
        ProblemDetailResponseWriter writer = mock(ProblemDetailResponseWriter.class);
        JwtAuthFilter filter = new JwtAuthFilter(jwtService, writer);
        MockHttpServletRequest req = new MockHttpServletRequest();
        MockHttpServletResponse res = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        filter.doFilterInternal(req, res, chain);

        verify(chain).doFilter(req, res);
        verify(writer, never()).write(any(), any());
        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
    }

    @Test
    void emptyBearerToken_returnsUnauthorized() throws Exception {
        JwtService jwtService = new JwtService(SECRET);
        ProblemDetailResponseWriter writer = mock(ProblemDetailResponseWriter.class);
        JwtAuthFilter filter = new JwtAuthFilter(jwtService, writer);
        MockHttpServletRequest req = new MockHttpServletRequest();
        req.addHeader(HttpHeaders.AUTHORIZATION, OmsHttpAuth.BEARER_PREFIX + "  ");
        MockHttpServletResponse res = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        filter.doFilterInternal(req, res, chain);

        verify(chain, never()).doFilter(any(), any());
        ArgumentCaptor<ProblemDetail> cap = ArgumentCaptor.forClass(ProblemDetail.class);
        verify(writer).write(any(), cap.capture());
        assertThat(cap.getValue().getProperties().get(OmsProblemDetailPropertyKeys.CODE)).isEqualTo("unauthorized");
    }

    @Test
    void invalidToken_returnsUnauthorized() throws Exception {
        JwtService jwtService = new JwtService(SECRET);
        ProblemDetailResponseWriter writer = mock(ProblemDetailResponseWriter.class);
        JwtAuthFilter filter = new JwtAuthFilter(jwtService, writer);
        MockHttpServletRequest req = new MockHttpServletRequest();
        req.addHeader(HttpHeaders.AUTHORIZATION, OmsHttpAuth.BEARER_PREFIX + "not-valid");
        MockHttpServletResponse res = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        filter.doFilterInternal(req, res, chain);

        verify(chain, never()).doFilter(any(), any());
        ArgumentCaptor<ProblemDetail> cap = ArgumentCaptor.forClass(ProblemDetail.class);
        verify(writer).write(any(), cap.capture());
        assertThat(cap.getValue().getProperties().get(OmsProblemDetailPropertyKeys.CODE)).isEqualTo("invalid-token");
    }

    @Test
    void validToken_whenContextAlreadyAuthenticated_doesNotReplacePrincipal() throws Exception {
        JwtService jwtService = new JwtService(SECRET);
        ProblemDetailResponseWriter writer = mock(ProblemDetailResponseWriter.class);
        JwtAuthFilter filter = new JwtAuthFilter(jwtService, writer);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("existing", null, List.of(new SimpleGrantedAuthority(OmsSecurityAuthorities.ROLE_PREFIX + "PRIOR"))));
        String token = Jwts.builder()
                .subject("bob")
                .claim(OmsJwtClaims.ROLE, "USER")
                .signWith(Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8)))
                .compact();
        MockHttpServletRequest req = new MockHttpServletRequest();
        req.addHeader(HttpHeaders.AUTHORIZATION, OmsHttpAuth.BEARER_PREFIX + token);
        MockHttpServletResponse res = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        filter.doFilterInternal(req, res, chain);

        verify(chain).doFilter(req, res);
        assertThat(SecurityContextHolder.getContext().getAuthentication().getName()).isEqualTo("existing");
    }

    @Test
    void validToken_setsAuthentication() throws Exception {
        JwtService jwtService = new JwtService(SECRET);
        ProblemDetailResponseWriter writer = mock(ProblemDetailResponseWriter.class);
        JwtAuthFilter filter = new JwtAuthFilter(jwtService, writer);
        String token = Jwts.builder()
                .subject("bob")
                .claim(OmsJwtClaims.ROLE, "USER")
                .signWith(Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8)))
                .compact();

        MockHttpServletRequest req = new MockHttpServletRequest();
        req.addHeader(HttpHeaders.AUTHORIZATION, OmsHttpAuth.BEARER_PREFIX + token);
        MockHttpServletResponse res = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        filter.doFilterInternal(req, res, chain);

        verify(chain).doFilter(req, res);
        assertThat(SecurityContextHolder.getContext().getAuthentication().getName()).isEqualTo("bob");
        assertThat(SecurityContextHolder.getContext().getAuthentication().getAuthorities())
                .anyMatch(a -> a.getAuthority().equals(OmsSecurityAuthorities.ROLE_PREFIX + "USER"));
    }
}
