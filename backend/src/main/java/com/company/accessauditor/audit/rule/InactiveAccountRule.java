package com.company.accessauditor.audit.rule;

import com.company.accessauditor.audit.engine.AuditContext;
import com.company.accessauditor.audit.engine.EmployeeSnapshot;
import com.company.accessauditor.common.domain.Severity;
import com.company.accessauditor.config.AuditProperties;
import com.company.accessauditor.violation.entity.ViolationType;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Flags ACTIVE employees without a corporate login for longer than the configured period. An
 * employee who never logged in is checked against the hire date and reported under its own rule
 * id. Deactivated employees are not checked: their access is handled by deactivation.
 */
@Component
public class InactiveAccountRule implements AuditRule {

    public static final String RULE_ID = "INACTIVE_ACCOUNT";
    public static final String NEVER_LOGGED_IN_RULE_ID = "INACTIVE_ACCOUNT_NEVER_LOGGED_IN";
    private static final Severity SEVERITY = Severity.MEDIUM;
    private static final String SINGLE_FINDING_SUBJECT = "";

    private final AuditProperties.InactiveAccount settings;

    public InactiveAccountRule(AuditProperties auditProperties) {
        this.settings = auditProperties.inactiveAccount();
    }

    @Override
    public ViolationType getViolationType() {
        return ViolationType.INACTIVE_ACCOUNT;
    }

    @Override
    public List<ViolationResult> evaluate(AuditContext context) {
        EmployeeSnapshot employee = context.employee();
        if (!settings.enabled() || !employee.isActive()) {
            return List.of();
        }
        Instant threshold = context.auditTime().minus(settings.inactiveDays());
        if (employee.lastLoginAt() != null) {
            return employee.lastLoginAt().isBefore(threshold)
                    ? List.of(new ViolationResult(RULE_ID, SEVERITY,
                            "No corporate login for more than %d days; last login at %s"
                                    .formatted(settings.inactiveDays().toDays(), employee.lastLoginAt()),
                            SINGLE_FINDING_SUBJECT))
                    : List.of();
        }
        Instant hiredAt = employee.hiredAt().atStartOfDay(ZoneOffset.UTC).toInstant();
        return hiredAt.isBefore(threshold)
                ? List.of(new ViolationResult(NEVER_LOGGED_IN_RULE_ID, SEVERITY,
                        "Never logged in to corporate systems since the hire date %s, more than %d days ago"
                                .formatted(employee.hiredAt(), settings.inactiveDays().toDays()),
                        SINGLE_FINDING_SUBJECT))
                : List.of();
    }
}
