package com.company.accessauditor.audit.engine;

import java.util.Set;
import java.util.UUID;

/**
 * An active access policy as of the start of an audit run.
 */
public record PolicySnapshot(UUID id, String name, Set<UUID> allowedPermissionIds) {

    public PolicySnapshot {
        allowedPermissionIds = Set.copyOf(allowedPermissionIds);
    }

    public boolean allows(UUID permissionId) {
        return allowedPermissionIds.contains(permissionId);
    }
}
