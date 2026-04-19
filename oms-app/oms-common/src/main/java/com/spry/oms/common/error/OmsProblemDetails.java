package com.spry.oms.common.error;

import com.spry.oms.common.logging.CorrelationIdConstants;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

import java.net.URI;
import java.time.Instant;
import java.util.Map;

/**
 * Shared RFC 7807 {@link ProblemDetail} factory so controller advice and servlet-layer security
 * (JWT filter, {@code AuthenticationEntryPoint}) emit the same error shape.
 */
public final class OmsProblemDetails {

    private OmsProblemDetails() {
    }

    public static ProblemDetail create(HttpStatus status, String code, String detail, HttpServletRequest request,
                                       Map<String, String> fieldErrors) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(status, detail);
        pd.setTitle(status.getReasonPhrase());
        pd.setType(URI.create("urn:spry:oms:problem:" + code));
        if (request != null) {
            pd.setInstance(URI.create(request.getRequestURI()));
        }
        pd.setProperty("code", code);
        pd.setProperty("timestamp", Instant.now());
        String traceId = MDC.get("traceId");
        if (traceId != null && !traceId.isBlank()) {
            pd.setProperty("traceId", traceId);
        }
        String correlationId = MDC.get(CorrelationIdConstants.MDC_CORRELATION_KEY);
        if (correlationId != null && !correlationId.isBlank()) {
            pd.setProperty("correlationId", correlationId);
        }
        if (fieldErrors != null && !fieldErrors.isEmpty()) {
            pd.setProperty("fieldErrors", fieldErrors);
        }
        return pd;
    }
}
