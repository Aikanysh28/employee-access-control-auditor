package com.company.accessauditor.role.dto;

import com.company.accessauditor.common.validation.CodeNaming;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Body of business role create and update requests.
 */
public record RoleRequest(
        @NotBlank @Size(max = 100) @Pattern(regexp = CodeNaming.NAME_PATTERN, message = CodeNaming.NAME_MESSAGE)
        String name,
        @Size(max = 500) String description) {
}
