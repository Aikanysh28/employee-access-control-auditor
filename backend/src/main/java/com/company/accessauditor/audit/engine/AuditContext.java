package com.company.accessauditor.audit.engine;

import com.company.accessauditor.access.dto.EffectivePermission;
import com.company.accessauditor.access.dto.ExpiredAssignment;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Everything audit rules may look at for one employee.
 *
 * @param permissions        effective permissions at {@code auditTime}
 * @param expiredAssignments assignments that expired at {@code auditTime} but are still ACTIVE
 * @param auditTime          the start of the audit run, the reference time of every check
 */
public record AuditContext(
        EmployeeSnapshot employee,
        List<EffectivePermission> permissions,
        List<ExpiredAssignment> expiredAssignments,
        AuditReferenceData referenceData,
        Instant auditTime) {

    public AuditContext {
        permissions = List.copyOf(permissions);
        expiredAssignments = List.copyOf(expiredAssignments);
    }

    public Set<UUID> permissionIds() {
        return permissions.stream().map(EffectivePermission::permissionId).collect(Collectors.toSet());
    }

    public Optional<PolicySnapshot> jobTitlePolicy() {
        return referenceData.jobTitlePolicyFor(employee.jobTitle());
    }

    public Optional<PolicySnapshot> departmentPolicy() {
        return referenceData.departmentPolicyFor(employee.departmentId());
    }
}
