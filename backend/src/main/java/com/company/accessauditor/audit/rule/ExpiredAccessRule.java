package com.company.accessauditor.audit.rule;

import com.company.accessauditor.access.dto.AssignmentType;
import com.company.accessauditor.access.dto.ExpiredAssignment;
import com.company.accessauditor.audit.engine.AuditContext;
import com.company.accessauditor.common.domain.Severity;
import com.company.accessauditor.violation.entity.ViolationType;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Flags assignments that expired but are still marked ACTIVE. The audit does not change them.
 */
@Component
public class ExpiredAccessRule implements AuditRule {

    public static final String RULE_ID = "EXPIRED_ACCESS";
    private static final Severity SEVERITY = Severity.MEDIUM;

    @Override
    public ViolationType getViolationType() {
        return ViolationType.EXPIRED_ACCESS;
    }

    @Override
    public List<ViolationResult> evaluate(AuditContext context) {
        return context.expiredAssignments().stream()
                .map(ExpiredAccessRule::toResult)
                .toList();
    }

    private static ViolationResult toResult(ExpiredAssignment assignment) {
        String what = assignment.type() == AssignmentType.ROLE
                ? "Role assignment '%s'".formatted(assignment.targetName())
                : "Direct permission assignment %s".formatted(assignment.targetName());
        return new ViolationResult(
                RULE_ID,
                SEVERITY,
                "%s expired at %s but is still marked ACTIVE".formatted(what, assignment.expiresAt()),
                "assignment=" + assignment.assignmentId());
    }
}
