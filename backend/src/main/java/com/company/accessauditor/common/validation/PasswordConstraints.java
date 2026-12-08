package com.company.accessauditor.common.validation;

/**
 * Length limits for passwords. BCrypt only uses the first 72 bytes of a password, so longer
 * passwords are rejected instead of being silently truncated.
 */
public final class PasswordConstraints {

    public static final int MIN_LENGTH = 8;
    public static final int MAX_LENGTH = 72;

    private PasswordConstraints() {
    }
}
