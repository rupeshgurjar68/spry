package com.spry.oms.common.logging;

import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;

class CorrelationIdFilterTest {

    @AfterEach
    void clearMdc() {
        MDC.clear();
    }

    @Test
    void whenDisabled_passesThroughWithoutMdc() throws Exception {
        OmsLoggingProperties props = new OmsLoggingProperties();
        props.getCorrelation().setEnabled(false);
        CorrelationIdFilter filter = new CorrelationIdFilter(props, "svc");

        MockHttpServletRequest req = new MockHttpServletRequest();
        MockHttpServletResponse res = new MockHttpServletResponse();
        FilterChain chain = (request, response) -> {
        };

        filter.doFilter(req, res, chain);
        assertThat(MDC.get(CorrelationIdConstants.MDC_CORRELATION_KEY)).isNull();
    }

    @Test
    void whenEnabled_setsMdcAndResponseHeader() throws Exception {
        OmsLoggingProperties props = new OmsLoggingProperties();
        props.getCorrelation().setEnabled(true);
        props.getCorrelation().setHeader("X-Correlation-Id");
        props.getCorrelation().setMdcKey(CorrelationIdConstants.MDC_CORRELATION_KEY);
        CorrelationIdFilter filter = new CorrelationIdFilter(props, "order-service");

        MockHttpServletRequest req = new MockHttpServletRequest();
        MockHttpServletResponse res = new MockHttpServletResponse();
        FilterChain chain = new MockFilterChain();

        filter.doFilter(req, res, chain);

        String header = res.getHeader("X-Correlation-Id");
        assertThat(header).isNotBlank();
        assertThat(MDC.get(CorrelationIdConstants.MDC_CORRELATION_KEY)).isNull();
    }

    @Test
    void reusesIncomingCorrelationHeader() throws Exception {
        OmsLoggingProperties props = new OmsLoggingProperties();
        CorrelationIdFilter filter = new CorrelationIdFilter(props, "svc");

        MockHttpServletRequest req = new MockHttpServletRequest();
        req.addHeader(CorrelationIdConstants.HEADER, "  existing-id  ");
        MockHttpServletResponse res = new MockHttpServletResponse();

        filter.doFilter(req, res, (r, response) -> {
        });

        assertThat(res.getHeader(CorrelationIdConstants.HEADER)).isEqualTo("existing-id");
    }
}
