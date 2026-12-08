package com.company.accessauditor.policy.dto;

import java.util.UUID;

/**
 * Short reference to a permission inside policy and SoD rule responses.
 */
public record PermissionRef(UUID id, String name) {
}
