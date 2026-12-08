package com.company.accessauditor.audit.engine;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Policies and SoD rules loaded once per audit run and shared by all employees.
 *
 * @param jobTitlePolicies   by normalized job title, see {@link #normalizeJobTitle(String)}
 * @param departmentPolicies by department id
 */
public record AuditReferenceData(
        Map<String, PolicySnapshot> jobTitlePolicies,
        Map<UUID, PolicySnapshot> departmentPolicies,
        List<SodRuleSnapshot> sodRules) {

    public AuditReferenceData {
        jobTitlePolicies = Map.copyOf(jobTitlePolicies);
        departmentPolicies = Map.copyOf(departmentPolicies);
        sodRules = List.copyOf(sodRules);
    }

    /**
     * Job titles match case-insensitively and ignoring surrounding whitespace.
     */
    public static String normalizeJobTitle(String jobTitle) {
        return jobTitle.strip().toLowerCase(Locale.ROOT);
    }

    public Optional<PolicySnapshot> jobTitlePolicyFor(String jobTitle) {
        return Optional.ofNullable(jobTitlePolicies.get(normalizeJobTitle(jobTitle)));
    }

    public Optional<PolicySnapshot> departmentPolicyFor(UUID departmentId) {
        return Optional.ofNullable(departmentPolicies.get(departmentId));
    }
}
