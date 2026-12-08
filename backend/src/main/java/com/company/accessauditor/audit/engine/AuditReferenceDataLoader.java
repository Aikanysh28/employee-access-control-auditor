package com.company.accessauditor.audit.engine;

import com.company.accessauditor.permission.entity.Permission;
import com.company.accessauditor.policy.entity.AccessPolicy;
import com.company.accessauditor.policy.entity.PolicyType;
import com.company.accessauditor.policy.service.AccessPolicyService;
import com.company.accessauditor.policy.service.SodRuleService;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class AuditReferenceDataLoader {

    private final AccessPolicyService accessPolicyService;
    private final SodRuleService sodRuleService;

    public AuditReferenceDataLoader(AccessPolicyService accessPolicyService, SodRuleService sodRuleService) {
        this.accessPolicyService = accessPolicyService;
        this.sodRuleService = sodRuleService;
    }

    @Transactional(readOnly = true)
    public AuditReferenceData load() {
        Map<String, PolicySnapshot> jobTitlePolicies = new HashMap<>();
        Map<UUID, PolicySnapshot> departmentPolicies = new HashMap<>();
        for (AccessPolicy policy : accessPolicyService.findActivePolicies()) {
            PolicySnapshot snapshot = new PolicySnapshot(
                    policy.getId(), policy.getName(), idsOf(policy.getAllowedPermissions()));
            if (policy.getPolicyType() == PolicyType.JOB_TITLE) {
                jobTitlePolicies.put(AuditReferenceData.normalizeJobTitle(policy.getJobTitle()), snapshot);
            } else {
                departmentPolicies.put(policy.getDepartment().getId(), snapshot);
            }
        }
        var sodRules = sodRuleService.findActiveRules().stream()
                .map(rule -> new SodRuleSnapshot(
                        rule.getId(), rule.getName(), rule.getSeverity(), idsOf(rule.getConflictingPermissions())))
                .toList();
        return new AuditReferenceData(jobTitlePolicies, departmentPolicies, sodRules);
    }

    private static Set<UUID> idsOf(Set<Permission> permissions) {
        return permissions.stream().map(Permission::getId).collect(Collectors.toSet());
    }
}
