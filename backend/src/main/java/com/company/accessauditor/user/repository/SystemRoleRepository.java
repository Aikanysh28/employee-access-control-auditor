package com.company.accessauditor.user.repository;

import com.company.accessauditor.user.entity.SystemRole;
import com.company.accessauditor.user.entity.SystemRoleName;
import java.util.Collection;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.repository.Repository;

public interface SystemRoleRepository extends Repository<SystemRole, UUID> {

    Set<SystemRole> findByNameIn(Collection<SystemRoleName> names);
}
