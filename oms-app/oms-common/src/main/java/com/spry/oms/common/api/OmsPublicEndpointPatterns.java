package com.spry.oms.common.api;

/**
 * Ant-style path patterns commonly opened for documentation, health, and auth endpoints in servlet security.
 */
public final class OmsPublicEndpointPatterns {

    public static final String API_V1_AUTH_ALL = OmsApiPaths.V1 + "/auth/**";
    public static final String SWAGGER_UI = "/swagger-ui/**";
    public static final String SWAGGER_UI_HTML = "/swagger-ui.html";
    public static final String V3_API_DOCS = "/v3/api-docs/**";
    public static final String H2_CONSOLE = "/h2-console/**";
    public static final String ACTUATOR = "/actuator/**";
    public static final String SWAGGER_ROOT = "/swagger/**";

    private OmsPublicEndpointPatterns() {
    }
}
