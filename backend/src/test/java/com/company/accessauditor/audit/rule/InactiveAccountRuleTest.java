package com.company.accessauditor.audit.rule;

import static com.company.accessauditor.audit.rule.AuditContexts.AUDIT_TIME;
import static com.company.accessauditor.audit.rule.AuditContexts.employee;
import static org.assertj.core.api.Assertions.assertThat;

import com.company.accessauditor.common.domain.EntityStatus;
import com.company.accessauditor.config.AuditProperties;
import java.time.Duration;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.junit.jupiter.api.Test;

class InactiveAccountRuleTest {

    private static final Duration INACTIVE_DAYS = Duration.ofDays(90);
    private static final int BATCH_SIZE = 100;

    private final InactiveAccountRule rule = ruleWith(true);

    @Test
    void should_ReportInactiveAccount_When_LastLoginIsOlderThanThreshold() {
        List<ViolationResult> results = rule.evaluate(employee()
                .lastLoginAt(AUDIT_TIME.minus(91, ChronoUnit.DAYS))
                .build());

        assertThat(results).singleElement()
                .satisfies(result -> assertThat(result.ruleId()).isEqualTo(InactiveAccountRule.RULE_ID));
    }

    @Test
    void should_ReportNothing_When_LastLoginIsRecent() {
        List<ViolationResult> results = rule.evaluate(employee()
                .lastLoginAt(AUDIT_TIME.minus(10, ChronoUnit.DAYS))
                .build());

        assertThat(results).isEmpty();
    }

    @Test
    void should_ReportNeverLoggedIn_When_HiredLongAgoWithoutLogin() {
        List<ViolationResult> results = rule.evaluate(employee().hiredAt(LocalDate.of(2025, 1, 1)).build());

        assertThat(results).singleElement()
                .satisfies(result -> assertThat(result.ruleId()).isEqualTo(InactiveAccountRule.NEVER_LOGGED_IN_RULE_ID));
    }

    @Test
    void should_ReportNothing_When_RecentlyHiredEmployeeHasNotLoggedInYet() {
        List<ViolationResult> results = rule.evaluate(employee().hiredAt(LocalDate.of(2026, 5, 20)).build());

        assertThat(results).isEmpty();
    }

    @Test
    void should_SkipEmployee_When_EmployeeIsDeactivated() {
        List<ViolationResult> results = rule.evaluate(employee()
                .status(EntityStatus.INACTIVE)
                .lastLoginAt(AUDIT_TIME.minus(365, ChronoUnit.DAYS))
                .build());

        assertThat(results).isEmpty();
    }

    @Test
    void should_ReportNothing_When_RuleIsDisabled() {
        List<ViolationResult> results = ruleWith(false).evaluate(employee()
                .lastLoginAt(AUDIT_TIME.minus(365, ChronoUnit.DAYS))
                .build());

        assertThat(results).isEmpty();
    }

    private static InactiveAccountRule ruleWith(boolean enabled) {
        return new InactiveAccountRule(new AuditProperties(BATCH_SIZE,
                new AuditProperties.InactiveAccount(enabled, INACTIVE_DAYS)));
    }
}
