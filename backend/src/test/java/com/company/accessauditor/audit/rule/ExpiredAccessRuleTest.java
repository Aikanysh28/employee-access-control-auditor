package com.company.accessauditor.audit.rule;

import static com.company.accessauditor.audit.rule.AuditContexts.AUDIT_TIME;
import static com.company.accessauditor.audit.rule.AuditContexts.employee;
import static org.assertj.core.api.Assertions.assertThat;

import com.company.accessauditor.access.dto.AssignmentType;
import com.company.accessauditor.access.dto.ExpiredAssignment;
import com.company.accessauditor.common.domain.Severity;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ExpiredAccessRuleTest {

    private final ExpiredAccessRule rule = new ExpiredAccessRule();

    @Test
    void should_ReportEachExpiredAssignment_When_StillMarkedActive() {
        AuditContexts builder = employee();
        UUID assignmentId = UUID.randomUUID();
        ExpiredAssignment expired = new ExpiredAssignment(builder.employeeId(), AssignmentType.ROLE, assignmentId,
                UUID.randomUUID(), "Payments", AUDIT_TIME.minus(1, ChronoUnit.DAYS));

        List<ViolationResult> results = rule.evaluate(builder.expired(expired).build());

        assertThat(results).singleElement().satisfies(result -> {
            assertThat(result.severity()).isEqualTo(Severity.MEDIUM);
            assertThat(result.description()).contains("Role assignment 'Payments'");
            assertThat(result.subject()).isEqualTo("assignment=" + assignmentId);
        });
    }

    @Test
    void should_ReportNothing_When_NoAssignmentExpired() {
        assertThat(rule.evaluate(employee().build())).isEmpty();
    }
}
