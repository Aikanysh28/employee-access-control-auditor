package com.company.accessauditor.department.controller;

import com.company.accessauditor.common.domain.EntityStatus;
import com.company.accessauditor.common.domain.StatusChangeRequest;
import com.company.accessauditor.common.response.PageResponse;
import com.company.accessauditor.common.security.Authorities;
import com.company.accessauditor.department.dto.DepartmentRequest;
import com.company.accessauditor.department.dto.DepartmentResponse;
import com.company.accessauditor.department.service.DepartmentService;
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
@RequestMapping("/api/v1/departments")
public class DepartmentController {

    private final DepartmentService departmentService;

    public DepartmentController(DepartmentService departmentService) {
        this.departmentService = departmentService;
    }

    @GetMapping
    @PreAuthorize(Authorities.ADMIN_OR_AUDITOR)
    public PageResponse<DepartmentResponse> list(
            @RequestParam(required = false) EntityStatus status,
            @PageableDefault(sort = "name") Pageable pageable) {
        return PageResponse.from(departmentService.list(status, pageable));
    }

    @GetMapping("/{id}")
    @PreAuthorize(Authorities.ADMIN_OR_AUDITOR)
    public DepartmentResponse get(@PathVariable UUID id) {
        return departmentService.get(id);
    }

    @PostMapping
    @PreAuthorize(Authorities.ADMIN)
    public ResponseEntity<DepartmentResponse> create(@Valid @RequestBody DepartmentRequest request) {
        DepartmentResponse created = departmentService.create(request);
        return ResponseEntity.created(URI.create("/api/v1/departments/" + created.id())).body(created);
    }

    @PutMapping("/{id}")
    @PreAuthorize(Authorities.ADMIN)
    public DepartmentResponse update(@PathVariable UUID id, @Valid @RequestBody DepartmentRequest request) {
        return departmentService.update(id, request);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize(Authorities.ADMIN)
    public DepartmentResponse changeStatus(@PathVariable UUID id, @Valid @RequestBody StatusChangeRequest request) {
        return departmentService.changeStatus(id, request.status());
    }
}
