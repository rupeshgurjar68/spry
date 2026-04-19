package com.library.lms.exception;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;

/**
 * Maps persistence exceptions to HTTP semantics without exposing driver-specific text to clients.
 */
final class DatabaseErrorClassifier {

    private DatabaseErrorClassifier() {}

    static HttpStatus statusForIntegrityViolation(DataIntegrityViolationException ex) {
        if (ex instanceof DuplicateKeyException) {
            return HttpStatus.CONFLICT;
        }
        String msg = messageOf(ex);
        if (msg.contains("unique") || msg.contains("duplicate")) {
            return HttpStatus.CONFLICT;
        }
        if (msg.contains("foreign key")
                || msg.contains("referential")
                || msg.contains("integrity constraint")) {
            return HttpStatus.BAD_REQUEST;
        }
        return HttpStatus.CONFLICT;
    }

    static String publicMessageFor(HttpStatus status) {
        if (status == HttpStatus.BAD_REQUEST) {
            return "The request could not be applied because related data is missing or invalid.";
        }
        return "The operation conflicts with existing data (for example a duplicate unique value).";
    }

    private static String messageOf(DataIntegrityViolationException ex) {
        Throwable cause = ex.getMostSpecificCause();
        String m = cause.getMessage();
        return m != null ? m.toLowerCase() : "";
    }
}
