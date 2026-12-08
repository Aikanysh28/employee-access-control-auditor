package com.company.accessauditor.employee.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Body of employee create and update requests.
 */
public record EmployeeRequest(
        @NotBlank @Size(max = 50) String employeeNumber,
        @NotBlank @Size(max = 100) String firstName,
        @NotBlank @Size(max = 100) String lastName,
        @NotBlank @Email @Size(max = 254) String email,
        @NotNull UUID departmentId,
        @NotBlank @Size(max = 100) String jobTitle,
        @NotNull @PastOrPresent LocalDate hiredAt) {
}
