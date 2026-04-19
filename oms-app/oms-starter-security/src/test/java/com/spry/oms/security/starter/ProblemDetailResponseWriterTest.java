package com.spry.oms.security.starter;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.spry.oms.common.error.OmsProblemDetails;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ProblemDetailResponseWriterTest {

    @Test
    void write_emitsProblemJson() throws Exception {
        ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());
        ProblemDetailResponseWriter writer = new ProblemDetailResponseWriter(mapper);
        MockHttpServletResponse response = new MockHttpServletResponse();
        HttpServletRequest req = mock(HttpServletRequest.class);
        when(req.getRequestURI()).thenReturn("/api/x");

        ProblemDetail pd = OmsProblemDetails.create(
                HttpStatus.UNAUTHORIZED, "unauthorized", "need auth", req, null);
        writer.write(response, pd);

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentType()).contains("application/problem+json");
        assertThat(response.getContentAsString()).contains("\"code\":\"unauthorized\"");
    }
}
