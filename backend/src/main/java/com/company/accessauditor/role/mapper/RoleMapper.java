package com.company.accessauditor.role.mapper;

import com.company.accessauditor.permission.dto.PermissionResponse;
import com.company.accessauditor.permission.entity.Permission;
import com.company.accessauditor.role.dto.RoleResponse;
import com.company.accessauditor.role.entity.BusinessRole;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import org.mapstruct.Mapper;

@Mapper
public interface RoleMapper {

    RoleResponse toResponse(BusinessRole role);

    PermissionResponse toPermissionResponse(Permission permission);

    /**
     * Permissions are returned sorted by name, so responses and audit snapshots are deterministic.
     */
    default List<PermissionResponse> toSortedPermissionResponses(Set<Permission> permissions) {
        return permissions.stream()
                .map(this::toPermissionResponse)
                .sorted(Comparator.comparing(PermissionResponse::name))
                .toList();
    }
}
