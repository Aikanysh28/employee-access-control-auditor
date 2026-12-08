package com.company.accessauditor.policy.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.Set;
import java.util.UUID;

/**
 * The policy's type and target cannot change; create a new policy for another target instead.
 */
public record UpdatePolicyRequest(
        @NotBlank @Size(max = 100) String name,
        @NotNull Set<@NotNull UUID> allowedPermissionIds) {
}
