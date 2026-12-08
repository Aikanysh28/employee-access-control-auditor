package com.company.accessauditor.violation.dto;

import com.company.accessauditor.violation.entity.ViolationStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * @param comment optional explanation, stored as a violation comment
 */
public record ChangeViolationStatusRequest(
        @NotNull ViolationStatus status,
        @Size(max = ViolationCommentRequest.MAX_TEXT_LENGTH) String comment) {
}
