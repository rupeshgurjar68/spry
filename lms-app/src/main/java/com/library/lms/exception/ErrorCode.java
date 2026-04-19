package com.library.lms.exception;

/**
 * Stable machine-readable codes for clients and observability (metrics, alerts).
 */
public enum ErrorCode {
    NOT_FOUND,
    BAD_REQUEST,
    VALIDATION_FAILED,
    CONFLICT,
    UNAUTHORIZED,
    FORBIDDEN,
    DATABASE_INTEGRITY,
    DATABASE_ACCESS,
    DATABASE_TRANSIENT,
    INTERNAL_ERROR
}
