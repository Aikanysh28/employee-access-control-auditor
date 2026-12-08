package com.company.accessauditor.violation.repository;

import com.company.accessauditor.violation.dto.ViolationFilter;
import com.company.accessauditor.violation.entity.Violation;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.jpa.domain.Specification;

public final class ViolationSpecifications {

    private ViolationSpecifications() {
    }

    public static Specification<Violation> matching(ViolationFilter filter) {
        return (root, query, builder) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (filter.severity() != null) {
                predicates.add(builder.equal(root.get("severity"), filter.severity()));
            }
            if (filter.status() != null) {
                predicates.add(builder.equal(root.get("status"), filter.status()));
            }
            if (filter.violationType() != null) {
                predicates.add(builder.equal(root.get("violationType"), filter.violationType()));
            }
            if (filter.employeeId() != null) {
                predicates.add(builder.equal(root.get("employee").get("id"), filter.employeeId()));
            }
            if (filter.auditRunId() != null) {
                predicates.add(builder.equal(root.get("auditRunId"), filter.auditRunId()));
            }
            if (filter.from() != null) {
                predicates.add(builder.greaterThanOrEqualTo(root.get("detectedAt"), filter.from()));
            }
            if (filter.to() != null) {
                predicates.add(builder.lessThan(root.get("detectedAt"), filter.to()));
            }
            return builder.and(predicates.toArray(Predicate[]::new));
        };
    }
}
