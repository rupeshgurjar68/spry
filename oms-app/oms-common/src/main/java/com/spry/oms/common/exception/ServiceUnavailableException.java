package com.spry.oms.common.exception;

/**
 * Downstream dependency (e.g. Feign target) is unavailable or circuit is open.
 */
public class ServiceUnavailableException extends RuntimeException {

    public ServiceUnavailableException(String message) {
        super(message);
    }
}
