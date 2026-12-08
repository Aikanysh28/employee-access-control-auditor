package com.company.accessauditor.audit.rule;

import com.company.accessauditor.access.dto.EffectivePermission;
import com.company.accessauditor.audit.engine.AuditContext;
import com.company.accessauditor.audit.engine.PolicySnapshot;
import com.company.accessauditor.common.domain.Severity;
import java.util.List;

/**
 * Shared logic of the policy rules: every effective permission outside the policy is one finding.
 * Without a policy there is nothing to check (NO_POLICY_CONFIGURED is reported by the audit run).
 */
final class PolicyPermissionCheck {

    private PolicyPermissionCheck() {
    }

    interface DescriptionFactory {
        String describe(EffectivePermission permission, PolicySnapshot policy);
    }

    static List<ViolationResult> notAllowedPermissions(AuditContext context, PolicySnapshot policy, String ruleId,
                                                       Severity severity, DescriptionFactory descriptions) {
        return context.permissions().stream()
                .filter(permission -> !policy.allows(permission.permissionId()))
                .map(permission -> new ViolationResult(
                        ruleId,
                        severity,
                        descriptions.describe(permission, policy),
                        "policy=" + policy.id() + ";permission=" + permission.permissionId()))
                .toList();
    }
}
