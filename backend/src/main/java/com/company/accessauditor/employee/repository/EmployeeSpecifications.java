package com.company.accessauditor.employee.repository;

import com.company.accessauditor.common.util.LikePatterns;
import com.company.accessauditor.employee.dto.EmployeeFilter;
import com.company.accessauditor.employee.entity.Employee;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.springframework.data.jpa.domain.Specification;

public final class EmployeeSpecifications {

    private EmployeeSpecifications() {
    }

    public static Specification<Employee> matching(EmployeeFilter filter) {
        return (root, query, builder) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (filter.search() != null && !filter.search().isBlank()) {
                String pattern = LikePatterns.containsIgnoreCase(filter.search());
                char escape = LikePatterns.ESCAPE_CHARACTER;
                predicates.add(builder.or(
                        builder.like(builder.lower(root.get("firstName")), pattern, escape),
                        builder.like(builder.lower(root.get("lastName")), pattern, escape),
                        builder.like(builder.lower(root.get("email")), pattern, escape),
                        builder.like(builder.lower(root.get("employeeNumber")), pattern, escape)));
            }
            if (filter.departmentId() != null) {
                predicates.add(builder.equal(root.get("department").get("id"), filter.departmentId()));
            }
            if (filter.status() != null) {
                predicates.add(builder.equal(root.get("status"), filter.status()));
            }
            if (filter.jobTitle() != null && !filter.jobTitle().isBlank()) {
                predicates.add(builder.equal(builder.lower(builder.trim(root.get("jobTitle"))),
                        filter.jobTitle().trim().toLowerCase(Locale.ROOT)));
            }
            return builder.and(predicates.toArray(Predicate[]::new));
        };
    }
}
