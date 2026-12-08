package com.company.accessauditor.policy.repository;

import com.company.accessauditor.common.domain.EntityStatus;
import com.company.accessauditor.policy.entity.AccessPolicy;
import com.company.accessauditor.policy.entity.PolicyType;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface AccessPolicyRepository extends JpaRepository<AccessPolicy, UUID> {

    boolean existsByName(String name);

    boolean existsByNameAndIdNot(String name, UUID id);

    @EntityGraph(attributePaths = {"allowedPermissions", "department"})
    Optional<AccessPolicy> findWithDetailsById(UUID id);

    @Query("""
            select count(p) > 0 from AccessPolicy p
            where p.policyType = com.company.accessauditor.policy.entity.PolicyType.JOB_TITLE
              and p.status = com.company.accessauditor.common.domain.EntityStatus.ACTIVE
              and lower(p.jobTitle) = lower(:jobTitle)
              and p.id <> :excludedId
            """)
    boolean existsOtherActiveForJobTitle(String jobTitle, UUID excludedId);

    @Query("""
            select count(p) > 0 from AccessPolicy p
            where p.policyType = com.company.accessauditor.policy.entity.PolicyType.DEPARTMENT
              and p.status = com.company.accessauditor.common.domain.EntityStatus.ACTIVE
              and p.department.id = :departmentId
              and p.id <> :excludedId
            """)
    boolean existsOtherActiveForDepartment(UUID departmentId, UUID excludedId);

    @EntityGraph(attributePaths = "department")
    Page<AccessPolicy> findByPolicyType(PolicyType policyType, Pageable pageable);

    @Override
    @EntityGraph(attributePaths = "department")
    Page<AccessPolicy> findAll(Pageable pageable);

    /**
     * All active policies with their permissions, for one audit run.
     */
    @EntityGraph(attributePaths = {"allowedPermissions", "department"})
    List<AccessPolicy> findByStatus(EntityStatus status);
}
