package com.company.accessauditor.violation.dto;

import com.company.accessauditor.common.domain.Severity;
import com.company.accessauditor.violation.entity.ViolationType;
import java.util.UUID;

/**
 * A finding of one audit rule for one employee, ready to be recorded.
 *
 * @param fingerprint identifies the underlying issue across audit runs, see {@code ViolationFingerprint}
 */
public record DetectedViolation(
        UUID employeeId,
        String ruleId,
        ViolationType violationType,
        Severity severity,
        String description,
        String fingerprint) {
}
