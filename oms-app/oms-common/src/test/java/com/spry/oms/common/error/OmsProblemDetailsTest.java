package com.spry.oms.common.error;

import com.spry.oms.common.api.OmsApiPaths;
import com.spry.oms.common.logging.CorrelationIdConstants;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class OmsProblemDetailsTest {

    @AfterEach
    void clearMdc() {
        MDC.clear();
    }

    @Test
    void create_setsCodeTypeTimestampAndInstance() {
        HttpServletRequest req = mock(HttpServletRequest.class);
        when(req.getRequestURI()).thenReturn(OmsApiPaths.ORDERS);

        ProblemDetail pd = OmsProblemDetails.create(
                HttpStatus.BAD_REQUEST, "bad-request", "detail", req, null);

        assertThat(pd.getStatus()).isEqualTo(400);
        assertThat(pd.getDetail()).isEqualTo("detail");
        assertThat(pd.getProperties()).containsEntry(OmsProblemDetailPropertyKeys.CODE, "bad-request");
        assertThat(pd.getProperties()).containsKey("timestamp");
        assertThat(pd.getType().toString()).contains("urn:spry:oms:problem:bad-request");
        assertThat(pd.getInstance().toString()).isEqualTo(OmsApiPaths.ORDERS);
    }

    @Test
    void create_includesTraceAndCorrelationIdsFromMdc() {
        MDC.put(CorrelationIdConstants.MDC_TRACE_ID_KEY, "trace-1");
        MDC.put(CorrelationIdConstants.MDC_CORRELATION_KEY, "corr-1");

        ProblemDetail pd = OmsProblemDetails.create(
                HttpStatus.NOT_FOUND, "x", "d", null, null);

        assertThat(pd.getProperties()).containsEntry(OmsProblemDetailPropertyKeys.TRACE_ID, "trace-1");
        assertThat(pd.getProperties()).containsEntry(OmsProblemDetailPropertyKeys.CORRELATION_ID, "corr-1");
    }

    @Test
    void create_includesFieldErrorsWhenPresent() {
        Map<String, String> fields = Map.of("name", "required");
        ProblemDetail pd = OmsProblemDetails.create(
                HttpStatus.BAD_REQUEST, "validation", "msg", null, fields);
        assertThat(pd.getProperties()).containsEntry(OmsProblemDetailPropertyKeys.FIELD_ERRORS, fields);
    }
}
