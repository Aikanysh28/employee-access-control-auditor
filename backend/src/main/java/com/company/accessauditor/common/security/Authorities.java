package com.company.accessauditor.common.security;

/**
 * Authorization expressions for {@code @PreAuthorize}, based on the application's system roles.
 * Business roles of employees are never used for authorization.
 */
public final class Authorities {

    public static final String ADMIN = "hasRole('ADMIN')";
    public static final String ADMIN_OR_AUDITOR = "hasAnyRole('ADMIN', 'AUDITOR')";
    public static final String ANY_SYSTEM_ROLE = "hasAnyRole('ADMIN', 'AUDITOR', 'VIEWER')";

    private Authorities() {
    }
}
