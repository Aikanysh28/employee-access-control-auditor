package com.company.accessauditor.access.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record EffectivePermissionsResponse(UUID employeeId, Instant calculatedAt, List<EffectivePermission> permissions) {
}
