package com.spry.oms.common.logging;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

/**
 * Puts the correlation id and service name into SLF4J MDC for every HTTP request, and echoes the id on the response.
 */
public class CorrelationIdFilter extends OncePerRequestFilter {

    private final OmsLoggingProperties properties;
    private final String applicationName;

    public CorrelationIdFilter(OmsLoggingProperties properties, String applicationName) {
        this.properties = properties;
        this.applicationName = applicationName;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        if (!properties.getCorrelation().isEnabled()) {
            filterChain.doFilter(request, response);
            return;
        }
        var c = properties.getCorrelation();
        String headerName = c.getHeader();
        String mdcKey = c.getMdcKey();
        String existing = request.getHeader(headerName);
        String correlationId = existing != null && !existing.isBlank() ? existing.trim() : UUID.randomUUID().toString();

        MDC.put(mdcKey, correlationId);
        MDC.put(CorrelationIdConstants.MDC_SERVICE_KEY, applicationName);
        try {
            response.setHeader(headerName, correlationId);
            filterChain.doFilter(request, response);
        } finally {
            MDC.remove(mdcKey);
            MDC.remove(CorrelationIdConstants.MDC_SERVICE_KEY);
        }
    }
}
