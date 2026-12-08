package com.company.accessauditor.violation.entity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.company.accessauditor.common.domain.Severity;
import com.company.accessauditor.common.exception.BusinessRuleException;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ViolationTest {

    private static final Instant NOW = Instant.parse("2026-06-01T10:00:00Z");
    private final UUID userId = UUID.randomUUID();

    @Test
    void should_RecordResolution_When_StatusBecomesResolved() {
        Violation violation = newViolation();

        violation.changeStatus(ViolationStatus.RESOLVED, userId, NOW);

        assertThat(violation.getStatus()).isEqualTo(ViolationStatus.RESOLVED);
        assertThat(violation.getResolvedAt()).isEqualTo(NOW);
        assertThat(violation.getResolvedBy()).isEqualTo(userId);
    }

    @Test
    void should_AllowReturnToOpen_When_ViolationIsInProgress() {
        Violation violation = newViolation();
        violation.changeStatus(ViolationStatus.IN_PROGRESS, userId, NOW);

        violation.changeStatus(ViolationStatus.OPEN, userId, NOW);

        assertThat(violation.getStatus()).isEqualTo(ViolationStatus.OPEN);
        assertThat(violation.getResolvedAt()).isNull();
    }

    @Test
    void should_Reject_When_FinalViolationChangesStatus() {
        Violation violation = newViolation();
        violation.changeStatus(ViolationStatus.FALSE_POSITIVE, userId, NOW);

        assertThatThrownBy(() -> violation.changeStatus(ViolationStatus.OPEN, userId, NOW))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void should_Reject_When_StatusIsUnchanged() {
        Violation violation = newViolation();

        assertThatThrownBy(() -> violation.changeStatus(ViolationStatus.OPEN, userId, NOW))
                .isInstanceOf(BusinessRuleException.class);
    }

    private static Violation newViolation() {
        return new Violation(null, UUID.randomUUID(), "RULE", ViolationType.EXCESSIVE_PRIVILEGES,
                Severity.HIGH, "description", "fingerprint", NOW);
    }
}
