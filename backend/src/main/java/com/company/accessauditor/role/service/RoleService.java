package com.company.accessauditor.role.service;

import com.company.accessauditor.auditlog.entity.AuditAction;
import com.company.accessauditor.auditlog.entity.AuditTargetType;
import com.company.accessauditor.auditlog.service.AuditLogService;
import com.company.accessauditor.common.domain.EntityStatus;
import com.company.accessauditor.common.exception.BusinessRuleException;
import com.company.accessauditor.common.exception.ConflictException;
import com.company.accessauditor.common.exception.ResourceNotFoundException;
import com.company.accessauditor.permission.entity.Permission;
import com.company.accessauditor.permission.service.PermissionService;
import com.company.accessauditor.role.dto.RoleRequest;
import com.company.accessauditor.role.dto.RoleResponse;
import com.company.accessauditor.role.entity.BusinessRole;
import com.company.accessauditor.role.mapper.RoleMapper;
import com.company.accessauditor.role.repository.BusinessRoleRepository;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RoleService {

    public static final String RESOURCE_NAME = "Business role";
    private static final String DUPLICATE_NAME_MESSAGE = "A business role with this name already exists";

    private final BusinessRoleRepository roleRepository;
    private final PermissionService permissionService;
    private final RoleMapper roleMapper;
    private final AuditLogService auditLogService;

    public RoleService(BusinessRoleRepository roleRepository,
                       PermissionService permissionService,
                       RoleMapper roleMapper,
                       AuditLogService auditLogService) {
        this.roleRepository = roleRepository;
        this.permissionService = permissionService;
        this.roleMapper = roleMapper;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public RoleResponse create(RoleRequest request) {
        if (roleRepository.existsByName(request.name())) {
            throw new ConflictException(DUPLICATE_NAME_MESSAGE);
        }
        BusinessRole role = roleRepository.save(new BusinessRole(request.name(), request.description()));
        RoleResponse response = roleMapper.toResponse(role);
        auditLogService.record(AuditAction.ROLE_CREATED, AuditTargetType.ROLE, role.getId(), null, response);
        return response;
    }

    @Transactional
    public RoleResponse update(UUID id, RoleRequest request) {
        BusinessRole role = getEntity(id);
        if (roleRepository.existsByNameAndIdNot(request.name(), id)) {
            throw new ConflictException(DUPLICATE_NAME_MESSAGE);
        }
        RoleResponse before = roleMapper.toResponse(role);
        role.update(request.name(), request.description());
        return saveAndLog(role, AuditAction.ROLE_UPDATED, before);
    }

    /**
     * Deactivation keeps the role and its assignments for history; an inactive role grants nothing.
     */
    @Transactional
    public RoleResponse changeStatus(UUID id, EntityStatus newStatus) {
        BusinessRole role = getEntity(id);
        RoleResponse before = roleMapper.toResponse(role);
        role.changeStatus(newStatus);
        return saveAndLog(role, AuditAction.ROLE_STATUS_CHANGED, before);
    }

    @Transactional
    public RoleResponse addPermission(UUID roleId, UUID permissionId) {
        BusinessRole role = getEntity(roleId);
        Permission permission = permissionService.getActiveEntity(permissionId);
        RoleResponse before = roleMapper.toResponse(role);
        if (!role.addPermission(permission)) {
            throw new ConflictException("The role already contains permission %s".formatted(permission.getName()));
        }
        return saveAndLog(role, AuditAction.ROLE_PERMISSION_ADDED, before);
    }

    @Transactional
    public RoleResponse removePermission(UUID roleId, UUID permissionId) {
        BusinessRole role = getEntity(roleId);
        Permission permission = permissionService.getEntity(permissionId);
        RoleResponse before = roleMapper.toResponse(role);
        if (!role.removePermission(permission)) {
            throw new ResourceNotFoundException("Permission of the role", permissionId);
        }
        return saveAndLog(role, AuditAction.ROLE_PERMISSION_REMOVED, before);
    }

    @Transactional(readOnly = true)
    public RoleResponse get(UUID id) {
        return roleMapper.toResponse(getEntity(id));
    }

    @Transactional(readOnly = true)
    public Page<RoleResponse> list(EntityStatus status, Pageable pageable) {
        Page<BusinessRole> page = status == null
                ? roleRepository.findAll(pageable)
                : roleRepository.findByStatus(status, pageable);
        return page.map(roleMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public BusinessRole getEntity(UUID id) {
        return roleRepository.findWithPermissionsById(id)
                .orElseThrow(() -> new ResourceNotFoundException(RESOURCE_NAME, id));
    }

    /**
     * Returns an active role for assigning it to an employee.
     */
    @Transactional(readOnly = true)
    public BusinessRole getActiveEntity(UUID id) {
        BusinessRole role = getEntity(id);
        if (!role.isActive()) {
            throw new BusinessRuleException("Business role %s is inactive".formatted(role.getName()));
        }
        return role;
    }

    private RoleResponse saveAndLog(BusinessRole role, AuditAction action, RoleResponse before) {
        RoleResponse after = roleMapper.toResponse(roleRepository.saveAndFlush(role));
        auditLogService.record(action, AuditTargetType.ROLE, role.getId(), before, after);
        return after;
    }
}
