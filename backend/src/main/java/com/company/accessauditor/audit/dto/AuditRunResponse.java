package com.company.accessauditor.audit.dto;

import com.company.accessauditor.audit.entity.AuditRunStatus;
import com.company.accessauditor.audit.entity.AuditTriggerType;
import java.time.Instant;
import java.util.UUID;

public record AuditRunResponse(
        UUID id,
        AuditRunStatus status,
        AuditTriggerType triggerType,
        UUID startedBy,
        Instant startedAt,
        Instant completedAt,
        int totalEmployees,
        int totalViolations,
        int employeesWithoutJobTitlePolicy,
        int employeesWithoutDepartmentPolicy,
        String errorMessage) {
}
