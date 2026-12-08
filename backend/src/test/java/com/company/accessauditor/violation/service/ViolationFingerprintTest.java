package com.company.accessauditor.violation.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class ViolationFingerprintTest {

    private final UUID employeeId = UUID.randomUUID();

    @Test
    void should_ReturnSameFingerprint_When_InputsAreEqual() {
        assertThat(ViolationFingerprint.of("RULE", employeeId, "permission=1"))
                .isEqualTo(ViolationFingerprint.of("RULE", employeeId, "permission=1"))
                .hasSize(64)
                .matches("[0-9a-f]+");
    }

    @Test
    void should_ReturnDifferentFingerprint_When_SubjectDiffers() {
        assertThat(ViolationFingerprint.of("RULE", employeeId, "permission=1"))
                .isNotEqualTo(ViolationFingerprint.of("RULE", employeeId, "permission=2"));
    }

    @Test
    void should_ReturnDifferentFingerprint_When_EmployeeDiffers() {
        assertThat(ViolationFingerprint.of("RULE", employeeId, ""))
                .isNotEqualTo(ViolationFingerprint.of("RULE", UUID.randomUUID(), ""));
    }
}
