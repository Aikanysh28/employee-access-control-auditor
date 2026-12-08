package com.company.accessauditor.permission.dto;

import com.company.accessauditor.common.validation.CodeNaming;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreatePermissionRequest(
        @NotBlank @Size(max = 100) @Pattern(regexp = CodeNaming.NAME_PATTERN, message = CodeNaming.NAME_MESSAGE)
        String name,
        @Size(max = 500) String description,
        @NotBlank @Size(max = 100) String resource,
        @NotBlank @Size(max = 50) String action) {
}
