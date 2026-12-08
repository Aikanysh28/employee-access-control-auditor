package com.company.accessauditor.policy.repository;

import com.company.accessauditor.common.domain.EntityStatus;
import com.company.accessauditor.policy.entity.SodRule;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SodRuleRepository extends JpaRepository<SodRule, UUID> {

    boolean existsByName(String name);

    boolean existsByNameAndIdNot(String name, UUID id);

    @EntityGraph(attributePaths = "conflictingPermissions")
    Optional<SodRule> findWithPermissionsById(UUID id);

    @EntityGraph(attributePaths = "conflictingPermissions")
    List<SodRule> findByStatus(EntityStatus status);
}
