package com.company.accessauditor.audit.rule;

import com.company.accessauditor.access.dto.AssignmentType;
import com.company.accessauditor.access.dto.EffectivePermission;
import com.company.accessauditor.access.dto.EffectivePermission.PermissionSource;
import com.company.accessauditor.access.dto.ExpiredAssignment;
import com.company.accessauditor.audit.engine.AuditContext;
import com.company.accessauditor.audit.engine.AuditReferenceData;
import com.company.accessauditor.audit.engine.EmployeeSnapshot;
import com.company.accessauditor.audit.engine.PolicySnapshot;
import com.company.accessauditor.audit.engine.SodRuleSnapshot;
import com.company.accessauditor.common.domain.EntityStatus;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Builds audit contexts for rule unit tests.
 */
final class AuditContexts {

    static final Instant AUDIT_TIME = Instant.parse("2026-06-01T02:00:00Z");
    static final String JOB_TITLE = "Accountant";
    static final UUID DEPARTMENT_ID = UUID.randomUUID();

    private EntityStatus status = EntityStatus.ACTIVE;
    private Instant lastLoginAt;
    private LocalDate hiredAt = LocalDate.of(2020, 1, 1);
    private final List<EffectivePermission> permissions = new ArrayList<>();
    private final List<ExpiredAssignment> expired = new ArrayList<>();
    private final Map<String, PolicySnapshot> jobTitlePolicies = new HashMap<>();
    private final Map<UUID, PolicySnapshot> departmentPolicies = new HashMap<>();
    private final List<SodRuleSnapshot> sodRules = new ArrayList<>();
    private final UUID employeeId = UUID.randomUUID();

    static AuditContexts employee() {
        return new AuditContexts();
    }

    static EffectivePermission permission(UUID id, String name) {
        return new EffectivePermission(id, name,
                List.of(new PermissionSource(AssignmentType.DIRECT, UUID.randomUUID(), null, null, null)));
    }

    AuditContexts status(EntityStatus newStatus) {
        this.status = newStatus;
        return this;
    }

    AuditContexts lastLoginAt(Instant moment) {
        this.lastLoginAt = moment;
        return this;
    }

    AuditContexts hiredAt(LocalDate date) {
        this.hiredAt = date;
        return this;
    }

    AuditContexts holding(EffectivePermission... held) {
        permissions.addAll(List.of(held));
        return this;
    }

    AuditContexts expired(ExpiredAssignment assignment) {
        expired.add(assignment);
        return this;
    }

    AuditContexts jobTitlePolicy(PolicySnapshot policy) {
        jobTitlePolicies.put(AuditReferenceData.normalizeJobTitle(JOB_TITLE), policy);
        return this;
    }

    AuditContexts departmentPolicy(PolicySnapshot policy) {
        departmentPolicies.put(DEPARTMENT_ID, policy);
        return this;
    }

    AuditContexts sodRule(SodRuleSnapshot rule) {
        sodRules.add(rule);
        return this;
    }

    UUID employeeId() {
        return employeeId;
    }

    AuditContext build() {
        EmployeeSnapshot snapshot = new EmployeeSnapshot(employeeId, "E-1", "Test Employee", JOB_TITLE,
                DEPARTMENT_ID, "Finance", status, lastLoginAt, hiredAt);
        return new AuditContext(snapshot, permissions, expired,
                new AuditReferenceData(jobTitlePolicies, departmentPolicies, sodRules), AUDIT_TIME);
    }
}
