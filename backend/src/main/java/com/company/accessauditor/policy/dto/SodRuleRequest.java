package com.company.accessauditor.policy.dto;

import com.company.accessauditor.common.domain.Severity;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.Set;
import java.util.UUID;

/**
 * Body of SoD rule create and update requests. A conflict needs at least two permissions.
 */
public record SodRuleRequest(
        @NotBlank @Size(max = 100) String name,
        @Size(max = 500) String description,
        @NotNull Severity severity,
        @NotNull @Size(min = 2) Set<@NotNull UUID> conflictingPermissionIds) {
}
