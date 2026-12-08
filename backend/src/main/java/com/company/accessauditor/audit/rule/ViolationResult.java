package com.company.accessauditor.audit.rule;

import com.company.accessauditor.common.domain.Severity;

/**
 * One finding of a rule for the employee of the evaluated context.
 *
 * @param ruleId  stable id of the check, for example {@code SOD:<rule id>}
 * @param subject what exactly was found, built from stable ids (offending permission, policy,
 *                assignment); together with the rule id and employee id it forms the fingerprint
 */
public record ViolationResult(String ruleId, Severity severity, String description, String subject) {
}
