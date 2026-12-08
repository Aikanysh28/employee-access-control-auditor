package com.company.accessauditor.permission.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * The permission name is immutable; only descriptive fields can be updated.
 */
public record UpdatePermissionRequest(
        @Size(max = 500) String description,
        @NotBlank @Size(max = 100) String resource,
        @NotBlank @Size(max = 50) String action) {
}
