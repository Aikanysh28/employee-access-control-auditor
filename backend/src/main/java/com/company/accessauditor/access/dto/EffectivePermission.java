package com.company.accessauditor.access.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * A permission an employee effectively holds, listed once even when several assignments grant it.
 *
 * @param sources every role or direct assignment that grants the permission
 */
public record EffectivePermission(UUID permissionId, String name, List<PermissionSource> sources) {

    public EffectivePermission {
        sources = List.copyOf(sources);
    }

    /**
     * One assignment granting the permission.
     *
     * @param roleId   the granting role, or {@code null} for a direct assignment
     * @param roleName the granting role's name, or {@code null} for a direct assignment
     */
    public record PermissionSource(AssignmentType source, UUID assignmentId, UUID roleId, String roleName,
                                   Instant expiresAt) {
    }
}
