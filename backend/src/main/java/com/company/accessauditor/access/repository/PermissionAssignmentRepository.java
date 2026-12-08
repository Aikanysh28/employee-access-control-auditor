package com.company.accessauditor.access.repository;

import com.company.accessauditor.access.entity.AssignmentStatus;
import com.company.accessauditor.access.entity.PermissionAssignment;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PermissionAssignmentRepository extends JpaRepository<PermissionAssignment, UUID> {

    @EntityGraph(attributePaths = "permission")
    Optional<PermissionAssignment> findByEmployeeIdAndPermissionIdAndStatus(
            UUID employeeId, UUID permissionId, AssignmentStatus status);

    @EntityGraph(attributePaths = "permission")
    List<PermissionAssignment> findByEmployeeIdOrderByAssignedAtDesc(UUID employeeId);
}
