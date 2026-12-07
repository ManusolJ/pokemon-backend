package com.poketeambuilder.infrastructure.exceptions;

/**
 * Thrown when a write is based on an outdated copy of a resource: the client sent a version
 * that is no longer current. Maps to HTTP 409; the client should reload before retrying.
 */
public class StaleResourceException extends RuntimeException {

    public StaleResourceException(String message) {
        super(message);
    }
}
