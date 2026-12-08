package com.company.accessauditor.policy.dto;

import com.company.accessauditor.common.domain.EntityStatus;
import com.company.accessauditor.policy.entity.PolicyType;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record PolicyResponse(
        UUID id,
        String name,
        PolicyType policyType,
        String jobTitle,
        UUID departmentId,
        String departmentName,
        EntityStatus status,
        List<PermissionRef> allowedPermissions,
        Instant createdAt,
        Instant updatedAt) {
}
