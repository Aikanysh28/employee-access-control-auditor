package com.company.accessauditor.role.repository;

import com.company.accessauditor.common.domain.EntityStatus;
import com.company.accessauditor.role.entity.BusinessRole;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BusinessRoleRepository extends JpaRepository<BusinessRole, UUID> {

    boolean existsByName(String name);

    boolean existsByNameAndIdNot(String name, UUID id);

    @EntityGraph(attributePaths = "permissions")
    Optional<BusinessRole> findWithPermissionsById(UUID id);

    Page<BusinessRole> findByStatus(EntityStatus status, Pageable pageable);
}
