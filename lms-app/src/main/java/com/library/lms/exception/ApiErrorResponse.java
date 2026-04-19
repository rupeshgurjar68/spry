package com.library.lms.exception;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.Instant;
import java.util.Map;
import lombok.Builder;
import lombok.Value;

/**
 * Consistent error payload for REST API responses. Correlation id matches {@code X-Correlation-Id} when present.
 */
@Value
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ApiErrorResponse {
    Instant timestamp;
    int status;
    /** Short category for UIs and logs, e.g. {@code Not Found}, {@code Validation failed}. */
    String error;
    /** Safe, user-facing detail. */
    String message;
    String path;
    String correlationId;
    ErrorCode code;
    Map<String, String> violations;
}
