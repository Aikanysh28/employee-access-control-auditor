package com.company.accessauditor.audit.controller;

import com.company.accessauditor.audit.dto.AuditRunResponse;
import com.company.accessauditor.audit.dto.AuditStartResponse;
import com.company.accessauditor.audit.entity.AuditTriggerType;
import com.company.accessauditor.audit.service.AuditRunService;
import com.company.accessauditor.common.response.PageResponse;
import com.company.accessauditor.common.security.Authorities;
import java.net.URI;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/audits")
public class AuditRunController {

    private final AuditRunService auditRunService;

    public AuditRunController(AuditRunService auditRunService) {
        this.auditRunService = auditRunService;
    }

    /**
     * Starts an audit in the background; poll {@code GET /audits/{id}} for the result.
     */
    @PostMapping
    @PreAuthorize(Authorities.ADMIN_OR_AUDITOR)
    public ResponseEntity<AuditStartResponse> start() {
        AuditStartResponse started = auditRunService.start(AuditTriggerType.MANUAL);
        return ResponseEntity.accepted()
                .location(URI.create("/api/v1/audits/" + started.auditId()))
                .body(started);
    }

    @GetMapping
    @PreAuthorize(Authorities.ANY_SYSTEM_ROLE)
    public PageResponse<AuditRunResponse> list(
            @PageableDefault(sort = "startedAt", direction = Sort.Direction.DESC) Pageable pageable) {
        return PageResponse.from(auditRunService.list(pageable));
    }

    @GetMapping("/{id}")
    @PreAuthorize(Authorities.ANY_SYSTEM_ROLE)
    public AuditRunResponse get(@PathVariable UUID id) {
        return auditRunService.get(id);
    }
}
