package com.company.accessauditor.audit.rule;

import static com.company.accessauditor.audit.rule.AuditContexts.employee;
import static com.company.accessauditor.audit.rule.AuditContexts.permission;
import static org.assertj.core.api.Assertions.assertThat;

import com.company.accessauditor.audit.engine.SodRuleSnapshot;
import com.company.accessauditor.common.domain.Severity;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class SeparationOfDutiesRuleTest {

    private final SeparationOfDutiesRule rule = new SeparationOfDutiesRule();
    private final UUID create = UUID.randomUUID();
    private final UUID approve = UUID.randomUUID();
    private final SodRuleSnapshot sodRule =
            new SodRuleSnapshot(UUID.randomUUID(), "PAYMENT_CONFLICT", Severity.CRITICAL, Set.of(create, approve));

    @Test
    void should_ReportConflictWithRuleSeverity_When_EmployeeHoldsAllConflictingPermissions() {
        List<ViolationResult> results = rule.evaluate(employee()
                .holding(permission(create, "PAYMENT_CREATE"), permission(approve, "PAYMENT_APPROVE"))
                .sodRule(sodRule)
                .build());

        assertThat(results).singleElement().satisfies(result -> {
            assertThat(result.ruleId()).isEqualTo("SOD:" + sodRule.id());
            assertThat(result.severity()).isEqualTo(Severity.CRITICAL);
            assertThat(result.description()).contains("PAYMENT_APPROVE, PAYMENT_CREATE");
        });
    }

    @Test
    void should_ReportNothing_When_EmployeeHoldsOnlyPartOfConflict() {
        List<ViolationResult> results = rule.evaluate(employee()
                .holding(permission(create, "PAYMENT_CREATE"))
                .sodRule(sodRule)
                .build());

        assertThat(results).isEmpty();
    }

    @Test
    void should_BuildSameSubject_When_PermissionsAreHeldInAnotherOrder() {
        ViolationResult first = rule.evaluate(employee()
                .holding(permission(create, "PAYMENT_CREATE"), permission(approve, "PAYMENT_APPROVE"))
                .sodRule(sodRule).build()).getFirst();
        ViolationResult second = rule.evaluate(employee()
                .holding(permission(approve, "PAYMENT_APPROVE"), permission(create, "PAYMENT_CREATE"))
                .sodRule(sodRule).build()).getFirst();

        assertThat(first.subject()).isEqualTo(second.subject());
    }
}
