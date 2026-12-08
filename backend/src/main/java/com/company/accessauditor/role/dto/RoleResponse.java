package com.company.accessauditor.role.dto;

import com.company.accessauditor.common.domain.EntityStatus;
import com.company.accessauditor.permission.dto.PermissionResponse;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record RoleResponse(
        UUID id,
        String name,
        String description,
        EntityStatus status,
        List<PermissionResponse> permissions,
        Instant createdAt,
        Instant updatedAt) {
}
