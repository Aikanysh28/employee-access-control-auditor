package com.company.accessauditor.policy.controller;

import com.company.accessauditor.common.domain.StatusChangeRequest;
import com.company.accessauditor.common.response.PageResponse;
import com.company.accessauditor.common.security.Authorities;
import com.company.accessauditor.policy.dto.CreatePolicyRequest;
import com.company.accessauditor.policy.dto.PolicyResponse;
import com.company.accessauditor.policy.dto.PolicySummaryResponse;
import com.company.accessauditor.policy.dto.UpdatePolicyRequest;
import com.company.accessauditor.policy.entity.PolicyType;
import com.company.accessauditor.policy.service.AccessPolicyService;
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
@RequestMapping("/api/v1/access-policies")
public class AccessPolicyController {

    private final AccessPolicyService policyService;

    public AccessPolicyController(AccessPolicyService policyService) {
        this.policyService = policyService;
    }

    @GetMapping
    @PreAuthorize(Authorities.ADMIN_OR_AUDITOR)
    public PageResponse<PolicySummaryResponse> list(
            @RequestParam(required = false) PolicyType policyType,
            @PageableDefault(sort = "name") Pageable pageable) {
        return PageResponse.from(policyService.list(policyType, pageable));
    }

    @GetMapping("/{id}")
    @PreAuthorize(Authorities.ADMIN_OR_AUDITOR)
    public PolicyResponse get(@PathVariable UUID id) {
        return policyService.get(id);
    }

    @PostMapping
    @PreAuthorize(Authorities.ADMIN)
    public ResponseEntity<PolicyResponse> create(@Valid @RequestBody CreatePolicyRequest request) {
        PolicyResponse created = policyService.create(request);
        return ResponseEntity.created(URI.create("/api/v1/access-policies/" + created.id())).body(created);
    }

    @PutMapping("/{id}")
    @PreAuthorize(Authorities.ADMIN)
    public PolicyResponse update(@PathVariable UUID id, @Valid @RequestBody UpdatePolicyRequest request) {
        return policyService.update(id, request);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize(Authorities.ADMIN)
    public PolicyResponse changeStatus(@PathVariable UUID id, @Valid @RequestBody StatusChangeRequest request) {
        return policyService.changeStatus(id, request.status());
    }
}
