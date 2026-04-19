package com.library.lms.exception;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import java.util.HashMap;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.TransientDataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    private static final String CORRELATION_MDC_KEY = "correlationId";

    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleNotFound(NotFoundException ex, HttpServletRequest request) {
        log.warn("Not found: {} | method={} path={} correlationId={}",
                ex.getMessage(), request.getMethod(), request.getRequestURI(), correlationId());
        return respond(request, HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND, "Not Found", ex.getMessage());
    }

    @ExceptionHandler(BadRequestException.class)
    public ResponseEntity<ApiErrorResponse> handleBadRequest(BadRequestException ex, HttpServletRequest request) {
        log.warn("Bad request: {} | method={} path={} correlationId={}",
                ex.getMessage(), request.getMethod(), request.getRequestURI(), correlationId());
        return respond(request, HttpStatus.BAD_REQUEST, ErrorCode.BAD_REQUEST, "Bad Request", ex.getMessage());
    }

    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<ApiErrorResponse> handleConflict(ConflictException ex, HttpServletRequest request) {
        log.warn("Conflict: {} | method={} path={} correlationId={}",
                ex.getMessage(), request.getMethod(), request.getRequestURI(), correlationId());
        return respond(request, HttpStatus.CONFLICT, ErrorCode.CONFLICT, "Conflict", ex.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> handleValidation(
            MethodArgumentNotValidException ex, HttpServletRequest request) {
        Map<String, String> violations = new HashMap<>();
        for (FieldError fieldError : ex.getBindingResult().getFieldErrors()) {
            violations.put(fieldError.getField(), fieldError.getDefaultMessage());
        }
        log.warn("Validation failed: {} field error(s) | method={} path={} correlationId={} violations={}",
                ex.getBindingResult().getFieldErrorCount(),
                request.getMethod(),
                request.getRequestURI(),
                correlationId(),
                violations);
        ApiErrorResponse body = ApiErrorResponse.builder()
                .timestamp(java.time.Instant.now())
                .status(HttpStatus.BAD_REQUEST.value())
                .error("Validation failed")
                .message("One or more fields are invalid.")
                .path(request.getRequestURI())
                .correlationId(correlationId())
                .code(ErrorCode.VALIDATION_FAILED)
                .violations(violations)
                .build();
        return ResponseEntity.badRequest().body(body);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiErrorResponse> handleConstraint(
            ConstraintViolationException ex, HttpServletRequest request) {
        log.warn("Constraint violation: {} | method={} path={} correlationId={}",
                ex.getMessage(), request.getMethod(), request.getRequestURI(), correlationId());
        return respond(request, HttpStatus.BAD_REQUEST, ErrorCode.BAD_REQUEST, "Bad Request", ex.getMessage());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiErrorResponse> handleUnreadableJson(
            HttpMessageNotReadableException ex, HttpServletRequest request) {
        log.warn("Malformed request body | method={} path={} correlationId={} detail={}",
                request.getMethod(), request.getRequestURI(), correlationId(), ex.getMostSpecificCause().getMessage());
        return respond(
                request,
                HttpStatus.BAD_REQUEST,
                ErrorCode.BAD_REQUEST,
                "Bad Request",
                "Request body is missing or not valid JSON.");
    }

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ApiErrorResponse> handleBadCredentials(
            BadCredentialsException ex, HttpServletRequest request) {
        log.warn("Authentication failed | method={} path={} correlationId={}",
                request.getMethod(), request.getRequestURI(), correlationId());
        return respond(request, HttpStatus.UNAUTHORIZED, ErrorCode.UNAUTHORIZED, "Unauthorized", "Invalid credentials");
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiErrorResponse> handleAccessDenied(
            AccessDeniedException ex, HttpServletRequest request) {
        log.warn("Access denied: {} | method={} path={} correlationId={}",
                ex.getMessage(), request.getMethod(), request.getRequestURI(), correlationId());
        return respond(
                request,
                HttpStatus.FORBIDDEN,
                ErrorCode.FORBIDDEN,
                "Forbidden",
                "You do not have permission to perform this operation.");
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiErrorResponse> handleDataIntegrity(
            DataIntegrityViolationException ex, HttpServletRequest request) {
        HttpStatus status = DatabaseErrorClassifier.statusForIntegrityViolation(ex);
        String publicMessage = DatabaseErrorClassifier.publicMessageFor(status);
        log.error("Data integrity violation | method={} path={} correlationId={} resolvedStatus={}",
                request.getMethod(),
                request.getRequestURI(),
                correlationId(),
                status.value(),
                ex);
        return respond(request, status, ErrorCode.DATABASE_INTEGRITY, status.getReasonPhrase(), publicMessage);
    }

    @ExceptionHandler(TransientDataAccessException.class)
    public ResponseEntity<ApiErrorResponse> handleTransientDataAccess(
            TransientDataAccessException ex, HttpServletRequest request) {
        log.error("Transient data access failure | method={} path={} correlationId={}",
                request.getMethod(), request.getRequestURI(), correlationId(), ex);
        return respond(
                request,
                HttpStatus.SERVICE_UNAVAILABLE,
                ErrorCode.DATABASE_TRANSIENT,
                "Service Unavailable",
                "The data store is temporarily unavailable. Please retry later.");
    }

    @ExceptionHandler(DataAccessException.class)
    public ResponseEntity<ApiErrorResponse> handleDataAccess(DataAccessException ex, HttpServletRequest request) {
        log.error("Data access failure | method={} path={} correlationId={}",
                request.getMethod(), request.getRequestURI(), correlationId(), ex);
        return respond(
                request,
                HttpStatus.INTERNAL_SERVER_ERROR,
                ErrorCode.DATABASE_ACCESS,
                "Internal Server Error",
                "A database error occurred. Please try again or contact support if the problem persists.");
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorResponse> handleUnhandled(Exception ex, HttpServletRequest request) {
        log.error("Unhandled exception | method={} path={} correlationId={}",
                request.getMethod(), request.getRequestURI(), correlationId(), ex);
        return respond(
                request,
                HttpStatus.INTERNAL_SERVER_ERROR,
                ErrorCode.INTERNAL_ERROR,
                "Internal Server Error",
                "Unexpected server error.");
    }

    private static ResponseEntity<ApiErrorResponse> respond(
            HttpServletRequest request,
            HttpStatus status,
            ErrorCode code,
            String error,
            String message) {
        ApiErrorResponse body = ApiErrorResponse.builder()
                .timestamp(java.time.Instant.now())
                .status(status.value())
                .error(error)
                .message(message)
                .path(request.getRequestURI())
                .correlationId(correlationId())
                .code(code)
                .build();
        return ResponseEntity.status(status).body(body);
    }

    private static String correlationId() {
        String id = MDC.get(CORRELATION_MDC_KEY);
        return id != null ? id : "N/A";
    }
}
