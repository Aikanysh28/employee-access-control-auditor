package com.company.accessauditor.policy.dto;

import com.company.accessauditor.common.domain.EntityStatus;
import com.company.accessauditor.common.domain.Severity;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record SodRuleResponse(
        UUID id,
        String name,
        String description,
        Severity severity,
        EntityStatus status,
        List<PermissionRef> conflictingPermissions,
        Instant createdAt,
        Instant updatedAt) {
}
