package com.company.accessauditor.access.repository;

import com.company.accessauditor.access.entity.AssignmentStatus;
import com.company.accessauditor.access.entity.RoleAssignment;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RoleAssignmentRepository extends JpaRepository<RoleAssignment, UUID> {

    @EntityGraph(attributePaths = "role")
    Optional<RoleAssignment> findByEmployeeIdAndRoleIdAndStatus(UUID employeeId, UUID roleId, AssignmentStatus status);

    @EntityGraph(attributePaths = "role")
    List<RoleAssignment> findByEmployeeIdOrderByAssignedAtDesc(UUID employeeId);

    @EntityGraph(attributePaths = {"employee", "employee.department"})
    Page<RoleAssignment> findByRoleIdAndStatus(UUID roleId, AssignmentStatus status, Pageable pageable);
}
