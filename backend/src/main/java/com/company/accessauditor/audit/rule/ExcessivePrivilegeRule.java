package com.company.accessauditor.audit.rule;

import com.company.accessauditor.audit.engine.AuditContext;
import com.company.accessauditor.common.domain.Severity;
import com.company.accessauditor.violation.entity.ViolationType;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Flags effective permissions that the job title policy of the employee does not allow.
 */
@Component
public class ExcessivePrivilegeRule implements AuditRule {

    public static final String RULE_ID = "EXCESSIVE_PRIVILEGES";
    private static final Severity SEVERITY = Severity.HIGH;

    @Override
    public ViolationType getViolationType() {
        return ViolationType.EXCESSIVE_PRIVILEGES;
    }

    @Override
    public List<ViolationResult> evaluate(AuditContext context) {
        return context.jobTitlePolicy()
                .map(policy -> PolicyPermissionCheck.notAllowedPermissions(context, policy, RULE_ID, SEVERITY,
                        (permission, matchedPolicy) -> "Permission %s (%s) is not allowed for job title '%s' by policy '%s'"
                                .formatted(permission.name(), GrantDescriptions.grantedBy(permission),
                                        context.employee().jobTitle(), matchedPolicy.name())))
                .orElse(List.of());
    }
}
