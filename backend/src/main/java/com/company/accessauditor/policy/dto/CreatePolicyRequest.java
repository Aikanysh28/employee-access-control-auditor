package com.company.accessauditor.policy.dto;

import com.company.accessauditor.policy.entity.PolicyType;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.Set;
import java.util.UUID;

/**
 * A JOB_TITLE policy needs {@code jobTitle} and no {@code departmentId}; a DEPARTMENT policy needs
 * {@code departmentId} and no {@code jobTitle}. An empty permission set means nothing is approved.
 */
public record CreatePolicyRequest(
        @NotBlank @Size(max = 100) String name,
        @NotNull PolicyType policyType,
        @Size(max = 100) String jobTitle,
        UUID departmentId,
        @NotNull Set<@NotNull UUID> allowedPermissionIds) {

    @AssertTrue(message = "JOB_TITLE policies require jobTitle only; DEPARTMENT policies require departmentId only")
    public boolean isTargetConsistent() {
        if (policyType == null) {
            return true;
        }
        boolean hasJobTitle = jobTitle != null && !jobTitle.isBlank();
        boolean hasDepartment = departmentId != null;
        return switch (policyType) {
            case JOB_TITLE -> hasJobTitle && !hasDepartment;
            case DEPARTMENT -> hasDepartment && !hasJobTitle;
        };
    }
}
