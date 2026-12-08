package com.company.accessauditor.user.repository;

import com.company.accessauditor.common.domain.EntityStatus;
import com.company.accessauditor.common.util.LikePatterns;
import com.company.accessauditor.user.entity.SystemRoleName;
import com.company.accessauditor.user.entity.User;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.jpa.domain.Specification;

public final class UserSpecifications {

    private UserSpecifications() {
    }

    public static Specification<User> matching(String emailFragment, EntityStatus status, SystemRoleName role) {
        return (root, query, builder) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (emailFragment != null && !emailFragment.isBlank()) {
                predicates.add(builder.like(builder.lower(root.get("email")),
                        LikePatterns.containsIgnoreCase(emailFragment), LikePatterns.ESCAPE_CHARACTER));
            }
            if (status != null) {
                predicates.add(builder.equal(root.get("status"), status));
            }
            if (role != null) {
                predicates.add(builder.equal(root.join("systemRoles").get("name"), role));
            }
            return builder.and(predicates.toArray(Predicate[]::new));
        };
    }
}
