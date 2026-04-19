package com.spry.oms.common.logging;

/**
 * Shared keys for {@link org.slf4j.MDC} and the {@code X-Correlation-Id} HTTP header used across the gateway and services.
 */
public final class CorrelationIdConstants {

    public static final String HEADER = "X-Correlation-Id";

    /** MDC key for the correlation id (also used by Feign propagation). */
    public static final String MDC_CORRELATION_KEY = "correlationId";

    /** MDC key for {@code spring.application.name} (grep-friendly in aggregated logs). */
    public static final String MDC_SERVICE_KEY = "service";

    /** MDC key for trace id (Zipkin / tracing). */
    public static final String MDC_TRACE_ID_KEY = "traceId";

    private CorrelationIdConstants() {
    }
}
