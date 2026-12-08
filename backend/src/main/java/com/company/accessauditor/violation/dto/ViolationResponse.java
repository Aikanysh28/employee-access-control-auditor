package com.company.accessauditor.violation.dto;

import com.company.accessauditor.common.domain.Severity;
import com.company.accessauditor.violation.entity.ViolationStatus;
import com.company.accessauditor.violation.entity.ViolationType;
import java.time.Instant;
import java.util.UUID;

public record ViolationResponse(
        UUID id,
        UUID employeeId,
        String employeeNumber,
        String employeeName,
        UUID auditRunId,
        UUID lastAuditRunId,
        String ruleId,
        ViolationType violationType,
        Severity severity,
        String description,
        ViolationStatus status,
        Instant detectedAt,
        Instant lastDetectedAt,
        Instant conditionClearedAt,
        Instant resolvedAt,
        UUID resolvedBy) {
}
