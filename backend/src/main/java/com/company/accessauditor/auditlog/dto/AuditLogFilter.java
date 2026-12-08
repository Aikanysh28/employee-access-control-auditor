package com.company.accessauditor.auditlog.dto;

import com.company.accessauditor.auditlog.entity.AuditAction;
import com.company.accessauditor.auditlog.entity.AuditTargetType;
import java.time.Instant;
import java.util.UUID;

/**
 * Optional filters of the audit log search; {@code null} means "any".
 */
public record AuditLogFilter(
        UUID actorId,
        AuditAction action,
        AuditTargetType targetType,
        UUID targetId,
        Instant from,
        Instant to) {
}
