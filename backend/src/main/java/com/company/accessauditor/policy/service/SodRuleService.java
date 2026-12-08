package com.company.accessauditor.policy.service;

import com.company.accessauditor.auditlog.entity.AuditAction;
import com.company.accessauditor.auditlog.entity.AuditTargetType;
import com.company.accessauditor.auditlog.service.AuditLogService;
import com.company.accessauditor.common.domain.EntityStatus;
import com.company.accessauditor.common.exception.ConflictException;
import com.company.accessauditor.common.exception.ResourceNotFoundException;
import com.company.accessauditor.permission.service.PermissionService;
import com.company.accessauditor.policy.dto.SodRuleRequest;
import com.company.accessauditor.policy.dto.SodRuleResponse;
import com.company.accessauditor.policy.entity.SodRule;
import com.company.accessauditor.policy.mapper.PolicyMapper;
import com.company.accessauditor.policy.repository.SodRuleRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SodRuleService {

    static final String RESOURCE_NAME = "SoD rule";
    private static final String DUPLICATE_NAME_MESSAGE = "An SoD rule with this name already exists";

    private final SodRuleRepository sodRuleRepository;
    private final PermissionService permissionService;
    private final PolicyMapper policyMapper;
    private final AuditLogService auditLogService;

    public SodRuleService(SodRuleRepository sodRuleRepository,
                          PermissionService permissionService,
                          PolicyMapper policyMapper,
                          AuditLogService auditLogService) {
        this.sodRuleRepository = sodRuleRepository;
        this.permissionService = permissionService;
        this.policyMapper = policyMapper;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public SodRuleResponse create(SodRuleRequest request) {
        String name = request.name().trim();
        if (sodRuleRepository.existsByName(name)) {
            throw new ConflictException(DUPLICATE_NAME_MESSAGE);
        }
        SodRule rule = new SodRule(name, request.description(), request.severity(),
                permissionService.getEntities(request.conflictingPermissionIds()));
        sodRuleRepository.saveAndFlush(rule);
        SodRuleResponse response = policyMapper.toResponse(rule);
        auditLogService.record(AuditAction.SOD_RULE_CREATED, AuditTargetType.SOD_RULE, rule.getId(), null, response);
        return response;
    }

    @Transactional
    public SodRuleResponse update(UUID id, SodRuleRequest request) {
        SodRule rule = getEntity(id);
        String name = request.name().trim();
        if (sodRuleRepository.existsByNameAndIdNot(name, id)) {
            throw new ConflictException(DUPLICATE_NAME_MESSAGE);
        }
        SodRuleResponse before = policyMapper.toResponse(rule);
        rule.update(name, request.description(), request.severity(),
                permissionService.getEntities(request.conflictingPermissionIds()));
        return saveAndLog(rule, AuditAction.SOD_RULE_UPDATED, before);
    }

    @Transactional
    public SodRuleResponse changeStatus(UUID id, EntityStatus newStatus) {
        SodRule rule = getEntity(id);
        SodRuleResponse before = policyMapper.toResponse(rule);
        rule.changeStatus(newStatus);
        return saveAndLog(rule, AuditAction.SOD_RULE_STATUS_CHANGED, before);
    }

    @Transactional(readOnly = true)
    public SodRuleResponse get(UUID id) {
        return policyMapper.toResponse(getEntity(id));
    }

    /**
     * SoD rules are few configuration records, so they are listed without pagination.
     */
    @Transactional(readOnly = true)
    public List<SodRuleResponse> list() {
        return sodRuleRepository.findAll(Sort.by("name")).stream()
                .map(policyMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<SodRule> findActiveRules() {
        return sodRuleRepository.findByStatus(EntityStatus.ACTIVE);
    }

    private SodRule getEntity(UUID id) {
        return sodRuleRepository.findWithPermissionsById(id)
                .orElseThrow(() -> new ResourceNotFoundException(RESOURCE_NAME, id));
    }

    private SodRuleResponse saveAndLog(SodRule rule, AuditAction action, SodRuleResponse before) {
        SodRuleResponse after = policyMapper.toResponse(sodRuleRepository.saveAndFlush(rule));
        auditLogService.record(action, AuditTargetType.SOD_RULE, rule.getId(), before, after);
        return after;
    }
}
