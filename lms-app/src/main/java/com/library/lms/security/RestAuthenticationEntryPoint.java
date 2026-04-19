package com.library.lms.security;

import com.library.lms.exception.ApiErrorResponseWriter;
import com.library.lms.exception.ErrorCode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

/**
 * JSON response when a request is not authenticated (missing or invalid credentials).
 */
@Component
@Slf4j
public class RestAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private final ApiErrorResponseWriter errorWriter;

    public RestAuthenticationEntryPoint(ApiErrorResponseWriter errorWriter) {
        this.errorWriter = errorWriter;
    }

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response, AuthenticationException ex)
            throws IOException {
        log.warn("Unauthenticated request | method={} path={} msg={}",
                request.getMethod(), request.getRequestURI(), ex.getMessage());
        errorWriter.writeJson(
                request,
                response,
                HttpStatus.UNAUTHORIZED,
                ErrorCode.UNAUTHORIZED,
                "Unauthorized",
                "Authentication is required. Provide a valid Bearer token.");
    }
}
