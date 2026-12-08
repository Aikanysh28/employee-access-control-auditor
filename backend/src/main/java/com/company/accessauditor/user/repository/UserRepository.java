package com.company.accessauditor.user.repository;

import com.company.accessauditor.user.entity.SystemRoleName;
import com.company.accessauditor.user.entity.User;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

public interface UserRepository extends JpaRepository<User, UUID>, JpaSpecificationExecutor<User> {

    @EntityGraph(attributePaths = "systemRoles")
    Optional<User> findByEmailIgnoreCase(String email);

    @EntityGraph(attributePaths = "systemRoles")
    Optional<User> findWithSystemRolesById(UUID id);

    boolean existsByEmailIgnoreCase(String email);

    @Query("select count(u) > 0 from User u join u.systemRoles r where r.name = :roleName")
    boolean existsBySystemRole(SystemRoleName roleName);
}
