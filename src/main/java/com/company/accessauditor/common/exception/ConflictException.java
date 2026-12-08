package com.company.accessauditor.common.exception;

/**
 * Thrown when a request conflicts with the current state, such as a duplicate unique value
 * or a duplicate active assignment. Mapped to 409 Conflict.
 */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
