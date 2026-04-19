package com.spry.oms.common.error;

import com.spry.oms.common.exception.ConflictException;
import com.spry.oms.common.exception.NotFoundException;
import com.spry.oms.common.exception.ServiceUnavailableException;
import jakarta.persistence.OptimisticLockException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.lang.reflect.Method;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ApiGlobalExceptionHandlerTest {

    private final ApiGlobalExceptionHandler handler = new ApiGlobalExceptionHandler();

    private HttpServletRequest req(String uri) {
        HttpServletRequest r = mock(HttpServletRequest.class);
        when(r.getRequestURI()).thenReturn(uri);
        return r;
    }

    @Test
    void handleNotFound() {
        ResponseEntity<ProblemDetail> res = handler.handleNotFound(
                new NotFoundException("x"), req("/a"));
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(res.getBody().getProperties()).containsEntry("code", "resource-not-found");
    }

    @Test
    void handleConflict() {
        ResponseEntity<ProblemDetail> res = handler.handleConflict(
                new ConflictException("dup"), req("/a"));
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(res.getBody().getProperties()).containsEntry("code", "resource-conflict");
    }

    @Test
    void handleUnavailable() {
        ResponseEntity<ProblemDetail> res = handler.handleUnavailable(
                new ServiceUnavailableException("down"), req("/a"));
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        assertThat(res.getBody().getProperties()).containsEntry("code", "dependency-unavailable");
    }

    @Test
    void handleValidation() throws Exception {
        Method m = Sample.class.getDeclaredMethod("validated", String.class);
        var parameter = new org.springframework.core.MethodParameter(m, 0);
        BeanPropertyBindingResult errors = new BeanPropertyBindingResult(new Object(), "o");
        errors.addError(new FieldError("o", "name", "must not be blank"));
        var ex = new MethodArgumentNotValidException(parameter, errors);

        ResponseEntity<ProblemDetail> res = handler.handleValidation(ex, req("/a"));
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(res.getBody().getProperties()).containsKey("fieldErrors");
    }

    @Test
    void handleConstraint() {
        ResponseEntity<ProblemDetail> res = handler.handleConstraint(
                new ConstraintViolationException("bad", null), req("/a"));
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void handleUnreadable() {
        ResponseEntity<ProblemDetail> res = handler.handleUnreadable(
                new HttpMessageNotReadableException("x"), req("/a"));
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void handleBadRequestParams() {
        ResponseEntity<ProblemDetail> res = handler.handleBadRequest(
                new MissingServletRequestParameterException("id", "Long"), req("/a"));
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void handleBadRequestTypeMismatch() throws Exception {
        Method m = Sample.class.getDeclaredMethod("validated", String.class);
        var parameter = new org.springframework.core.MethodParameter(m, 0);
        ResponseEntity<ProblemDetail> res = handler.handleBadRequest(
                new MethodArgumentTypeMismatchException("x", Long.class, "id", parameter, null), req("/a"));
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void handleAuthentication_badCredentials() {
        ResponseEntity<ProblemDetail> res = handler.handleAuthentication(
                new BadCredentialsException("bad"), req("/a"));
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(res.getBody().getProperties()).containsEntry("code", "invalid-credentials");
        assertThat(res.getBody().getDetail()).isEqualTo("Invalid username or password");
    }

    @Test
    void handleAuthentication_other() {
        ResponseEntity<ProblemDetail> res = handler.handleAuthentication(
                new InsufficientAuthenticationException("need more"), req("/a"));
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(res.getBody().getProperties()).containsEntry("code", "authentication-failed");
    }

    @Test
    void handleOptimisticLock() {
        ResponseEntity<ProblemDetail> res = handler.handleOptimisticLock(
                new OptimisticLockException(), req("/a"));
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(res.getBody().getProperties()).containsEntry("code", "concurrent-update");
    }

    @Test
    void handleBusinessRule() {
        ResponseEntity<ProblemDetail> res = handler.handleBusinessRule(
                new IllegalStateException("invalid state"), req("/a"));
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.UNPROCESSABLE_ENTITY);
    }

    @Test
    void handleDataIntegrity() {
        ResponseEntity<ProblemDetail> res = handler.handleDataIntegrity(
                new DataIntegrityViolationException("dup"), req("/a"));
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void handleGeneric() {
        ResponseEntity<ProblemDetail> res = handler.handleGeneric(
                new RuntimeException("boom"), req("/a"));
        assertThat(res.getStatusCode()).isEqualTo(HttpStatus.INTERNAL_SERVER_ERROR);
        assertThat(res.getBody().getProperties()).containsEntry("code", "internal-error");
    }

    @SuppressWarnings("unused")
    private static class Sample {
        void validated(String name) {
        }
    }
}
