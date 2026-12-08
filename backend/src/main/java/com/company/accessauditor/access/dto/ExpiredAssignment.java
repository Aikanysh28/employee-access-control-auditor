package com.company.accessauditor.access.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * An assignment whose expiry date has passed while it is still marked ACTIVE.
 *
 * @param targetId   the role id or, for a direct assignment, the permission id
 * @param targetName the role or permission name
 */
public record ExpiredAssignment(
        UUID employeeId,
        AssignmentType type,
        UUID assignmentId,
        UUID targetId,
        String targetName,
        Instant expiresAt) {
}
