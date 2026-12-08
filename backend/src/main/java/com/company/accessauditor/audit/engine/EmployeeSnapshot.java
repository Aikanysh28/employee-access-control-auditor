package com.company.accessauditor.audit.engine;

import com.company.accessauditor.common.domain.EntityStatus;
import com.company.accessauditor.employee.entity.Employee;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * The employee data audit rules need, detached from persistence.
 */
public record EmployeeSnapshot(
        UUID id,
        String employeeNumber,
        String fullName,
        String jobTitle,
        UUID departmentId,
        String departmentName,
        EntityStatus status,
        Instant lastLoginAt,
        LocalDate hiredAt) {

    public static EmployeeSnapshot of(Employee employee) {
        return new EmployeeSnapshot(
                employee.getId(),
                employee.getEmployeeNumber(),
                employee.getFirstName() + " " + employee.getLastName(),
                employee.getJobTitle(),
                employee.getDepartment().getId(),
                employee.getDepartment().getName(),
                employee.getStatus(),
                employee.getLastLoginAt(),
                employee.getHiredAt());
    }

    public boolean isActive() {
        return status == EntityStatus.ACTIVE;
    }
}
