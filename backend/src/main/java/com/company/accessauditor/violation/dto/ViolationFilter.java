package com.company.accessauditor.violation.dto;

import com.company.accessauditor.common.domain.Severity;
import com.company.accessauditor.violation.entity.ViolationStatus;
import com.company.accessauditor.violation.entity.ViolationType;
import java.time.Instant;
import java.util.UUID;

/**
 * Optional filters of the violation search; {@code null} means "any". {@code from} is inclusive and
 * {@code to} exclusive, both applied to the first detection time.
 */
public record ViolationFilter(
        Severity severity,
        ViolationStatus status,
        ViolationType violationType,
        UUID employeeId,
        UUID auditRunId,
        Instant from,
        Instant to) {
}
