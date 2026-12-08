package com.company.accessauditor.employee.repository;

import com.company.accessauditor.common.domain.EntityStatus;
import com.company.accessauditor.employee.entity.Employee;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Limit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

public interface EmployeeRepository extends JpaRepository<Employee, UUID>, JpaSpecificationExecutor<Employee> {

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, UUID id);

    boolean existsByEmployeeNumber(String employeeNumber);

    boolean existsByEmployeeNumberAndIdNot(String employeeNumber, UUID id);

    boolean existsByUserId(UUID userId);

    @Query("select e.status from Employee e where e.userId = :userId")
    Optional<EntityStatus> findStatusByUserId(UUID userId);

    @EntityGraph(attributePaths = "department")
    Optional<Employee> findWithDepartmentById(UUID id);

    /**
     * Loads the department together with each employee to avoid one query per row.
     */
    @Override
    @EntityGraph(attributePaths = "department")
    Page<Employee> findAll(Specification<Employee> specification, Pageable pageable);

    /**
     * Keyset pagination in id order: stable while rows are added during a long-running read.
     */
    @EntityGraph(attributePaths = "department")
    List<Employee> findByIdGreaterThanOrderByIdAsc(UUID id, Limit limit);
}
