package com.spry.oms.common.error;

/**
 * Extension property names stored on {@link org.springframework.http.ProblemDetail} for JSON serialization.
 */
public final class OmsProblemDetailPropertyKeys {

    public static final String CODE = "code";
    public static final String TIMESTAMP = "timestamp";
    public static final String TRACE_ID = "traceId";
    public static final String CORRELATION_ID = "correlationId";
    public static final String FIELD_ERRORS = "fieldErrors";

    private OmsProblemDetailPropertyKeys() {
    }
}
