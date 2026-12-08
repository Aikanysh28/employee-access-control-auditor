package com.company.accessauditor.violation.entity;

/**
 * Kinds of security findings, one per audit rule.
 */
public enum ViolationType {
    EXCESSIVE_PRIVILEGES,
    INACTIVE_ACCOUNT,
    EXPIRED_ACCESS,
    SOD_CONFLICT,
    UNAUTHORIZED_DEPARTMENT_ACCESS
}
