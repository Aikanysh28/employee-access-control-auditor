package com.company.accessauditor.violation.entity;

import com.company.accessauditor.common.domain.AssignedIdEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.Immutable;

/**
 * One entry of a violation's status history. {@code changedBy} is empty for changes made by the
 * audit engine, such as the creation of the violation.
 */
@Entity
@Immutable
@Table(name = "violation_status_history")
public class ViolationStatusChange extends AssignedIdEntity {

    @Column(name = "violation_id", nullable = false)
    private UUID violationId;

    @Enumerated(EnumType.STRING)
    @Column(name = "old_status")
    private ViolationStatus oldStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "new_status", nullable = false)
    private ViolationStatus newStatus;

    @Column(name = "changed_by")
    private UUID changedBy;

    @Column(name = "changed_at", nullable = false)
    private Instant changedAt;

    protected ViolationStatusChange() {
    }

    public ViolationStatusChange(UUID violationId, ViolationStatus oldStatus, ViolationStatus newStatus,
                                 UUID changedBy, Instant changedAt) {
        this.violationId = violationId;
        this.oldStatus = oldStatus;
        this.newStatus = newStatus;
        this.changedBy = changedBy;
        this.changedAt = changedAt;
    }

    public UUID getViolationId() {
        return violationId;
    }

    public ViolationStatus getOldStatus() {
        return oldStatus;
    }

    public ViolationStatus getNewStatus() {
        return newStatus;
    }

    public UUID getChangedBy() {
        return changedBy;
    }

    public Instant getChangedAt() {
        return changedAt;
    }
}
