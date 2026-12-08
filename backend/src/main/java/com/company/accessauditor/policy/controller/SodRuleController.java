package com.company.accessauditor.policy.controller;

import com.company.accessauditor.common.domain.StatusChangeRequest;
import com.company.accessauditor.common.security.Authorities;
import com.company.accessauditor.policy.dto.SodRuleRequest;
import com.company.accessauditor.policy.dto.SodRuleResponse;
import com.company.accessauditor.policy.service.SodRuleService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/sod-rules")
public class SodRuleController {

    private final SodRuleService sodRuleService;

    public SodRuleController(SodRuleService sodRuleService) {
        this.sodRuleService = sodRuleService;
    }

    @GetMapping
    @PreAuthorize(Authorities.ADMIN_OR_AUDITOR)
    public List<SodRuleResponse> list() {
        return sodRuleService.list();
    }

    @GetMapping("/{id}")
    @PreAuthorize(Authorities.ADMIN_OR_AUDITOR)
    public SodRuleResponse get(@PathVariable UUID id) {
        return sodRuleService.get(id);
    }

    @PostMapping
    @PreAuthorize(Authorities.ADMIN)
    public ResponseEntity<SodRuleResponse> create(@Valid @RequestBody SodRuleRequest request) {
        SodRuleResponse created = sodRuleService.create(request);
        return ResponseEntity.created(URI.create("/api/v1/sod-rules/" + created.id())).body(created);
    }

    @PutMapping("/{id}")
    @PreAuthorize(Authorities.ADMIN)
    public SodRuleResponse update(@PathVariable UUID id, @Valid @RequestBody SodRuleRequest request) {
        return sodRuleService.update(id, request);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize(Authorities.ADMIN)
    public SodRuleResponse changeStatus(@PathVariable UUID id, @Valid @RequestBody StatusChangeRequest request) {
        return sodRuleService.changeStatus(id, request.status());
    }
}
