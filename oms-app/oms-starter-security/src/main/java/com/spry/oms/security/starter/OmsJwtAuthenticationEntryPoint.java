package com.spry.oms.security.starter;

import com.spry.oms.common.error.OmsProblemDetailCodes;
import com.spry.oms.common.error.OmsProblemDetails;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * RFC 7807 responses when a request reaches the security layer without a valid principal
 * (missing or unusable JWT for resource APIs).
 */
@Component
@RequiredArgsConstructor
public class OmsJwtAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private final ProblemDetailResponseWriter problemDetailResponseWriter;

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response, AuthenticationException authException)
            throws IOException {
        String detail = authException != null && authException.getMessage() != null
                ? authException.getMessage()
                : OmsProblemDetailCodes.Messages.AUTH_REQUIRED;
        problemDetailResponseWriter.write(response,
                OmsProblemDetails.create(HttpStatus.UNAUTHORIZED, OmsProblemDetailCodes.UNAUTHORIZED, detail, request, null));
    }
}
