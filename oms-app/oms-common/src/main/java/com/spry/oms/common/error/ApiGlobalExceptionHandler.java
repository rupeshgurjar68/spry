package com.spry.oms.common.error;

import com.spry.oms.common.exception.ConflictException;
import com.spry.oms.common.exception.NotFoundException;
import com.spry.oms.common.exception.ServiceUnavailableException;
import jakarta.persistence.OptimisticLockException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * RFC 7807 Problem Details for HTTP APIs — consistent error shape across domain services.
 * Success payloads remain {@code ApiResponse<T>}; errors use {@link ProblemDetail}.
 */
@RestControllerAdvice
public class ApiGlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiGlobalExceptionHandler.class);

    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<ProblemDetail> handleNotFound(NotFoundException ex, HttpServletRequest request) {
        log.warn("Not found: {} — {}", request.getRequestURI(), ex.getMessage());
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(OmsProblemDetails.create(HttpStatus.NOT_FOUND, OmsProblemDetailCodes.RESOURCE_NOT_FOUND, ex.getMessage(), request, null));
    }

    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<ProblemDetail> handleConflict(ConflictException ex, HttpServletRequest request) {
        log.warn("Conflict: {} — {}", request.getRequestURI(), ex.getMessage());
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(OmsProblemDetails.create(HttpStatus.CONFLICT, OmsProblemDetailCodes.RESOURCE_CONFLICT, ex.getMessage(), request, null));
    }

    @ExceptionHandler(ServiceUnavailableException.class)
    public ResponseEntity<ProblemDetail> handleUnavailable(ServiceUnavailableException ex, HttpServletRequest request) {
        log.warn("Service unavailable: {} — {}", request.getRequestURI(), ex.getMessage());
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(OmsProblemDetails.create(HttpStatus.SERVICE_UNAVAILABLE, OmsProblemDetailCodes.DEPENDENCY_UNAVAILABLE, ex.getMessage(), request, null));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ProblemDetail> handleValidation(MethodArgumentNotValidException ex, HttpServletRequest request) {
        Map<String, String> fieldErrors = ex.getBindingResult().getFieldErrors().stream()
                .collect(Collectors.toMap(FieldError::getField, FieldError::getDefaultMessage, (a, b) -> a, LinkedHashMap::new));
        log.warn("Validation failed {} — {}", request.getRequestURI(), fieldErrors);
        ProblemDetail pd = OmsProblemDetails.create(HttpStatus.BAD_REQUEST, OmsProblemDetailCodes.VALIDATION_FAILED,
                OmsProblemDetailCodes.Messages.VALIDATION_FAILED, request, fieldErrors);
        return ResponseEntity.badRequest().body(pd);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ProblemDetail> handleConstraint(ConstraintViolationException ex, HttpServletRequest request) {
        log.warn("Constraint violation: {} — {}", request.getRequestURI(), ex.getMessage());
        return ResponseEntity.badRequest()
                .body(OmsProblemDetails.create(HttpStatus.BAD_REQUEST, OmsProblemDetailCodes.CONSTRAINT_VIOLATION, ex.getMessage(), request, null));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ProblemDetail> handleUnreadable(HttpMessageNotReadableException ex, HttpServletRequest request) {
        log.warn("Malformed JSON: {} — {}", request.getRequestURI(), ex.getMessage());
        return ResponseEntity.badRequest()
                .body(OmsProblemDetails.create(HttpStatus.BAD_REQUEST, OmsProblemDetailCodes.MALFORMED_JSON,
                        OmsProblemDetailCodes.Messages.MALFORMED_JSON, request, null));
    }

    @ExceptionHandler({MissingServletRequestParameterException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<ProblemDetail> handleBadRequest(Exception ex, HttpServletRequest request) {
        log.warn("Bad request: {} — {}", request.getRequestURI(), ex.getMessage());
        return ResponseEntity.badRequest()
                .body(OmsProblemDetails.create(HttpStatus.BAD_REQUEST, OmsProblemDetailCodes.BAD_REQUEST, ex.getMessage(), request, null));
    }

    /**
     * Wrong password / bad credentials on login — must not fall through to {@link #handleGeneric}
     * and must not rely on the default servlet {@code AuthenticationEntryPoint} body.
     */
    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ProblemDetail> handleAuthentication(AuthenticationException ex, HttpServletRequest request) {
        log.warn("Authentication failed: {} — {}", request.getRequestURI(), ex.getMessage());
        String detail = ex.getMessage() != null ? ex.getMessage() : OmsProblemDetailCodes.Messages.AUTHENTICATION_FAILED;
        if (ex instanceof BadCredentialsException) {
            detail = OmsProblemDetailCodes.Messages.INVALID_CREDENTIALS;
        }
        String code = ex instanceof BadCredentialsException ? OmsProblemDetailCodes.INVALID_CREDENTIALS : OmsProblemDetailCodes.AUTHENTICATION_FAILED;
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(OmsProblemDetails.create(HttpStatus.UNAUTHORIZED, code, detail, request, null));
    }

    @ExceptionHandler(OptimisticLockException.class)
    public ResponseEntity<ProblemDetail> handleOptimisticLock(OptimisticLockException ex, HttpServletRequest request) {
        log.warn("Optimistic lock: {} — {}", request.getRequestURI(), ex.getMessage());
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(OmsProblemDetails.create(HttpStatus.CONFLICT, OmsProblemDetailCodes.CONCURRENT_UPDATE,
                        OmsProblemDetailCodes.Messages.CONCURRENT_UPDATE, request, null));
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<ProblemDetail> handleBusinessRule(IllegalStateException ex, HttpServletRequest request) {
        log.warn("Business rule: {} — {}", request.getRequestURI(), ex.getMessage());
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY)
                .body(OmsProblemDetails.create(HttpStatus.UNPROCESSABLE_ENTITY, OmsProblemDetailCodes.BUSINESS_RULE, ex.getMessage(), request, null));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ProblemDetail> handleDataIntegrity(DataIntegrityViolationException ex, HttpServletRequest request) {
        log.warn("Data integrity: {} — {}", request.getRequestURI(), ex.getMessage());
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(OmsProblemDetails.create(HttpStatus.CONFLICT, OmsProblemDetailCodes.DATA_INTEGRITY,
                        OmsProblemDetailCodes.Messages.DATA_INTEGRITY, request, null));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetail> handleGeneric(Exception ex, HttpServletRequest request) {
        log.error("Unhandled error: {}", request.getRequestURI(), ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(OmsProblemDetails.create(HttpStatus.INTERNAL_SERVER_ERROR, OmsProblemDetailCodes.INTERNAL_ERROR,
                        OmsProblemDetailCodes.Messages.INTERNAL_ERROR, request, null));
    }
}
