package com.company.accessauditor.audit.rule;

import com.company.accessauditor.audit.engine.AuditContext;
import com.company.accessauditor.common.domain.Severity;
import com.company.accessauditor.violation.entity.ViolationType;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Flags effective permissions that the department policy of the employee does not allow.
 */
@Component
public class UnauthorizedDepartmentAccessRule implements AuditRule {

    public static final String RULE_ID = "UNAUTHORIZED_DEPARTMENT_ACCESS";
    private static final Severity SEVERITY = Severity.HIGH;

    @Override
    public ViolationType getViolationType() {
        return ViolationType.UNAUTHORIZED_DEPARTMENT_ACCESS;
    }

    @Override
    public List<ViolationResult> evaluate(AuditContext context) {
        return context.departmentPolicy()
                .map(policy -> PolicyPermissionCheck.notAllowedPermissions(context, policy, RULE_ID, SEVERITY,
                        (permission, matchedPolicy) -> "Permission %s (%s) is not allowed in department '%s' by policy '%s'"
                                .formatted(permission.name(), GrantDescriptions.grantedBy(permission),
                                        context.employee().departmentName(), matchedPolicy.name())))
                .orElse(List.of());
    }
}
