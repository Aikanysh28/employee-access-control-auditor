package com.company.accessauditor.security.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.company.accessauditor.common.domain.EntityStatus;
import com.company.accessauditor.employee.service.EmployeeService;
import com.company.accessauditor.user.entity.User;
import com.company.accessauditor.user.service.UserService;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AccountStateServiceTest {

    @Mock
    private UserService userService;

    @Mock
    private EmployeeService employeeService;

    @InjectMocks
    private AccountStateService accountStateService;

    @Test
    void should_AllowAccess_When_UserActiveAndNotLinked() {
        User user = activeUser();
        when(employeeService.findLinkedEmployeeStatus(user.getId())).thenReturn(Optional.empty());

        assertThat(accountStateService.isAllowedToAccess(user)).isTrue();
    }

    @Test
    void should_AllowAccess_When_UserAndLinkedEmployeeActive() {
        User user = activeUser();
        when(employeeService.findLinkedEmployeeStatus(user.getId())).thenReturn(Optional.of(EntityStatus.ACTIVE));

        assertThat(accountStateService.isAllowedToAccess(user)).isTrue();
    }

    @Test
    void should_DenyAccess_When_LinkedEmployeeInactive() {
        User user = activeUser();
        when(employeeService.findLinkedEmployeeStatus(user.getId())).thenReturn(Optional.of(EntityStatus.INACTIVE));

        assertThat(accountStateService.isAllowedToAccess(user)).isFalse();
    }

    @Test
    void should_DenyAccess_When_UserInactive() {
        User user = activeUser();
        user.changeStatus(EntityStatus.INACTIVE);

        assertThat(accountStateService.isAllowedToAccess(user)).isFalse();
    }

    @Test
    void should_ReturnEmpty_When_UserDoesNotExist() {
        User user = activeUser();
        when(userService.findWithSystemRoles(user.getId())).thenReturn(Optional.empty());

        assertThat(accountStateService.loadActiveAccount(user.getId())).isEmpty();
    }

    private static User activeUser() {
        return new User("user@company.com", "hash", Set.of());
    }
}
