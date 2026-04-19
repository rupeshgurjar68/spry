package com.spry.oms.security.starter;

import com.spry.oms.common.error.OmsProblemDetailCodes;
import com.spry.oms.common.error.OmsProblemDetails;
import com.spry.oms.common.security.OmsHttpAuth;
import com.spry.oms.common.security.OmsJwtClaims;
import com.spry.oms.common.security.OmsSecurityAuthorities;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
@RequiredArgsConstructor
public class JwtAuthFilter extends OncePerRequestFilter {
    private final JwtService jwtService;
    private final ProblemDetailResponseWriter problemDetailResponseWriter;

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request, @NonNull HttpServletResponse response, @NonNull FilterChain filterChain)
            throws ServletException, IOException {
        String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (authHeader != null && authHeader.startsWith(OmsHttpAuth.BEARER_PREFIX)) {
            String token = authHeader.substring(OmsHttpAuth.BEARER_PREFIX.length()).trim();
            if (token.isEmpty()) {
                problemDetailResponseWriter.write(response,
                        OmsProblemDetails.create(HttpStatus.UNAUTHORIZED, OmsProblemDetailCodes.UNAUTHORIZED,
                                OmsProblemDetailCodes.Messages.AUTH_REQUIRED, request, null));
                return;
            }
            try {
                Claims claims = jwtService.extractClaims(token);
                String username = claims.getSubject();
                String role = claims.get(OmsJwtClaims.ROLE, String.class);
                if (username != null && SecurityContextHolder.getContext().getAuthentication() == null) {
                    var auth = new UsernamePasswordAuthenticationToken(
                            username, null, List.of(new SimpleGrantedAuthority(OmsSecurityAuthorities.ROLE_PREFIX + role))
                    );
                    auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                    SecurityContextHolder.getContext().setAuthentication(auth);
                }
            } catch (JwtException | IllegalArgumentException e) {
                problemDetailResponseWriter.write(response,
                        OmsProblemDetails.create(HttpStatus.UNAUTHORIZED, OmsProblemDetailCodes.INVALID_TOKEN,
                                OmsProblemDetailCodes.Messages.INVALID_ACCESS_TOKEN, request, null));
                return;
            }
        }
        filterChain.doFilter(request, response);
    }
}
