package com.company.accessauditor.security.dto;

import java.util.Set;
import java.util.UUID;

/**
 * The signed-in user and their system roles, used by the frontend for navigation and role display.
 */
public record CurrentUserResponse(UUID id, String email, Set<String> systemRoles) {
}
