package com.company.accessauditor.role.controller;

import com.company.accessauditor.common.domain.EntityStatus;
import com.company.accessauditor.common.domain.StatusChangeRequest;
import com.company.accessauditor.common.response.PageResponse;
import com.company.accessauditor.common.security.Authorities;
import com.company.accessauditor.role.dto.RoleRequest;
import com.company.accessauditor.role.dto.RoleResponse;
import com.company.accessauditor.role.service.RoleService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/roles")
public class RoleController {

    private final RoleService roleService;

    public RoleController(RoleService roleService) {
        this.roleService = roleService;
    }

    @GetMapping
    @PreAuthorize(Authorities.ADMIN_OR_AUDITOR)
    public PageResponse<RoleResponse> list(
            @RequestParam(required = false) EntityStatus status,
            @PageableDefault(sort = "name") Pageable pageable) {
        return PageResponse.from(roleService.list(status, pageable));
    }

    @GetMapping("/{id}")
    @PreAuthorize(Authorities.ADMIN_OR_AUDITOR)
    public RoleResponse get(@PathVariable UUID id) {
        return roleService.get(id);
    }

    @PostMapping
    @PreAuthorize(Authorities.ADMIN)
    public ResponseEntity<RoleResponse> create(@Valid @RequestBody RoleRequest request) {
        RoleResponse created = roleService.create(request);
        return ResponseEntity.created(URI.create("/api/v1/roles/" + created.id())).body(created);
    }

    @PutMapping("/{id}")
    @PreAuthorize(Authorities.ADMIN)
    public RoleResponse update(@PathVariable UUID id, @Valid @RequestBody RoleRequest request) {
        return roleService.update(id, request);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize(Authorities.ADMIN)
    public RoleResponse changeStatus(@PathVariable UUID id, @Valid @RequestBody StatusChangeRequest request) {
        return roleService.changeStatus(id, request.status());
    }

    @PostMapping("/{id}/permissions/{permissionId}")
    @PreAuthorize(Authorities.ADMIN)
    public RoleResponse addPermission(@PathVariable UUID id, @PathVariable UUID permissionId) {
        return roleService.addPermission(id, permissionId);
    }

    @DeleteMapping("/{id}/permissions/{permissionId}")
    @PreAuthorize(Authorities.ADMIN)
    public RoleResponse removePermission(@PathVariable UUID id, @PathVariable UUID permissionId) {
        return roleService.removePermission(id, permissionId);
    }
}
