package com.company.accessauditor.user.dto;

import com.company.accessauditor.common.domain.EntityStatus;
import com.company.accessauditor.user.entity.SystemRoleName;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;

/**
 * Public view of an application user. The password hash is intentionally absent.
 */
public record UserResponse(
        UUID id,
        String email,
        EntityStatus status,
        Set<SystemRoleName> systemRoles,
        Instant createdAt,
        Instant updatedAt) {
}
