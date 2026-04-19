package com.spry.oms.common.error;

/**
 * Stable machine-readable {@code code} values for RFC 7807 problem responses (see {@link OmsProblemDetails}).
 */
public final class OmsProblemDetailCodes {

    public static final String RESOURCE_NOT_FOUND = "resource-not-found";
    public static final String RESOURCE_CONFLICT = "resource-conflict";
    public static final String DEPENDENCY_UNAVAILABLE = "dependency-unavailable";
    public static final String VALIDATION_FAILED = "validation-failed";
    public static final String CONSTRAINT_VIOLATION = "constraint-violation";
    public static final String MALFORMED_JSON = "malformed-json";
    public static final String BAD_REQUEST = "bad-request";
    public static final String INVALID_CREDENTIALS = "invalid-credentials";
    public static final String AUTHENTICATION_FAILED = "authentication-failed";
    public static final String CONCURRENT_UPDATE = "concurrent-update";
    public static final String BUSINESS_RULE = "business-rule";
    public static final String DATA_INTEGRITY = "data-integrity";
    public static final String INTERNAL_ERROR = "internal-error";
    public static final String UNAUTHORIZED = "unauthorized";
    public static final String INVALID_TOKEN = "invalid-token";

    /** User-visible default detail strings (when not taken from an exception message). */
    public static final class Messages {
        public static final String VALIDATION_FAILED = "Request validation failed";
        public static final String MALFORMED_JSON = "Malformed or unreadable request body";
        public static final String AUTHENTICATION_FAILED = "Authentication failed";
        public static final String INVALID_CREDENTIALS = "Invalid username or password";
        public static final String CONCURRENT_UPDATE = "Concurrent update detected; retry the operation";
        public static final String DATA_INTEGRITY = "Data constraint violated";
        public static final String INTERNAL_ERROR = "An unexpected error occurred";
        public static final String AUTH_REQUIRED = "Authentication is required";
        public static final String INVALID_ACCESS_TOKEN = "Invalid or expired access token";

        private Messages() {
        }
    }

    private OmsProblemDetailCodes() {
    }
}
