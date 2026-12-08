package com.company.accessauditor.employee.dto;

import com.company.accessauditor.common.domain.EntityStatus;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record EmployeeResponse(
        UUID id,
        String employeeNumber,
        String firstName,
        String lastName,
        String email,
        UUID departmentId,
        String departmentName,
        String jobTitle,
        EntityStatus status,
        Instant lastLoginAt,
        LocalDate hiredAt,
        UUID userId,
        Instant createdAt,
        Instant updatedAt) {
}
