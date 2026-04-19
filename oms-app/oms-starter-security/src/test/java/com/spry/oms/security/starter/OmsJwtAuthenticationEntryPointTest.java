package com.spry.oms.security.starter;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class OmsJwtAuthenticationEntryPointTest {

    @Test
    void commence_writesProblemDetail() throws Exception {
        ProblemDetailResponseWriter writer = mapper();
        OmsJwtAuthenticationEntryPoint entryPoint = new OmsJwtAuthenticationEntryPoint(writer);
        MockHttpServletResponse response = new MockHttpServletResponse();
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getRequestURI()).thenReturn("/r");

        entryPoint.commence(request, response, new InsufficientAuthenticationException("missing"));

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentAsString()).contains("missing");
    }

    @Test
    void commence_usesDefaultDetailWhenAuthExceptionNullMessage() throws Exception {
        ProblemDetailResponseWriter writer = mapper();
        OmsJwtAuthenticationEntryPoint entryPoint = new OmsJwtAuthenticationEntryPoint(writer);
        MockHttpServletResponse response = new MockHttpServletResponse();
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getRequestURI()).thenReturn("/r");

        entryPoint.commence(request, response, new AuthenticationException(null) {
        });

        assertThat(response.getContentAsString()).contains("Authentication is required");
    }

    private static ProblemDetailResponseWriter mapper() {
        return new ProblemDetailResponseWriter(new ObjectMapper().registerModule(new JavaTimeModule()));
    }
}
