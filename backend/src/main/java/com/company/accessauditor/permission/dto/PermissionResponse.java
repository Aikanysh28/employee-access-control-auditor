package com.company.accessauditor.permission.dto;

import com.company.accessauditor.common.domain.EntityStatus;
import java.time.Instant;
import java.util.UUID;

public record PermissionResponse(
        UUID id,
        String name,
        String description,
        String resource,
        String action,
        EntityStatus status,
        Instant createdAt,
        Instant updatedAt) {
}
