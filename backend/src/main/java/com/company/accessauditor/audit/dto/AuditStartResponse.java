package com.company.accessauditor.audit.dto;

import com.company.accessauditor.audit.entity.AuditRunStatus;
import java.time.Instant;
import java.util.UUID;

public record AuditStartResponse(UUID auditId, AuditRunStatus status, Instant startedAt) {
}
