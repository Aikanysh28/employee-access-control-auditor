package com.company.accessauditor.violation.dto;

import com.company.accessauditor.violation.entity.ViolationStatus;
import java.time.Instant;
import java.util.UUID;

/**
 * @param changedBy the user who changed the status, or {@code null} when the audit engine created
 *                  the violation
 */
public record ViolationStatusChangeResponse(
        UUID id, ViolationStatus oldStatus, ViolationStatus newStatus, UUID changedBy, Instant changedAt) {
}
