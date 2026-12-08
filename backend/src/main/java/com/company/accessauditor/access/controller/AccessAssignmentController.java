package com.company.accessauditor.access.controller;

import com.company.accessauditor.access.dto.AssignPermissionRequest;
import com.company.accessauditor.access.dto.AssignRoleRequest;
import com.company.accessauditor.access.dto.AssignmentResponse;
import com.company.accessauditor.access.dto.EffectivePermissionsResponse;
import com.company.accessauditor.access.dto.RoleMemberResponse;
import com.company.accessauditor.access.service.AccessAssignmentService;
import com.company.accessauditor.access.service.EffectivePermissionsService;
import com.company.accessauditor.common.response.PageResponse;
import com.company.accessauditor.common.security.Authorities;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class AccessAssignmentController {

    private final AccessAssignmentService accessAssignmentService;
    private final EffectivePermissionsService effectivePermissionsService;

    public AccessAssignmentController(AccessAssignmentService accessAssignmentService,
                                      EffectivePermissionsService effectivePermissionsService) {
        this.accessAssignmentService = accessAssignmentService;
        this.effectivePermissionsService = effectivePermissionsService;
    }

    @PostMapping("/employees/{employeeId}/roles")
    @PreAuthorize(Authorities.ADMIN)
    @ResponseStatus(HttpStatus.CREATED)
    public AssignmentResponse assignRole(@PathVariable UUID employeeId, @Valid @RequestBody AssignRoleRequest request) {
        return accessAssignmentService.assignRole(employeeId, request);
    }

    @DeleteMapping("/employees/{employeeId}/roles/{roleId}")
    @PreAuthorize(Authorities.ADMIN)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void revokeRole(@PathVariable UUID employeeId, @PathVariable UUID roleId) {
        accessAssignmentService.revokeRole(employeeId, roleId);
    }

    @PostMapping("/employees/{employeeId}/permissions")
    @PreAuthorize(Authorities.ADMIN)
    @ResponseStatus(HttpStatus.CREATED)
    public AssignmentResponse assignPermission(@PathVariable UUID employeeId,
                                               @Valid @RequestBody AssignPermissionRequest request) {
        return accessAssignmentService.assignPermission(employeeId, request);
    }

    @DeleteMapping("/employees/{employeeId}/permissions/{permissionId}")
    @PreAuthorize(Authorities.ADMIN)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void revokePermission(@PathVariable UUID employeeId, @PathVariable UUID permissionId) {
        accessAssignmentService.revokePermission(employeeId, permissionId);
    }

    @GetMapping("/employees/{employeeId}/assignments")
    @PreAuthorize(Authorities.ANY_SYSTEM_ROLE)
    public List<AssignmentResponse> history(@PathVariable UUID employeeId) {
        return accessAssignmentService.history(employeeId);
    }

    @GetMapping("/employees/{employeeId}/effective-permissions")
    @PreAuthorize(Authorities.ANY_SYSTEM_ROLE)
    public EffectivePermissionsResponse effectivePermissions(@PathVariable UUID employeeId) {
        return effectivePermissionsService.forEmployee(employeeId);
    }

    @GetMapping("/roles/{roleId}/employees")
    @PreAuthorize(Authorities.ADMIN_OR_AUDITOR)
    public PageResponse<RoleMemberResponse> roleMembers(@PathVariable UUID roleId,
                                                        @PageableDefault(sort = "assignedAt") Pageable pageable) {
        return PageResponse.from(accessAssignmentService.roleMembers(roleId, pageable));
    }
}
