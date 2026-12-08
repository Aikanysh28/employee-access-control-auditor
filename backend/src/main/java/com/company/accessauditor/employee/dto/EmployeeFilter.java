package com.company.accessauditor.employee.dto;

import com.company.accessauditor.common.domain.EntityStatus;
import java.util.UUID;

/**
 * Optional employee search criteria; {@code null} means "any". {@code search} matches name,
 * email or employee number.
 */
public record EmployeeFilter(String search, UUID departmentId, EntityStatus status, String jobTitle) {
}
