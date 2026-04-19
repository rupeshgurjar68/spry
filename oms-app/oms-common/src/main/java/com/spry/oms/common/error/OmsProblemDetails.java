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
        pd.setType(URI.create(OmsProblemTypeUris.forCode(code)));
        if (request != null) {
            pd.setInstance(URI.create(request.getRequestURI()));
        }
        pd.setProperty(OmsProblemDetailPropertyKeys.CODE, code);
        pd.setProperty(OmsProblemDetailPropertyKeys.TIMESTAMP, Instant.now());
        String traceId = MDC.get(CorrelationIdConstants.MDC_TRACE_ID_KEY);
        if (traceId != null && !traceId.isBlank()) {
            pd.setProperty(OmsProblemDetailPropertyKeys.TRACE_ID, traceId);
        }
        String correlationId = MDC.get(CorrelationIdConstants.MDC_CORRELATION_KEY);
        if (correlationId != null && !correlationId.isBlank()) {
            pd.setProperty(OmsProblemDetailPropertyKeys.CORRELATION_ID, correlationId);
        }
        if (fieldErrors != null && !fieldErrors.isEmpty()) {
            pd.setProperty(OmsProblemDetailPropertyKeys.FIELD_ERRORS, fieldErrors);
        }
        return pd;
    }
}
