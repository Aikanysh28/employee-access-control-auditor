package com.company.accessauditor.violation.dto;

import java.time.Instant;
import java.util.UUID;

public record ViolationCommentResponse(UUID id, UUID violationId, UUID authorId, String text, Instant createdAt) {
}
