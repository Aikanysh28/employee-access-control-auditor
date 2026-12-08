package com.company.accessauditor.permission.repository;

import com.company.accessauditor.common.domain.EntityStatus;
import com.company.accessauditor.common.util.LikePatterns;
import com.company.accessauditor.permission.entity.Permission;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.jpa.domain.Specification;

public final class PermissionSpecifications {

    private PermissionSpecifications() {
    }

    public static Specification<Permission> matching(String search, String resource, EntityStatus status) {
        return (root, query, builder) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (search != null && !search.isBlank()) {
                String pattern = LikePatterns.containsIgnoreCase(search);
                char escape = LikePatterns.ESCAPE_CHARACTER;
                predicates.add(builder.or(
                        builder.like(builder.lower(root.get("name")), pattern, escape),
                        builder.like(builder.lower(root.get("description")), pattern, escape)));
            }
            if (resource != null && !resource.isBlank()) {
                predicates.add(builder.equal(root.get("resource"), resource.trim()));
            }
            if (status != null) {
                predicates.add(builder.equal(root.get("status"), status));
            }
            return builder.and(predicates.toArray(Predicate[]::new));
        };
    }
}
