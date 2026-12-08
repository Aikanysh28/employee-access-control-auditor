package com.company.accessauditor.violation.repository;

import com.company.accessauditor.violation.entity.Violation;
import com.company.accessauditor.violation.entity.ViolationStatus;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface ViolationRepository extends JpaRepository<Violation, UUID>, JpaSpecificationExecutor<Violation> {

    List<ViolationStatus> ACTIVE_STATUSES = List.of(ViolationStatus.OPEN, ViolationStatus.IN_PROGRESS);

    @EntityGraph(attributePaths = "employee")
    Optional<Violation> findWithEmployeeById(UUID id);

    @Override
    @EntityGraph(attributePaths = "employee")
    Page<Violation> findAll(Specification<Violation> specification, Pageable pageable);

    /**
     * The "live" violations of the employees: active ones and false positives whose condition has
     * not cleared. There is at most one live violation per fingerprint.
     */
    @Query("""
            select new com.company.accessauditor.violation.repository.LiveViolation(v.id, v.fingerprint, v.status)
            from Violation v
            where v.employee.id in :employeeIds
              and (v.status in :activeStatuses
                   or (v.status = :falsePositive and v.conditionClearedAt is null))
            """)
    List<LiveViolation> findLive(Collection<UUID> employeeIds, Collection<ViolationStatus> activeStatuses,
                                 ViolationStatus falsePositive);

    default List<LiveViolation> findLiveByEmployeeIds(Collection<UUID> employeeIds) {
        return findLive(employeeIds, ACTIVE_STATUSES, ViolationStatus.FALSE_POSITIVE);
    }

    /**
     * Records a repeated detection. A bulk update does not touch the version, so it never conflicts
     * with a user changing the status of the same violation at the same time.
     */
    @Modifying(flushAutomatically = true)
    @Query("""
            update Violation v
            set v.lastAuditRunId = :runId, v.lastDetectedAt = :detectedAt, v.conditionClearedAt = null
            where v.id in :ids
            """)
    int markRedetected(Collection<UUID> ids, UUID runId, Instant detectedAt);

    /**
     * Marks live violations that the given run no longer detected. A false positive that a user
     * marked after the run started is left alone: the run may have checked its employee earlier.
     */
    @Modifying(flushAutomatically = true)
    @Query("""
            update Violation v
            set v.conditionClearedAt = :clearedAt
            where v.conditionClearedAt is null
              and v.lastAuditRunId <> :runId
              and (v.status in :activeStatuses
                   or (v.status = :falsePositive and v.resolvedAt < :runStartedAt))
            """)
    int markCleared(UUID runId, Instant runStartedAt, Instant clearedAt,
                    Collection<ViolationStatus> activeStatuses, ViolationStatus falsePositive);

    default int markConditionsCleared(UUID runId, Instant runStartedAt, Instant clearedAt) {
        return markCleared(runId, runStartedAt, clearedAt, ACTIVE_STATUSES, ViolationStatus.FALSE_POSITIVE);
    }
}
