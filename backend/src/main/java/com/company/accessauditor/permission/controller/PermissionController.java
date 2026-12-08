package com.company.accessauditor.permission.controller;

import com.company.accessauditor.common.domain.EntityStatus;
import com.company.accessauditor.common.domain.StatusChangeRequest;
import com.company.accessauditor.common.response.PageResponse;
import com.company.accessauditor.common.security.Authorities;
import com.company.accessauditor.permission.dto.CreatePermissionRequest;
import com.company.accessauditor.permission.dto.PermissionResponse;
import com.company.accessauditor.permission.dto.UpdatePermissionRequest;
import com.company.accessauditor.permission.service.PermissionService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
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
@RequestMapping("/api/v1/permissions")
public class PermissionController {

    private final PermissionService permissionService;

    public PermissionController(PermissionService permissionService) {
        this.permissionService = permissionService;
    }

    @GetMapping
    @PreAuthorize(Authorities.ADMIN_OR_AUDITOR)
    public PageResponse<PermissionResponse> search(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String resource,
            @RequestParam(required = false) EntityStatus status,
            @PageableDefault(sort = "name") Pageable pageable) {
        return PageResponse.from(permissionService.search(search, resource, status, pageable));
    }

    @GetMapping("/{id}")
    @PreAuthorize(Authorities.ADMIN_OR_AUDITOR)
    public PermissionResponse get(@PathVariable UUID id) {
        return permissionService.get(id);
    }

    @PostMapping
    @PreAuthorize(Authorities.ADMIN)
    public ResponseEntity<PermissionResponse> create(@Valid @RequestBody CreatePermissionRequest request) {
        PermissionResponse created = permissionService.create(request);
        return ResponseEntity.created(URI.create("/api/v1/permissions/" + created.id())).body(created);
    }

    @PutMapping("/{id}")
    @PreAuthorize(Authorities.ADMIN)
    public PermissionResponse update(@PathVariable UUID id, @Valid @RequestBody UpdatePermissionRequest request) {
        return permissionService.update(id, request);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize(Authorities.ADMIN)
    public PermissionResponse changeStatus(@PathVariable UUID id, @Valid @RequestBody StatusChangeRequest request) {
        return permissionService.changeStatus(id, request.status());
    }
}
