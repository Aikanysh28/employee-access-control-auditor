package com.company.accessauditor.security.service;

import com.company.accessauditor.common.domain.EntityStatus;
import com.company.accessauditor.common.security.AuthenticatedUser;
import com.company.accessauditor.employee.service.EmployeeService;
import com.company.accessauditor.user.entity.SystemRoleName;
import com.company.accessauditor.user.entity.User;
import com.company.accessauditor.user.service.UserService;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

/**
 * Decides whether an application user may access the application right now. Used both at login
 * and on every authenticated request, so deactivation takes effect even for issued tokens.
 */
@Service
public class AccountStateService {

    private final UserService userService;
    private final EmployeeService employeeService;

    public AccountStateService(UserService userService, EmployeeService employeeService) {
        this.userService = userService;
        this.employeeService = employeeService;
    }

    /**
     * Returns the user with current system roles if the account and its linked employee are active.
     */
    public Optional<AuthenticatedUser> loadActiveAccount(UUID userId) {
        return userService.findWithSystemRoles(userId)
                .filter(this::isAllowedToAccess)
                .map(AccountStateService::toAuthenticatedUser);
    }

    public boolean isAllowedToAccess(User user) {
        if (!user.isActive()) {
            return false;
        }
        return employeeService.findLinkedEmployeeStatus(user.getId())
                .map(status -> status == EntityStatus.ACTIVE)
                .orElse(true);
    }

    static AuthenticatedUser toAuthenticatedUser(User user) {
        return new AuthenticatedUser(
                user.getId(),
                user.getEmail(),
                user.getSystemRoleNames().stream().map(SystemRoleName::name).collect(Collectors.toSet()));
    }
}
