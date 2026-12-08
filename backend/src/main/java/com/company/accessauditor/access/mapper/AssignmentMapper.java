package com.company.accessauditor.access.mapper;

import com.company.accessauditor.access.dto.AssignmentResponse;
import com.company.accessauditor.access.dto.RoleMemberResponse;
import com.company.accessauditor.access.entity.PermissionAssignment;
import com.company.accessauditor.access.entity.RoleAssignment;
import java.time.Instant;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
public interface AssignmentMapper {

    @Mapping(target = "employeeId", source = "assignment.employee.id")
    @Mapping(target = "type", constant = "ROLE")
    @Mapping(target = "roleId", source = "assignment.role.id")
    @Mapping(target = "roleName", source = "assignment.role.name")
    @Mapping(target = "permissionId", ignore = true)
    @Mapping(target = "permissionName", ignore = true)
    @Mapping(target = "effective", expression = "java(assignment.isEffectiveAt(now) && assignment.getRole().isActive())")
    AssignmentResponse toResponse(RoleAssignment assignment, Instant now);

    @Mapping(target = "employeeId", source = "assignment.employee.id")
    @Mapping(target = "type", constant = "DIRECT")
    @Mapping(target = "roleId", ignore = true)
    @Mapping(target = "roleName", ignore = true)
    @Mapping(target = "permissionId", source = "assignment.permission.id")
    @Mapping(target = "permissionName", source = "assignment.permission.name")
    @Mapping(target = "effective",
            expression = "java(assignment.isEffectiveAt(now) && assignment.getPermission().isActive())")
    AssignmentResponse toResponse(PermissionAssignment assignment, Instant now);

    @Mapping(target = "assignmentId", source = "id")
    @Mapping(target = "employeeId", source = "employee.id")
    @Mapping(target = "employeeNumber", source = "employee.employeeNumber")
    @Mapping(target = "firstName", source = "employee.firstName")
    @Mapping(target = "lastName", source = "employee.lastName")
    @Mapping(target = "departmentName", source = "employee.department.name")
    RoleMemberResponse toRoleMember(RoleAssignment assignment);
}
