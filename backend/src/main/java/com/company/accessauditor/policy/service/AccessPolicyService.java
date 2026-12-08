package com.company.accessauditor.policy.service;

import com.company.accessauditor.auditlog.entity.AuditAction;
import com.company.accessauditor.auditlog.entity.AuditTargetType;
import com.company.accessauditor.auditlog.service.AuditLogService;
import com.company.accessauditor.common.domain.EntityStatus;
import com.company.accessauditor.common.exception.ConflictException;
import com.company.accessauditor.common.exception.ResourceNotFoundException;
import com.company.accessauditor.department.entity.Department;
import com.company.accessauditor.department.service.DepartmentService;
import com.company.accessauditor.permission.entity.Permission;
import com.company.accessauditor.permission.service.PermissionService;
import com.company.accessauditor.policy.dto.CreatePolicyRequest;
import com.company.accessauditor.policy.dto.PolicyResponse;
import com.company.accessauditor.policy.dto.PolicySummaryResponse;
import com.company.accessauditor.policy.dto.UpdatePolicyRequest;
import com.company.accessauditor.policy.entity.AccessPolicy;
import com.company.accessauditor.policy.entity.PolicyType;
import com.company.accessauditor.policy.mapper.PolicyMapper;
import com.company.accessauditor.policy.repository.AccessPolicyRepository;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Manages job title and department access policies. At most one active policy may exist per job
 * title (compared case-insensitively) and per department.
 */
@Service
public class AccessPolicyService {

    static final String RESOURCE_NAME = "Access policy";
    private static final UUID NO_EXCLUDED_ID = new UUID(0L, 0L);

    private final AccessPolicyRepository policyRepository;
    private final PermissionService permissionService;
    private final DepartmentService departmentService;
    private final PolicyMapper policyMapper;
    private final AuditLogService auditLogService;

    public AccessPolicyService(AccessPolicyRepository policyRepository,
                               PermissionService permissionService,
                               DepartmentService departmentService,
                               PolicyMapper policyMapper,
                               AuditLogService auditLogService) {
        this.policyRepository = policyRepository;
        this.permissionService = permissionService;
        this.departmentService = departmentService;
        this.policyMapper = policyMapper;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public PolicyResponse create(CreatePolicyRequest request) {
        String name = request.name().trim();
        if (policyRepository.existsByName(name)) {
            throw new ConflictException("An access policy with this name already exists");
        }
        Set<Permission> permissions = permissionService.getEntities(request.allowedPermissionIds());
        AccessPolicy policy = switch (request.policyType()) {
            case JOB_TITLE -> {
                String jobTitle = request.jobTitle().trim();
                rejectSecondActiveJobTitlePolicy(jobTitle, NO_EXCLUDED_ID);
                yield AccessPolicy.forJobTitle(name, jobTitle, permissions);
            }
            case DEPARTMENT -> {
                Department department = departmentService.getActiveEntity(request.departmentId());
                rejectSecondActiveDepartmentPolicy(department.getId(), NO_EXCLUDED_ID);
                yield AccessPolicy.forDepartment(name, department, permissions);
            }
        };
        policyRepository.saveAndFlush(policy);
        PolicyResponse response = policyMapper.toResponse(policy);
        auditLogService.record(AuditAction.POLICY_CREATED, AuditTargetType.POLICY, policy.getId(), null, response);
        return response;
    }

    @Transactional
    public PolicyResponse update(UUID id, UpdatePolicyRequest request) {
        AccessPolicy policy = getEntity(id);
        String name = request.name().trim();
        if (policyRepository.existsByNameAndIdNot(name, id)) {
            throw new ConflictException("An access policy with this name already exists");
        }
        PolicyResponse before = policyMapper.toResponse(policy);
        policy.update(name, permissionService.getEntities(request.allowedPermissionIds()));
        return saveAndLog(policy, AuditAction.POLICY_UPDATED, before);
    }

    @Transactional
    public PolicyResponse changeStatus(UUID id, EntityStatus newStatus) {
        AccessPolicy policy = getEntity(id);
        if (newStatus == EntityStatus.ACTIVE) {
            if (policy.getPolicyType() == PolicyType.JOB_TITLE) {
                rejectSecondActiveJobTitlePolicy(policy.getJobTitle(), id);
            } else {
                rejectSecondActiveDepartmentPolicy(policy.getDepartment().getId(), id);
            }
        }
        PolicyResponse before = policyMapper.toResponse(policy);
        policy.changeStatus(newStatus);
        return saveAndLog(policy, AuditAction.POLICY_STATUS_CHANGED, before);
    }

    @Transactional(readOnly = true)
    public PolicyResponse get(UUID id) {
        return policyMapper.toResponse(getEntity(id));
    }

    @Transactional(readOnly = true)
    public Page<PolicySummaryResponse> list(PolicyType policyType, Pageable pageable) {
        Page<AccessPolicy> page = policyType == null
                ? policyRepository.findAll(pageable)
                : policyRepository.findByPolicyType(policyType, pageable);
        return page.map(policyMapper::toSummary);
    }

    /**
     * All active policies with their allowed permissions, loaded in one query for an audit run.
     */
    @Transactional(readOnly = true)
    public List<AccessPolicy> findActivePolicies() {
        return policyRepository.findByStatus(EntityStatus.ACTIVE);
    }

    private void rejectSecondActiveJobTitlePolicy(String jobTitle, UUID excludedId) {
        if (policyRepository.existsOtherActiveForJobTitle(jobTitle, excludedId)) {
            throw new ConflictException("An active policy already exists for job title " + jobTitle);
        }
    }

    private void rejectSecondActiveDepartmentPolicy(UUID departmentId, UUID excludedId) {
        if (policyRepository.existsOtherActiveForDepartment(departmentId, excludedId)) {
            throw new ConflictException("An active policy already exists for this department");
        }
    }

    private AccessPolicy getEntity(UUID id) {
        return policyRepository.findWithDetailsById(id)
                .orElseThrow(() -> new ResourceNotFoundException(RESOURCE_NAME, id));
    }

    private PolicyResponse saveAndLog(AccessPolicy policy, AuditAction action, PolicyResponse before) {
        PolicyResponse after = policyMapper.toResponse(policyRepository.saveAndFlush(policy));
        auditLogService.record(action, AuditTargetType.POLICY, policy.getId(), before, after);
        return after;
    }
}
