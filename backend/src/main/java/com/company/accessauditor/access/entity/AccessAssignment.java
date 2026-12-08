package com.company.accessauditor.access.entity;

import com.company.accessauditor.employee.entity.Employee;
import jakarta.persistence.Column;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Common lifecycle of role and direct permission assignments. Assignments are never deleted:
 * revocation and expiry are recorded in place so the history is preserved.
 */
@MappedSuperclass
public abstract class AccessAssignment {

    @Id
    private UUID id = UUID.randomUUID();

    @Version
    private Long version;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "employee_id", nullable = false, updatable = false)
    private Employee employee;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AssignmentStatus status;

    @Column(name = "assigned_at", nullable = false, updatable = false)
    private Instant assignedAt;

    @Column(name = "expires_at", updatable = false)
    private Instant expiresAt;

    @Column(name = "revoked_at")
    private Instant revokedAt;

    @Column(name = "assigned_by", updatable = false)
    private UUID assignedBy;

    @Column(name = "revoked_by")
    private UUID revokedBy;

    @Column(updatable = false)
    private String reason;

    protected AccessAssignment() {
    }

    protected AccessAssignment(Employee employee, Instant assignedAt, Instant expiresAt, UUID assignedBy, String reason) {
        this.employee = employee;
        this.status = AssignmentStatus.ACTIVE;
        this.assignedAt = assignedAt;
        this.expiresAt = expiresAt;
        this.assignedBy = assignedBy;
        this.reason = reason;
    }

    /**
     * Whether the assignment grants access at the given moment. Does not check whether the assigned
     * role or permission itself is active.
     */
    public boolean isEffectiveAt(Instant moment) {
        return status == AssignmentStatus.ACTIVE && !hasExpiryPassed(moment);
    }

    /**
     * Still marked active although its expiry date has passed.
     */
    public boolean isExpiredButMarkedActive(Instant moment) {
        return status == AssignmentStatus.ACTIVE && hasExpiryPassed(moment);
    }

    public void revoke(UUID revokingUserId, Instant moment) {
        this.status = AssignmentStatus.REVOKED;
        this.revokedAt = moment;
        this.revokedBy = revokingUserId;
    }

    public void markExpired() {
        this.status = AssignmentStatus.EXPIRED;
    }

    private boolean hasExpiryPassed(Instant moment) {
        return expiresAt != null && !expiresAt.isAfter(moment);
    }

    public UUID getId() {
        return id;
    }

    public Employee getEmployee() {
        return employee;
    }

    public AssignmentStatus getStatus() {
        return status;
    }

    public Instant getAssignedAt() {
        return assignedAt;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public Instant getRevokedAt() {
        return revokedAt;
    }

    public UUID getAssignedBy() {
        return assignedBy;
    }

    public UUID getRevokedBy() {
        return revokedBy;
    }

    public String getReason() {
        return reason;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (other == null || org.hibernate.Hibernate.getClass(this) != org.hibernate.Hibernate.getClass(other)) {
            return false;
        }
        return Objects.equals(id, ((AccessAssignment) other).id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }
}
