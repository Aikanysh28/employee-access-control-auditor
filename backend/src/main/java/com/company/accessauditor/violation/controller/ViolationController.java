package com.company.accessauditor.violation.controller;

import com.company.accessauditor.common.domain.Severity;
import com.company.accessauditor.common.response.PageResponse;
import com.company.accessauditor.common.security.Authorities;
import com.company.accessauditor.violation.dto.ChangeViolationStatusRequest;
import com.company.accessauditor.violation.dto.ViolationCommentRequest;
import com.company.accessauditor.violation.dto.ViolationCommentResponse;
import com.company.accessauditor.violation.dto.ViolationFilter;
import com.company.accessauditor.violation.dto.ViolationResponse;
import com.company.accessauditor.violation.dto.ViolationStatusChangeResponse;
import com.company.accessauditor.violation.entity.ViolationStatus;
import com.company.accessauditor.violation.entity.ViolationType;
import com.company.accessauditor.violation.service.ViolationService;
import jakarta.validation.Valid;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/violations")
public class ViolationController {

    private final ViolationService violationService;

    public ViolationController(ViolationService violationService) {
        this.violationService = violationService;
    }

    @GetMapping
    @PreAuthorize(Authorities.ANY_SYSTEM_ROLE)
    public PageResponse<ViolationResponse> search(
            @RequestParam(required = false) Severity severity,
            @RequestParam(required = false) ViolationStatus status,
            @RequestParam(required = false) ViolationType violationType,
            @RequestParam(required = false) UUID employeeId,
            @RequestParam(required = false) UUID auditRunId,
            @RequestParam(required = false) Instant from,
            @RequestParam(required = false) Instant to,
            @PageableDefault(sort = "detectedAt", direction = Sort.Direction.DESC) Pageable pageable) {
        ViolationFilter filter = new ViolationFilter(severity, status, violationType, employeeId, auditRunId, from, to);
        return PageResponse.from(violationService.search(filter, pageable));
    }

    @GetMapping("/{id}")
    @PreAuthorize(Authorities.ANY_SYSTEM_ROLE)
    public ViolationResponse get(@PathVariable UUID id) {
        return violationService.get(id);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize(Authorities.ADMIN_OR_AUDITOR)
    public ViolationResponse changeStatus(@PathVariable UUID id,
                                          @Valid @RequestBody ChangeViolationStatusRequest request) {
        return violationService.changeStatus(id, request);
    }

    @GetMapping("/{id}/comments")
    @PreAuthorize(Authorities.ANY_SYSTEM_ROLE)
    public List<ViolationCommentResponse> comments(@PathVariable UUID id) {
        return violationService.comments(id);
    }

    @PostMapping("/{id}/comments")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(Authorities.ADMIN_OR_AUDITOR)
    public ViolationCommentResponse addComment(@PathVariable UUID id,
                                               @Valid @RequestBody ViolationCommentRequest request) {
        return violationService.addComment(id, request);
    }

    @GetMapping("/{id}/history")
    @PreAuthorize(Authorities.ANY_SYSTEM_ROLE)
    public List<ViolationStatusChangeResponse> history(@PathVariable UUID id) {
        return violationService.history(id);
    }
}
