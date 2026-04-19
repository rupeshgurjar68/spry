package com.spry.oms.common.security;

/**
 * Prefix for Spring Security {@link org.springframework.security.core.GrantedAuthority} derived from JWT roles.
 */
public final class OmsSecurityAuthorities {

    public static final String ROLE_PREFIX = "ROLE_";

    private OmsSecurityAuthorities() {
    }
}
