package com.company.accessauditor.user.service;

import com.company.accessauditor.auditlog.entity.AuditAction;
import com.company.accessauditor.auditlog.entity.AuditTargetType;
import com.company.accessauditor.auditlog.service.AuditLogService;
import com.company.accessauditor.common.domain.EntityStatus;
import com.company.accessauditor.common.exception.BusinessRuleException;
import com.company.accessauditor.common.exception.ConflictException;
import com.company.accessauditor.common.exception.ResourceNotFoundException;
import com.company.accessauditor.common.security.CurrentUserProvider;
import com.company.accessauditor.user.dto.CreateUserRequest;
import com.company.accessauditor.user.dto.UserResponse;
import com.company.accessauditor.user.entity.SystemRole;
import com.company.accessauditor.user.entity.SystemRoleName;
import com.company.accessauditor.user.entity.User;
import com.company.accessauditor.user.mapper.UserMapper;
import com.company.accessauditor.user.repository.SystemRoleRepository;
import com.company.accessauditor.user.repository.UserRepository;
import com.company.accessauditor.user.repository.UserSpecifications;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    static final String RESOURCE_NAME = "User";

    private final UserRepository userRepository;
    private final SystemRoleRepository systemRoleRepository;
    private final PasswordEncoder passwordEncoder;
    private final UserMapper userMapper;
    private final AuditLogService auditLogService;
    private final CurrentUserProvider currentUserProvider;

    public UserService(UserRepository userRepository,
                       SystemRoleRepository systemRoleRepository,
                       PasswordEncoder passwordEncoder,
                       UserMapper userMapper,
                       AuditLogService auditLogService,
                       CurrentUserProvider currentUserProvider) {
        this.userRepository = userRepository;
        this.systemRoleRepository = systemRoleRepository;
        this.passwordEncoder = passwordEncoder;
        this.userMapper = userMapper;
        this.auditLogService = auditLogService;
        this.currentUserProvider = currentUserProvider;
    }

    @Transactional
    public UserResponse create(CreateUserRequest request) {
        if (userRepository.existsByEmailIgnoreCase(request.email())) {
            throw new ConflictException("A user with this email already exists");
        }
        User user = new User(
                request.email().trim(),
                passwordEncoder.encode(request.password()),
                loadSystemRoles(request.systemRoles()));
        userRepository.save(user);
        UserResponse response = userMapper.toResponse(user);
        auditLogService.record(AuditAction.USER_CREATED, AuditTargetType.USER, user.getId(), null, response);
        return response;
    }

    @Transactional(readOnly = true)
    public UserResponse get(UUID id) {
        return userMapper.toResponse(getUser(id));
    }

    @Transactional(readOnly = true)
    public Page<UserResponse> search(String email, EntityStatus status, SystemRoleName role, Pageable pageable) {
        return userRepository.findAll(UserSpecifications.matching(email, status, role), pageable)
                .map(userMapper::toResponse);
    }

    @Transactional
    public UserResponse changeStatus(UUID id, EntityStatus newStatus) {
        User user = getUser(id);
        if (newStatus == EntityStatus.INACTIVE && isCurrentUser(id)) {
            throw new BusinessRuleException("You cannot deactivate your own account");
        }
        UserResponse before = userMapper.toResponse(user);
        user.changeStatus(newStatus);
        UserResponse after = userMapper.toResponse(userRepository.saveAndFlush(user));
        auditLogService.record(AuditAction.USER_STATUS_CHANGED, AuditTargetType.USER, id, before, after);
        return after;
    }

    @Transactional
    public UserResponse replaceSystemRoles(UUID id, Set<SystemRoleName> roleNames) {
        User user = getUser(id);
        if (isCurrentUser(id) && !roleNames.contains(SystemRoleName.ADMIN)) {
            throw new BusinessRuleException("You cannot remove the ADMIN role from your own account");
        }
        UserResponse before = userMapper.toResponse(user);
        user.replaceSystemRoles(loadSystemRoles(roleNames));
        UserResponse after = userMapper.toResponse(userRepository.saveAndFlush(user));
        auditLogService.record(AuditAction.USER_ROLES_CHANGED, AuditTargetType.USER, id, before, after);
        return after;
    }

    /**
     * Changes the password of a user after the caller has verified the current password.
     * The audit record contains no password data.
     */
    @Transactional
    public void changePassword(UUID id, String newRawPassword) {
        User user = getUser(id);
        user.changePasswordHash(passwordEncoder.encode(newRawPassword));
        auditLogService.record(AuditAction.USER_PASSWORD_CHANGED, AuditTargetType.USER, id, null, null);
    }

    /**
     * Used by authentication. Returns the entity because the caller needs the password hash.
     */
    @Transactional(readOnly = true)
    public Optional<User> findByEmail(String email) {
        return userRepository.findByEmailIgnoreCase(email.trim());
    }

    @Transactional(readOnly = true)
    public Optional<User> findWithSystemRoles(UUID id) {
        return userRepository.findWithSystemRolesById(id);
    }

    @Transactional(readOnly = true)
    public void requireExists(UUID id) {
        if (!userRepository.existsById(id)) {
            throw new ResourceNotFoundException(RESOURCE_NAME, id);
        }
    }

    @Transactional(readOnly = true)
    public boolean anyUserHasRole(SystemRoleName roleName) {
        return userRepository.existsBySystemRole(roleName);
    }

    private User getUser(UUID id) {
        return userRepository.findWithSystemRolesById(id)
                .orElseThrow(() -> new ResourceNotFoundException(RESOURCE_NAME, id));
    }

    private Set<SystemRole> loadSystemRoles(Set<SystemRoleName> names) {
        Set<SystemRole> roles = systemRoleRepository.findByNameIn(names);
        if (roles.size() != names.size()) {
            throw new IllegalStateException("System roles are missing from the database");
        }
        return roles;
    }

    private boolean isCurrentUser(UUID id) {
        return currentUserProvider.currentUserId().map(id::equals).orElse(false);
    }
}
