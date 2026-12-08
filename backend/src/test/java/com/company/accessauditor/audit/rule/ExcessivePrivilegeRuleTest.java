package com.company.accessauditor.audit.rule;

import static com.company.accessauditor.audit.rule.AuditContexts.employee;
import static com.company.accessauditor.audit.rule.AuditContexts.permission;
import static org.assertj.core.api.Assertions.assertThat;

import com.company.accessauditor.audit.engine.AuditReferenceData;
import com.company.accessauditor.audit.engine.PolicySnapshot;
import com.company.accessauditor.common.domain.Severity;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ExcessivePrivilegeRuleTest {

    private final ExcessivePrivilegeRule rule = new ExcessivePrivilegeRule();
    private final UUID allowed = UUID.randomUUID();
    private final UUID extra = UUID.randomUUID();

    @Test
    void should_ReportEachNotAllowedPermission_When_JobTitlePolicyExists() {
        PolicySnapshot policy = new PolicySnapshot(UUID.randomUUID(), "Accountant policy", Set.of(allowed));

        List<ViolationResult> results = rule.evaluate(employee()
                .holding(permission(allowed, "FINANCE_READ"), permission(extra, "PAYROLL_EDIT"))
                .jobTitlePolicy(policy)
                .build());

        assertThat(results).singleElement().satisfies(result -> {
            assertThat(result.ruleId()).isEqualTo(ExcessivePrivilegeRule.RULE_ID);
            assertThat(result.severity()).isEqualTo(Severity.HIGH);
            assertThat(result.description()).contains("PAYROLL_EDIT", "granted directly", "Accountant policy");
            assertThat(result.subject()).contains(policy.id().toString(), extra.toString());
        });
    }

    @Test
    void should_ReportNothing_When_NoJobTitlePolicyIsConfigured() {
        List<ViolationResult> results = rule.evaluate(employee()
                .holding(permission(extra, "PAYROLL_EDIT"))
                .build());

        assertThat(results).isEmpty();
    }

    @Test
    void should_MatchPolicy_When_JobTitleDiffersInCaseAndWhitespace() {
        assertThat(AuditReferenceData.normalizeJobTitle("  ACCOUNTANT "))
                .isEqualTo(AuditReferenceData.normalizeJobTitle("accountant"));
    }
}
