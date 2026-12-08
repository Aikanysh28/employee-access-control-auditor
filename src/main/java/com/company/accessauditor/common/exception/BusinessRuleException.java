package com.company.accessauditor.common.exception;

/**
 * Thrown when a syntactically valid request violates a business rule.
 * Mapped to 422 Unprocessable Entity.
 */
public class BusinessRuleException extends RuntimeException {

    public BusinessRuleException(String message) {
        super(message);
    }
}
