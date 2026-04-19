package com.spry.oms.common.security;

/**
 * HTTP Authorization header scheme for bearer tokens.
 */
public final class OmsHttpAuth {

    /** Token type in JSON login responses (RFC 6750 scheme name, no trailing space). */
    public static final String BEARER_SCHEME = "Bearer";

    public static final String BEARER_PREFIX = BEARER_SCHEME + " ";

    private OmsHttpAuth() {
    }
}
