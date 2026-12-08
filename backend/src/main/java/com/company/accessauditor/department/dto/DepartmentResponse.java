package com.company.accessauditor.department.dto;

import com.company.accessauditor.common.domain.EntityStatus;
import java.time.Instant;
import java.util.UUID;

public record DepartmentResponse(
        UUID id,
        String name,
        String description,
        EntityStatus status,
        Instant createdAt,
        Instant updatedAt) {
}
