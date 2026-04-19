package com.spry.oms.common.exception;

/**
 * Thrown when an operation conflicts with current state (e.g. duplicate unique key).
 */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
