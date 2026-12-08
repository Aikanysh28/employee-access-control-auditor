package com.company.accessauditor.department.repository;

import com.company.accessauditor.common.domain.EntityStatus;
import com.company.accessauditor.department.entity.Department;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface DepartmentRepository extends JpaRepository<Department, UUID> {

    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, UUID id);

    Page<Department> findByStatus(EntityStatus status, Pageable pageable);

    /**
     * Checked before deactivation. Written in JPQL so the department module does not depend on
     * the employee module at compile time (the employee module depends on departments).
     */
    @Query("""
            select count(e) > 0 from Employee e
            where e.department.id = :departmentId
              and e.status = com.company.accessauditor.common.domain.EntityStatus.ACTIVE
            """)
    boolean hasActiveEmployees(UUID departmentId);
}
