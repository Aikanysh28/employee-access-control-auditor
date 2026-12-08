package com.company.accessauditor.permission.service;

import com.company.accessauditor.auditlog.entity.AuditAction;
import com.company.accessauditor.auditlog.entity.AuditTargetType;
import com.company.accessauditor.auditlog.service.AuditLogService;
import com.company.accessauditor.common.domain.EntityStatus;
import com.company.accessauditor.common.exception.BusinessRuleException;
import com.company.accessauditor.common.exception.ConflictException;
import com.company.accessauditor.common.exception.ResourceNotFoundException;
import com.company.accessauditor.permission.dto.CreatePermissionRequest;
import com.company.accessauditor.permission.dto.PermissionResponse;
import com.company.accessauditor.permission.dto.UpdatePermissionRequest;
import com.company.accessauditor.permission.entity.Permission;
import com.company.accessauditor.permission.mapper.PermissionMapper;
import com.company.accessauditor.permission.repository.PermissionRepository;
import com.company.accessauditor.permission.repository.PermissionSpecifications;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PermissionService {

    public static final String RESOURCE_NAME = "Permission";

    private final PermissionRepository permissionRepository;
    private final PermissionMapper permissionMapper;
    private final AuditLogService auditLogService;

    public PermissionService(PermissionRepository permissionRepository,
                             PermissionMapper permissionMapper,
                             AuditLogService auditLogService) {
        this.permissionRepository = permissionRepository;
        this.permissionMapper = permissionMapper;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public PermissionResponse create(CreatePermissionRequest request) {
        if (permissionRepository.existsByName(request.name())) {
            throw new ConflictException("A permission with this name already exists");
        }
        Permission permission = permissionRepository.save(new Permission(
                request.name(), request.description(), request.resource().trim(), request.action().trim()));
        PermissionResponse response = permissionMapper.toResponse(permission);
        auditLogService.record(AuditAction.PERMISSION_CREATED, AuditTargetType.PERMISSION,
                permission.getId(), null, response);
        return response;
    }

    @Transactional
    public PermissionResponse update(UUID id, UpdatePermissionRequest request) {
        Permission permission = getEntity(id);
        PermissionResponse before = permissionMapper.toResponse(permission);
        permission.update(request.description(), request.resource().trim(), request.action().trim());
        return saveAndLog(permission, AuditAction.PERMISSION_UPDATED, before);
    }

    /**
     * An inactive permission stops granting access everywhere, but remains in roles, policies and
     * history, so it can be reactivated.
     */
    @Transactional
    public PermissionResponse changeStatus(UUID id, EntityStatus newStatus) {
        Permission permission = getEntity(id);
        PermissionResponse before = permissionMapper.toResponse(permission);
        permission.changeStatus(newStatus);
        return saveAndLog(permission, AuditAction.PERMISSION_STATUS_CHANGED, before);
    }

    @Transactional(readOnly = true)
    public PermissionResponse get(UUID id) {
        return permissionMapper.toResponse(getEntity(id));
    }

    @Transactional(readOnly = true)
    public Page<PermissionResponse> search(String search, String resource, EntityStatus status, Pageable pageable) {
        return permissionRepository.findAll(PermissionSpecifications.matching(search, resource, status), pageable)
                .map(permissionMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public Permission getEntity(UUID id) {
        return permissionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(RESOURCE_NAME, id));
    }

    /**
     * Returns an active permission for granting it to a role, an employee or a policy.
     */
    @Transactional(readOnly = true)
    public Permission getActiveEntity(UUID id) {
        Permission permission = getEntity(id);
        if (!permission.isActive()) {
            throw new BusinessRuleException("Permission %s is inactive".formatted(permission.getName()));
        }
        return permission;
    }

    /**
     * Loads all given permissions, failing with 404 if any of them does not exist.
     */
    @Transactional(readOnly = true)
    public Set<Permission> getEntities(Collection<UUID> ids) {
        Set<UUID> requestedIds = new HashSet<>(ids);
        List<Permission> found = permissionRepository.findAllById(requestedIds);
        if (found.size() != requestedIds.size()) {
            Set<UUID> foundIds = found.stream().map(Permission::getId).collect(Collectors.toSet());
            UUID missingId = requestedIds.stream().filter(id -> !foundIds.contains(id)).findFirst().orElseThrow();
            throw new ResourceNotFoundException(RESOURCE_NAME, missingId);
        }
        return new HashSet<>(found);
    }

    private PermissionResponse saveAndLog(Permission permission, AuditAction action, PermissionResponse before) {
        PermissionResponse after = permissionMapper.toResponse(permissionRepository.saveAndFlush(permission));
        auditLogService.record(action, AuditTargetType.PERMISSION, permission.getId(), before, after);
        return after;
    }
}
