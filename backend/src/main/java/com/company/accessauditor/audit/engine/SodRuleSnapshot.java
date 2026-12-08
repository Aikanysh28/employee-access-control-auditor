package com.company.accessauditor.audit.engine;

import com.company.accessauditor.common.domain.Severity;
import java.util.Set;
import java.util.UUID;

/**
 * An active Separation of Duties rule as of the start of an audit run.
 */
public record SodRuleSnapshot(UUID id, String name, Severity severity, Set<UUID> conflictingPermissionIds) {

    public SodRuleSnapshot {
        conflictingPermissionIds = Set.copyOf(conflictingPermissionIds);
    }
}
