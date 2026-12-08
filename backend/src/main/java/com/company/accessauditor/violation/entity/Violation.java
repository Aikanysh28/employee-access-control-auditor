package com.company.accessauditor.violation.entity;

import com.company.accessauditor.common.domain.Severity;
import com.company.accessauditor.common.exception.BusinessRuleException;
import com.company.accessauditor.employee.entity.Employee;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * A security finding of an audit rule for one employee. The fingerprint identifies the underlying
 * issue across audit runs; see docs/business-rules.md for the lifecycle on repeated detection.
 */
@Entity
@Table(name = "violations")
public class Violation {

    @Id
    private UUID id = UUID.randomUUID();

    @Version
    private Long version;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "employee_id", nullable = false, updatable = false)
    private Employee employee;

    @Column(name = "audit_run_id", nullable = false, updatable = false)
    private UUID auditRunId;

    @Column(name = "last_audit_run_id", nullable = false)
    private UUID lastAuditRunId;

    @Column(name = "rule_id", nullable = false, updatable = false)
    private String ruleId;

    @Enumerated(EnumType.STRING)
    @Column(name = "violation_type", nullable = false, updatable = false)
    private ViolationType violationType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Severity severity;

    @Column(nullable = false)
    private String description;

    @Column(name = "violation_fingerprint", nullable = false, updatable = false)
    private String fingerprint;

    @Column(name = "detected_at", nullable = false, updatable = false)
    private Instant detectedAt;

    @Column(name = "last_detected_at", nullable = false)
    private Instant lastDetectedAt;

    @Column(name = "condition_cleared_at")
    private Instant conditionClearedAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ViolationStatus status;

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    @Column(name = "resolved_by")
    private UUID resolvedBy;

    protected Violation() {
    }

    public Violation(Employee employee, UUID auditRunId, String ruleId, ViolationType violationType,
                     Severity severity, String description, String fingerprint, Instant detectedAt) {
        this.employee = employee;
        this.auditRunId = auditRunId;
        this.lastAuditRunId = auditRunId;
        this.ruleId = ruleId;
        this.violationType = violationType;
        this.severity = severity;
        this.description = description;
        this.fingerprint = fingerprint;
        this.detectedAt = detectedAt;
        this.lastDetectedAt = detectedAt;
        this.status = ViolationStatus.OPEN;
    }

    /**
     * Changes the status as decided by a user. Final statuses record who decided and when.
     *
     * @throws BusinessRuleException when the violation already has a final status
     */
    public void changeStatus(ViolationStatus newStatus, UUID changedBy, Instant moment) {
        if (status.isFinal()) {
            throw new BusinessRuleException("A %s violation cannot change status".formatted(status));
        }
        if (newStatus == status) {
            throw new BusinessRuleException("The violation already has status " + status);
        }
        this.status = newStatus;
        if (newStatus.isFinal()) {
            this.resolvedAt = moment;
            this.resolvedBy = changedBy;
        }
    }

    public UUID getId() {
        return id;
    }

    public Employee getEmployee() {
        return employee;
    }

    public UUID getAuditRunId() {
        return auditRunId;
    }

    public UUID getLastAuditRunId() {
        return lastAuditRunId;
    }

    public String getRuleId() {
        return ruleId;
    }

    public ViolationType getViolationType() {
        return violationType;
    }

    public Severity getSeverity() {
        return severity;
    }

    public String getDescription() {
        return description;
    }

    public String getFingerprint() {
        return fingerprint;
    }

    public Instant getDetectedAt() {
        return detectedAt;
    }

    public Instant getLastDetectedAt() {
        return lastDetectedAt;
    }

    public Instant getConditionClearedAt() {
        return conditionClearedAt;
    }

    public ViolationStatus getStatus() {
        return status;
    }

    public Instant getResolvedAt() {
        return resolvedAt;
    }

    public UUID getResolvedBy() {
        return resolvedBy;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (other == null || org.hibernate.Hibernate.getClass(this) != org.hibernate.Hibernate.getClass(other)) {
            return false;
        }
        return Objects.equals(id, ((Violation) other).id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }
}
