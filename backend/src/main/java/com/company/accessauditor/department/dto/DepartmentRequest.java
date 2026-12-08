package com.company.accessauditor.department.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Body of department create and update requests.
 */
public record DepartmentRequest(
        @NotBlank @Size(max = 100) String name,
        @Size(max = 500) String description) {
}
