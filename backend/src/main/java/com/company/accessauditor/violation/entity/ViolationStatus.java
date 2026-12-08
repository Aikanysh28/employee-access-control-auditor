package com.company.accessauditor.violation.entity;

import java.util.EnumSet;
import java.util.Set;

/**
 * Lifecycle of a violation. OPEN and IN_PROGRESS are active; RESOLVED and FALSE_POSITIVE are
 * final decisions that keep the record for history.
 */
public enum ViolationStatus {
    OPEN,
    IN_PROGRESS,
    RESOLVED,
    FALSE_POSITIVE;

    private static final Set<ViolationStatus> ACTIVE = EnumSet.of(OPEN, IN_PROGRESS);

    public boolean isActive() {
        return ACTIVE.contains(this);
    }

    public boolean isFinal() {
        return !isActive();
    }
}
