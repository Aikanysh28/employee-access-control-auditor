package com.company.accessauditor.permission.mapper;

import com.company.accessauditor.permission.dto.PermissionResponse;
import com.company.accessauditor.permission.entity.Permission;
import java.util.Collection;
import java.util.List;
import org.mapstruct.Mapper;

@Mapper
public interface PermissionMapper {

    PermissionResponse toResponse(Permission permission);

    List<PermissionResponse> toResponses(Collection<Permission> permissions);
}
