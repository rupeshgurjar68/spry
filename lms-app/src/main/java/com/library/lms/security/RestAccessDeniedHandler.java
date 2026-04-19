package com.library.lms.security;

import com.library.lms.exception.ApiErrorResponseWriter;
import com.library.lms.exception.ErrorCode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

/**
 * JSON response when an authenticated user lacks permission for the resource.
 */
@Component
@Slf4j
public class RestAccessDeniedHandler implements AccessDeniedHandler {

    private final ApiErrorResponseWriter errorWriter;

    public RestAccessDeniedHandler(ApiErrorResponseWriter errorWriter) {
        this.errorWriter = errorWriter;
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response, AccessDeniedException ex)
            throws IOException {
        log.warn("Access denied | method={} path={} msg={}",
                request.getMethod(), request.getRequestURI(), ex.getMessage());
        errorWriter.writeJson(
                request,
                response,
                HttpStatus.FORBIDDEN,
                ErrorCode.FORBIDDEN,
                "Forbidden",
                "You do not have permission to perform this operation.");
    }
}
