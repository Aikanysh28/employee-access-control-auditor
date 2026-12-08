package com.company.accessauditor.auditlog.dto;

import com.company.accessauditor.auditlog.entity.AuditAction;
import com.company.accessauditor.auditlog.entity.AuditTargetType;
import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
import java.util.UUID;

public record AuditLogResponse(
        UUID id,
        UUID actorId,
        AuditAction action,
        AuditTargetType targetType,
        UUID targetId,
        JsonNode oldValue,
        JsonNode newValue,
        Instant createdAt) {
}
