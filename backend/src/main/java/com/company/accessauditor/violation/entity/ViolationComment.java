package com.company.accessauditor.violation.entity;

import com.company.accessauditor.common.domain.AssignedIdEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.Immutable;

@Entity
@Immutable
@Table(name = "violation_comments")
public class ViolationComment extends AssignedIdEntity {

    @Column(name = "violation_id", nullable = false)
    private UUID violationId;

    @Column(name = "author_id", nullable = false)
    private UUID authorId;

    @Column(nullable = false)
    private String text;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected ViolationComment() {
    }

    public ViolationComment(UUID violationId, UUID authorId, String text, Instant createdAt) {
        this.violationId = violationId;
        this.authorId = authorId;
        this.text = text;
        this.createdAt = createdAt;
    }

    public UUID getViolationId() {
        return violationId;
    }

    public UUID getAuthorId() {
        return authorId;
    }

    public String getText() {
        return text;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
