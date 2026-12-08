package com.company.accessauditor.access.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * An employee holding an active assignment of a business role.
 */
public record RoleMemberResponse(
        UUID assignmentId,
        UUID employeeId,
        String employeeNumber,
        String firstName,
        String lastName,
        String departmentName,
        Instant assignedAt,
        Instant expiresAt) {
}
