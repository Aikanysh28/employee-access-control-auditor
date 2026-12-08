package com.company.accessauditor.audit.repository;

import com.company.accessauditor.audit.entity.AuditRun;
import com.company.accessauditor.audit.entity.AuditRunStatus;
import java.time.Instant;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface AuditRunRepository extends JpaRepository<AuditRun, UUID> {

    boolean existsByStatus(AuditRunStatus status);

    @Modifying
    @Query("""
            update AuditRun r
            set r.status = :failed, r.completedAt = :moment, r.errorMessage = :message
            where r.status = :running
            """)
    int failAll(AuditRunStatus running, AuditRunStatus failed, Instant moment, String message);

    default int failRunning(Instant moment, String message) {
        return failAll(AuditRunStatus.RUNNING, AuditRunStatus.FAILED, moment, message);
    }
}
