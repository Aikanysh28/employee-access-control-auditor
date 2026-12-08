package com.company.accessauditor.employee.controller;

import com.company.accessauditor.auditlog.dto.AuditLogFilter;
import com.company.accessauditor.auditlog.dto.AuditLogResponse;
import com.company.accessauditor.auditlog.entity.AuditTargetType;
import com.company.accessauditor.auditlog.service.AuditLogService;
import com.company.accessauditor.common.domain.EntityStatus;
import com.company.accessauditor.common.domain.StatusChangeRequest;
import com.company.accessauditor.common.response.PageResponse;
import com.company.accessauditor.common.security.Authorities;
import com.company.accessauditor.employee.dto.EmployeeFilter;
import com.company.accessauditor.employee.dto.EmployeeRequest;
import com.company.accessauditor.employee.dto.EmployeeResponse;
import com.company.accessauditor.employee.dto.LastLoginRequest;
import com.company.accessauditor.employee.dto.LinkUserRequest;
import com.company.accessauditor.employee.service.EmployeeService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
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
@RequestMapping("/api/v1")
public class EmployeeController {

    private final EmployeeService employeeService;
    private final AuditLogService auditLogService;

    public EmployeeController(EmployeeService employeeService, AuditLogService auditLogService) {
        this.employeeService = employeeService;
        this.auditLogService = auditLogService;
    }

    @GetMapping("/employees")
    @PreAuthorize(Authorities.ANY_SYSTEM_ROLE)
    public PageResponse<EmployeeResponse> search(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) UUID departmentId,
            @RequestParam(required = false) EntityStatus status,
            @RequestParam(required = false) String jobTitle,
            @PageableDefault(sort = "lastName") Pageable pageable) {
        EmployeeFilter filter = new EmployeeFilter(search, departmentId, status, jobTitle);
        return PageResponse.from(employeeService.search(filter, pageable));
    }

    @GetMapping("/departments/{departmentId}/employees")
    @PreAuthorize(Authorities.ADMIN_OR_AUDITOR)
    public PageResponse<EmployeeResponse> listByDepartment(
            @PathVariable UUID departmentId,
            @RequestParam(required = false) EntityStatus status,
            @PageableDefault(sort = "lastName") Pageable pageable) {
        EmployeeFilter filter = new EmployeeFilter(null, departmentId, status, null);
        return PageResponse.from(employeeService.search(filter, pageable));
    }

    @PostMapping("/employees")
    @PreAuthorize(Authorities.ADMIN)
    public ResponseEntity<EmployeeResponse> create(@Valid @RequestBody EmployeeRequest request) {
        EmployeeResponse created = employeeService.create(request);
        return ResponseEntity.created(URI.create("/api/v1/employees/" + created.id())).body(created);
    }

    @GetMapping("/employees/{id}")
    @PreAuthorize(Authorities.ANY_SYSTEM_ROLE)
    public EmployeeResponse get(@PathVariable UUID id) {
        return employeeService.get(id);
    }

    @PutMapping("/employees/{id}")
    @PreAuthorize(Authorities.ADMIN)
    public EmployeeResponse update(@PathVariable UUID id, @Valid @RequestBody EmployeeRequest request) {
        return employeeService.update(id, request);
    }

    @PatchMapping("/employees/{id}/status")
    @PreAuthorize(Authorities.ADMIN)
    public EmployeeResponse changeStatus(@PathVariable UUID id, @Valid @RequestBody StatusChangeRequest request) {
        return employeeService.changeStatus(id, request.status());
    }

    @PatchMapping("/employees/{id}/last-login")
    @PreAuthorize(Authorities.ADMIN)
    public EmployeeResponse updateLastLogin(@PathVariable UUID id, @Valid @RequestBody LastLoginRequest request) {
        return employeeService.updateLastLogin(id, request.lastLoginAt());
    }

    @PostMapping("/employees/{id}/user")
    @PreAuthorize(Authorities.ADMIN)
    public EmployeeResponse linkUser(@PathVariable UUID id, @Valid @RequestBody LinkUserRequest request) {
        return employeeService.linkUser(id, request.userId());
    }

    @GetMapping("/employees/{id}/audit-logs")
    @PreAuthorize(Authorities.ADMIN_OR_AUDITOR)
    public PageResponse<AuditLogResponse> auditHistory(
            @PathVariable UUID id,
            @PageableDefault(sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        employeeService.requireExists(id);
        AuditLogFilter filter = new AuditLogFilter(null, null, AuditTargetType.EMPLOYEE, id, null, null);
        return PageResponse.from(auditLogService.search(filter, pageable));
    }
}
