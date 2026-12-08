package com.company.accessauditor.policy.dto;

import com.company.accessauditor.common.domain.EntityStatus;
import com.company.accessauditor.policy.entity.PolicyType;
import java.time.Instant;
import java.util.UUID;

/**
 * Policy list entry without the permission list, so listing does not load every policy's permissions.
 */
public record PolicySummaryResponse(
        UUID id,
        String name,
        PolicyType policyType,
        String jobTitle,
        UUID departmentId,
        String departmentName,
        EntityStatus status,
        Instant updatedAt) {
}
