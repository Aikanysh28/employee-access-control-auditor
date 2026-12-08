package com.company.accessauditor.audit.entity;

/**
 * Counters of a completed audit run.
 *
 * @param employees                        employees evaluated, of any status
 * @param violations                       detections that are violations of this run: new and
 *                                         repeated ones, without suppressed false positives
 * @param employeesWithoutJobTitlePolicy   ACTIVE employees whose job title has no active policy
 *                                         (NO_POLICY_CONFIGURED, not a violation)
 * @param employeesWithoutDepartmentPolicy ACTIVE employees whose department has no active policy
 *                                         (NO_POLICY_CONFIGURED, not a violation)
 */
public record AuditRunTotals(
        int employees,
        int violations,
        int employeesWithoutJobTitlePolicy,
        int employeesWithoutDepartmentPolicy) {

    public static final AuditRunTotals EMPTY = new AuditRunTotals(0, 0, 0, 0);

    public AuditRunTotals plus(AuditRunTotals other) {
        return new AuditRunTotals(
                employees + other.employees,
                violations + other.violations,
                employeesWithoutJobTitlePolicy + other.employeesWithoutJobTitlePolicy,
                employeesWithoutDepartmentPolicy + other.employeesWithoutDepartmentPolicy);
    }
}
