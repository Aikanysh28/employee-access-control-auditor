package com.company.accessauditor.auditlog.entity;

/**
 * Kinds of records an audit log entry can refer to.
 */
public enum AuditTargetType {
    USER,
    DEPARTMENT,
    PERMISSION,
    ROLE,
    EMPLOYEE,
    POLICY,
    SOD_RULE,
    AUDIT_RUN,
    VIOLATION
}
