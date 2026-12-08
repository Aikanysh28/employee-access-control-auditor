package com.company.accessauditor.common.exception;

/**
 * Thrown when a requested resource does not exist. Mapped to 404 Not Found.
 */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String resourceName, Object identifier) {
        super("%s with id '%s' was not found".formatted(resourceName, identifier));
    }
}
