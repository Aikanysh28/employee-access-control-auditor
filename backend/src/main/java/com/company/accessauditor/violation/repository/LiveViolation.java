package com.company.accessauditor.violation.repository;

import com.company.accessauditor.violation.entity.ViolationStatus;
import java.util.UUID;

/**
 * Projection of a violation that still represents its issue and blocks a new record for the same
 * fingerprint.
 */
public record LiveViolation(UUID id, String fingerprint, ViolationStatus status) {

    public boolean isSuppressed() {
        return status == ViolationStatus.FALSE_POSITIVE;
    }
}
