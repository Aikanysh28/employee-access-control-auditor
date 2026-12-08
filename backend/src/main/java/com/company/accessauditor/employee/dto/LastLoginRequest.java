package com.company.accessauditor.employee.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import java.time.Instant;

/**
 * Last login of the employee to the organization's corporate systems (not to this application).
 */
public record LastLoginRequest(@NotNull @PastOrPresent Instant lastLoginAt) {
}
