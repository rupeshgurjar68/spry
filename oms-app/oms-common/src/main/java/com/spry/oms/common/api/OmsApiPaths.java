package com.spry.oms.common.api;

/**
 * REST path prefixes and segments shared across services (Feign, controllers).
 */
public final class OmsApiPaths {

    public static final String V1 = "/api/v1";
    public static final String AUTH = V1 + "/auth";
    public static final String ORDERS = V1 + "/orders";
    public static final String BOOKS = V1 + "/books";
    public static final String CUSTOMERS = V1 + "/customers";
    public static final String NOTIFICATIONS = V1 + "/notifications";

    /** Path template for Feign / MVC: {@code /api/v1/customers/{id}} */
    public static final String CUSTOMER_BY_ID = CUSTOMERS + "/{id}";

    private OmsApiPaths() {
    }
}
