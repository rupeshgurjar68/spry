package com.spry.oms.security.starter;

import com.spry.oms.common.api.OmsPublicEndpointPatterns;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@RequiredArgsConstructor
public class ResourceServerSecurityConfig {
    private final JwtAuthFilter jwtAuthFilter;
    private final OmsJwtAuthenticationEntryPoint authenticationEntryPoint;

    @Bean
    public SecurityFilterChain resourceServerChain(HttpSecurity http) throws Exception {
        http.csrf(csrf -> csrf.disable())
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                OmsPublicEndpointPatterns.SWAGGER_UI,
                                OmsPublicEndpointPatterns.SWAGGER_UI_HTML,
                                OmsPublicEndpointPatterns.V3_API_DOCS,
                                OmsPublicEndpointPatterns.ACTUATOR
                        ).permitAll()
                        .anyRequest().authenticated())
                .exceptionHandling(ex -> ex.authenticationEntryPoint(authenticationEntryPoint))
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }
}
