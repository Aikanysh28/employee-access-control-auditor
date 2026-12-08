package com.company.accessauditor.access.entity;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class AccessAssignmentTest {

    private static final Instant NOW = Instant.parse("2026-12-08T10:00:00Z");

    @Test
    void should_BeEffective_When_ActiveWithoutExpiry() {
        assertThat(assignment(null).isEffectiveAt(NOW)).isTrue();
    }

    @Test
    void should_NotBeEffective_When_ExpiryEqualsNow() {
        PermissionAssignment assignment = assignment(NOW);

        assertThat(assignment.isEffectiveAt(NOW)).isFalse();
        assertThat(assignment.isExpiredButMarkedActive(NOW)).isTrue();
    }

    @Test
    void should_BeEffective_When_ExpiryIsInFuture() {
        assertThat(assignment(NOW.plus(1, ChronoUnit.SECONDS)).isEffectiveAt(NOW)).isTrue();
    }

    @Test
    void should_NotBeEffective_When_Revoked() {
        PermissionAssignment assignment = assignment(null);
        UUID revokedBy = UUID.randomUUID();

        assignment.revoke(revokedBy, NOW);

        assertThat(assignment.isEffectiveAt(NOW)).isFalse();
        assertThat(assignment.getStatus()).isEqualTo(AssignmentStatus.REVOKED);
        assertThat(assignment.getRevokedBy()).isEqualTo(revokedBy);
        assertThat(assignment.getRevokedAt()).isEqualTo(NOW);
    }

    @Test
    void should_NotBeExpiredButActive_When_MarkedExpired() {
        PermissionAssignment assignment = assignment(NOW.minus(1, ChronoUnit.DAYS));

        assignment.markExpired();

        assertThat(assignment.isExpiredButMarkedActive(NOW)).isFalse();
        assertThat(assignment.getStatus()).isEqualTo(AssignmentStatus.EXPIRED);
    }

    private static PermissionAssignment assignment(Instant expiresAt) {
        return new PermissionAssignment(null, null, NOW.minus(30, ChronoUnit.DAYS), expiresAt, null, null);
    }
}
