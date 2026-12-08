package com.company.accessauditor.audit.rule;

import com.company.accessauditor.access.dto.EffectivePermission;
import com.company.accessauditor.audit.engine.AuditContext;
import com.company.accessauditor.audit.engine.SodRuleSnapshot;
import com.company.accessauditor.violation.entity.ViolationType;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/**
 * Flags employees holding every permission of an active SoD rule. The severity comes from the rule.
 */
@Component
public class SeparationOfDutiesRule implements AuditRule {

    public static final String RULE_ID_PREFIX = "SOD:";

    @Override
    public ViolationType getViolationType() {
        return ViolationType.SOD_CONFLICT;
    }

    @Override
    public List<ViolationResult> evaluate(AuditContext context) {
        Set<UUID> held = context.permissionIds();
        return context.referenceData().sodRules().stream()
                .filter(rule -> held.containsAll(rule.conflictingPermissionIds()))
                .map(rule -> toResult(rule, context))
                .toList();
    }

    private static ViolationResult toResult(SodRuleSnapshot rule, AuditContext context) {
        String permissionNames = context.permissions().stream()
                .filter(permission -> rule.conflictingPermissionIds().contains(permission.permissionId()))
                .map(EffectivePermission::name)
                .sorted()
                .collect(Collectors.joining(", "));
        String subject = rule.conflictingPermissionIds().stream()
                .map(UUID::toString)
                .sorted()
                .collect(Collectors.joining(","));
        return new ViolationResult(
                RULE_ID_PREFIX + rule.id(),
                rule.severity(),
                "Holds conflicting permissions %s (SoD rule '%s')".formatted(permissionNames, rule.name()),
                subject);
    }
}
