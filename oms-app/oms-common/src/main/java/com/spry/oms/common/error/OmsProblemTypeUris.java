package com.spry.oms.common.error;

/**
 * {@code ProblemDetail.type} URI prefix for Spry OMS errors.
 */
public final class OmsProblemTypeUris {

    public static final String PREFIX = "urn:spry:oms:problem:";

    public static String forCode(String code) {
        return PREFIX + code;
    }

    private OmsProblemTypeUris() {
    }
}
