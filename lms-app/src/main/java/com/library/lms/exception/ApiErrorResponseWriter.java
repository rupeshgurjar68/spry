package com.library.lms.exception;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.Instant;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;

/**
 * Writes {@link ApiErrorResponse} as JSON for servlet-layer failures (e.g. Spring Security) where
 * {@link GlobalExceptionHandler} is not invoked.
 */
@Component
public class ApiErrorResponseWriter {

    private static final String CORRELATION_MDC_KEY = "correlationId";

    private final ObjectMapper objectMapper;

    public ApiErrorResponseWriter(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public void writeJson(HttpServletRequest request, HttpServletResponse response, HttpStatus status, ErrorCode code,
            String error, String message) throws IOException {
        ApiErrorResponse body = ApiErrorResponse.builder()
                .timestamp(Instant.now())
                .status(status.value())
                .error(error)
                .message(message)
                .path(request.getRequestURI())
                .correlationId(correlationId())
                .code(code)
                .build();
        if (!response.isCommitted()) {
            response.setStatus(status.value());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            objectMapper.writeValue(response.getOutputStream(), body);
        }
    }

    private static String correlationId() {
        String id = MDC.get(CORRELATION_MDC_KEY);
        return id != null ? id : "N/A";
    }
}
