package com.poketeambuilder.infrastructure.exceptions;

/** Thrown when a value fails a rule that depends on stored state, so bean validation can't check it. Maps to HTTP 400. */
public class InvalidInputException extends RuntimeException {

    public InvalidInputException(String message) {
        super(message);
    }
}
