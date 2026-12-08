package com.company.accessauditor.access.service;

import com.company.accessauditor.access.dto.AssignPermissionRequest;
import com.company.accessauditor.access.dto.AssignRoleRequest;
import com.company.accessauditor.access.dto.AssignmentResponse;
import com.company.accessauditor.access.dto.RoleMemberResponse;
import com.company.accessauditor.access.entity.AccessAssignment;
import com.company.accessauditor.access.entity.AssignmentStatus;
import com.company.accessauditor.access.entity.PermissionAssignment;
import com.company.accessauditor.access.entity.RoleAssignment;
import com.company.accessauditor.access.mapper.AssignmentMapper;
import com.company.accessauditor.access.repository.PermissionAssignmentRepository;
import com.company.accessauditor.access.repository.RoleAssignmentRepository;
import com.company.accessauditor.auditlog.entity.AuditAction;
import com.company.accessauditor.auditlog.entity.AuditTargetType;
import com.company.accessauditor.auditlog.service.AuditLogService;
import com.company.accessauditor.common.exception.BusinessRuleException;
import com.company.accessauditor.common.exception.ConflictException;
import com.company.accessauditor.common.exception.ResourceNotFoundException;
import com.company.accessauditor.common.security.CurrentUserProvider;
import com.company.accessauditor.employee.entity.Employee;
import com.company.accessauditor.employee.service.EmployeeService;
import com.company.accessauditor.permission.entity.Permission;
import com.company.accessauditor.permission.service.PermissionService;
import com.company.accessauditor.role.entity.BusinessRole;
import com.company.accessauditor.role.service.RoleService;
import java.time.Clock;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.UnaryOperator;
import java.util.stream.Stream;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Assigns and revokes business roles and direct permissions. Every change is written to the audit
 * log in the same transaction.
 */
@Service
public class AccessAssignmentService {

    private final RoleAssignmentRepository roleAssignmentRepository;
    private final PermissionAssignmentRepository permissionAssignmentRepository;
    private final EmployeeService employeeService;
    private final RoleService roleService;
    private final PermissionService permissionService;
    private final AssignmentMapper assignmentMapper;
    private final AuditLogService auditLogService;
    private final CurrentUserProvider currentUserProvider;
    private final Clock clock;

    public AccessAssignmentService(RoleAssignmentRepository roleAssignmentRepository,
                                   PermissionAssignmentRepository permissionAssignmentRepository,
                                   EmployeeService employeeService,
                                   RoleService roleService,
                                   PermissionService permissionService,
                                   AssignmentMapper assignmentMapper,
                                   AuditLogService auditLogService,
                                   CurrentUserProvider currentUserProvider,
                                   Clock clock) {
        this.roleAssignmentRepository = roleAssignmentRepository;
        this.permissionAssignmentRepository = permissionAssignmentRepository;
        this.employeeService = employeeService;
        this.roleService = roleService;
        this.permissionService = permissionService;
        this.assignmentMapper = assignmentMapper;
        this.auditLogService = auditLogService;
        this.currentUserProvider = currentUserProvider;
        this.clock = clock;
    }

    @Transactional
    public AssignmentResponse assignRole(UUID employeeId, AssignRoleRequest request) {
        Employee employee = getActiveEmployee(employeeId);
        BusinessRole role = roleService.getActiveEntity(request.roleId());
        Instant now = clock.instant();
        Optional<RoleAssignment> existing = roleAssignmentRepository
                .findByEmployeeIdAndRoleIdAndStatus(employeeId, role.getId(), AssignmentStatus.ACTIVE);
        rejectDuplicateOrExpire(existing, now,
                "The employee already has an active assignment of role " + role.getName(),
                roleAssignmentRepository::saveAndFlush, expired -> assignmentMapper.toResponse(expired, now));

        RoleAssignment assignment = new RoleAssignment(employee, role, now, request.expiresAt(),
                currentUserProvider.currentUserId().orElse(null), request.reason());
        roleAssignmentRepository.saveAndFlush(assignment);
        AssignmentResponse response = assignmentMapper.toResponse(assignment, now);
        auditLogService.record(AuditAction.ROLE_ASSIGNED, AuditTargetType.EMPLOYEE, employeeId, null, response);
        return response;
    }

    @Transactional
    public void revokeRole(UUID employeeId, UUID roleId) {
        employeeService.requireExists(employeeId);
        RoleAssignment assignment = roleAssignmentRepository
                .findByEmployeeIdAndRoleIdAndStatus(employeeId, roleId, AssignmentStatus.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException("Active role assignment", roleId));
        Instant now = clock.instant();
        AssignmentResponse before = assignmentMapper.toResponse(assignment, now);
        assignment.revoke(currentUserProvider.currentUserId().orElse(null), now);
        roleAssignmentRepository.saveAndFlush(assignment);
        auditLogService.record(AuditAction.ROLE_REVOKED, AuditTargetType.EMPLOYEE, employeeId,
                before, assignmentMapper.toResponse(assignment, now));
    }

    @Transactional
    public AssignmentResponse assignPermission(UUID employeeId, AssignPermissionRequest request) {
        Employee employee = getActiveEmployee(employeeId);
        Permission permission = permissionService.getActiveEntity(request.permissionId());
        Instant now = clock.instant();
        Optional<PermissionAssignment> existing = permissionAssignmentRepository
                .findByEmployeeIdAndPermissionIdAndStatus(employeeId, permission.getId(), AssignmentStatus.ACTIVE);
        rejectDuplicateOrExpire(existing, now,
                "The employee already has an active direct assignment of permission " + permission.getName(),
                permissionAssignmentRepository::saveAndFlush, expired -> assignmentMapper.toResponse(expired, now));

        PermissionAssignment assignment = new PermissionAssignment(employee, permission, now, request.expiresAt(),
                currentUserProvider.currentUserId().orElse(null), request.reason());
        permissionAssignmentRepository.saveAndFlush(assignment);
        AssignmentResponse response = assignmentMapper.toResponse(assignment, now);
        auditLogService.record(AuditAction.PERMISSION_ASSIGNED, AuditTargetType.EMPLOYEE, employeeId, null, response);
        return response;
    }

    @Transactional
    public void revokePermission(UUID employeeId, UUID permissionId) {
        employeeService.requireExists(employeeId);
        PermissionAssignment assignment = permissionAssignmentRepository
                .findByEmployeeIdAndPermissionIdAndStatus(employeeId, permissionId, AssignmentStatus.ACTIVE)
                .orElseThrow(() -> new ResourceNotFoundException("Active direct permission assignment", permissionId));
        Instant now = clock.instant();
        AssignmentResponse before = assignmentMapper.toResponse(assignment, now);
        assignment.revoke(currentUserProvider.currentUserId().orElse(null), now);
        permissionAssignmentRepository.saveAndFlush(assignment);
        auditLogService.record(AuditAction.PERMISSION_REVOKED, AuditTargetType.EMPLOYEE, employeeId,
                before, assignmentMapper.toResponse(assignment, now));
    }

    /**
     * Full assignment history of an employee, newest first, including revoked and expired records.
     */
    @Transactional(readOnly = true)
    public List<AssignmentResponse> history(UUID employeeId) {
        employeeService.requireExists(employeeId);
        Instant now = clock.instant();
        Stream<AssignmentResponse> roles = roleAssignmentRepository.findByEmployeeIdOrderByAssignedAtDesc(employeeId)
                .stream().map(assignment -> assignmentMapper.toResponse(assignment, now));
        Stream<AssignmentResponse> permissions = permissionAssignmentRepository
                .findByEmployeeIdOrderByAssignedAtDesc(employeeId)
                .stream().map(assignment -> assignmentMapper.toResponse(assignment, now));
        return Stream.concat(roles, permissions)
                .sorted(Comparator.comparing(AssignmentResponse::assignedAt).reversed())
                .toList();
    }

    @Transactional(readOnly = true)
    public Page<RoleMemberResponse> roleMembers(UUID roleId, Pageable pageable) {
        roleService.getEntity(roleId);
        return roleAssignmentRepository.findByRoleIdAndStatus(roleId, AssignmentStatus.ACTIVE, pageable)
                .map(assignmentMapper::toRoleMember);
    }

    private Employee getActiveEmployee(UUID employeeId) {
        Employee employee = employeeService.getEntity(employeeId);
        if (!employee.isActive()) {
            throw new BusinessRuleException("Access cannot be assigned to an inactive employee");
        }
        return employee;
    }

    /**
     * An existing active assignment is a duplicate unless its expiry date has passed. In that case
     * it is moved to EXPIRED first, so history is preserved and the new assignment can be created.
     */
    private <T extends AccessAssignment> void rejectDuplicateOrExpire(
            Optional<T> existing, Instant now, String duplicateMessage,
            UnaryOperator<T> saver, Function<T, AssignmentResponse> toResponse) {
        if (existing.isEmpty()) {
            return;
        }
        T assignment = existing.get();
        if (!assignment.isExpiredButMarkedActive(now)) {
            throw new ConflictException(duplicateMessage);
        }
        assignment.markExpired();
        saver.apply(assignment);
        auditLogService.record(AuditAction.ASSIGNMENT_EXPIRED, AuditTargetType.EMPLOYEE,
                assignment.getEmployee().getId(), null, toResponse.apply(assignment));
    }
}
