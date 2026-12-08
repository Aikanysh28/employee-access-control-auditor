package com.company.accessauditor.common.domain;

import jakarta.validation.constraints.NotNull;

/**
 * Request body of the {@code PATCH .../status} endpoints that activate or deactivate a record.
 */
public record StatusChangeRequest(@NotNull EntityStatus status) {
}
