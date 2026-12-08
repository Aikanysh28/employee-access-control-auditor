package com.company.accessauditor.access.dto;

import com.company.accessauditor.access.entity.AssignmentStatus;
import java.time.Instant;
import java.util.UUID;

/**
 * A role or direct permission assignment. For {@link AssignmentType#ROLE} the role fields are set,
 * for {@link AssignmentType#DIRECT} the permission fields are set.
 *
 * @param effective whether the assignment grants access now
 */
public record AssignmentResponse(
        UUID id,
        UUID employeeId,
        AssignmentType type,
        UUID roleId,
        String roleName,
        UUID permissionId,
        String permissionName,
        AssignmentStatus status,
        boolean effective,
        Instant assignedAt,
        Instant expiresAt,
        Instant revokedAt,
        UUID assignedBy,
        UUID revokedBy,
        String reason) {
}
