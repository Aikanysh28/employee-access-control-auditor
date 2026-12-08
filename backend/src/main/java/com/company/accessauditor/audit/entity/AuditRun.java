package com.company.accessauditor.audit.entity;

import com.company.accessauditor.common.domain.AssignedIdEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/**
 * One execution of the audit engine. The database allows only one RUNNING run at a time.
 */
@Entity
@Table(name = "audit_runs")
public class AuditRun extends AssignedIdEntity {

    public static final int MAX_ERROR_MESSAGE_LENGTH = 1000;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AuditRunStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "trigger_type", nullable = false, updatable = false)
    private AuditTriggerType triggerType;

    @Column(name = "started_by", updatable = false)
    private UUID startedBy;

    @Column(name = "started_at", nullable = false, updatable = false)
    private Instant startedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "total_employees", nullable = false)
    private int totalEmployees;

    @Column(name = "total_violations", nullable = false)
    private int totalViolations;

    @Column(name = "employees_without_job_title_policy", nullable = false)
    private int employeesWithoutJobTitlePolicy;

    @Column(name = "employees_without_department_policy", nullable = false)
    private int employeesWithoutDepartmentPolicy;

    @Column(name = "error_message")
    private String errorMessage;

    protected AuditRun() {
    }

    /**
     * @param startedBy the user who started the run, or {@code null} for a scheduled run
     */
    public AuditRun(AuditTriggerType triggerType, UUID startedBy, Instant startedAt) {
        this.status = AuditRunStatus.RUNNING;
        this.triggerType = triggerType;
        this.startedBy = startedBy;
        this.startedAt = startedAt;
    }

    public void complete(Instant moment, AuditRunTotals totals) {
        requireRunning();
        this.status = AuditRunStatus.COMPLETED;
        this.completedAt = moment;
        this.totalEmployees = totals.employees();
        this.totalViolations = totals.violations();
        this.employeesWithoutJobTitlePolicy = totals.employeesWithoutJobTitlePolicy();
        this.employeesWithoutDepartmentPolicy = totals.employeesWithoutDepartmentPolicy();
    }

    public void fail(Instant moment, String message) {
        requireRunning();
        this.status = AuditRunStatus.FAILED;
        this.completedAt = moment;
        this.errorMessage = message.length() <= MAX_ERROR_MESSAGE_LENGTH
                ? message
                : message.substring(0, MAX_ERROR_MESSAGE_LENGTH);
    }

    private void requireRunning() {
        if (status != AuditRunStatus.RUNNING) {
            throw new IllegalStateException("Audit run " + getId() + " is already " + status);
        }
    }

    public AuditRunStatus getStatus() {
        return status;
    }

    public AuditTriggerType getTriggerType() {
        return triggerType;
    }

    public UUID getStartedBy() {
        return startedBy;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    public int getTotalEmployees() {
        return totalEmployees;
    }

    public int getTotalViolations() {
        return totalViolations;
    }

    public int getEmployeesWithoutJobTitlePolicy() {
        return employeesWithoutJobTitlePolicy;
    }

    public int getEmployeesWithoutDepartmentPolicy() {
        return employeesWithoutDepartmentPolicy;
    }

    public String getErrorMessage() {
        return errorMessage;
    }
}
