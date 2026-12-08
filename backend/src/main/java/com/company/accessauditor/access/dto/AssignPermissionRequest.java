package com.company.accessauditor.access.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

/**
 * @param expiresAt end of temporary access, or {@code null} for permanent access
 */
public record AssignPermissionRequest(
        @NotNull UUID permissionId,
        @Future Instant expiresAt,
        @Size(max = 500) String reason) {
}
