package com.company.accessauditor.common.security;

import java.util.Set;
import java.util.UUID;

/**
 * The application user behind the current request, with system roles loaded from the database.
 */
public record AuthenticatedUser(UUID id, String email, Set<String> systemRoles) {

    public AuthenticatedUser {
        systemRoles = Set.copyOf(systemRoles);
    }
}
