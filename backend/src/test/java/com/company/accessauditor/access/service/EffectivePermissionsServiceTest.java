package com.company.accessauditor.access.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.company.accessauditor.access.dto.AssignmentType;
import com.company.accessauditor.access.dto.EffectivePermission;
import com.company.accessauditor.access.repository.EffectivePermissionQuery;
import com.company.accessauditor.access.repository.EffectivePermissionQuery.PermissionGrant;
import com.company.accessauditor.employee.service.EmployeeService;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class EffectivePermissionsServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-08T10:00:00Z");
    private static final UUID EMPLOYEE_ID = UUID.randomUUID();
    private static final UUID OTHER_EMPLOYEE_ID = UUID.randomUUID();
    private static final UUID FINANCE_READ_ID = UUID.randomUUID();
    private static final UUID REPORT_READ_ID = UUID.randomUUID();
    private static final UUID ACCOUNTANT_ROLE_ID = UUID.randomUUID();

    @Mock
    private EffectivePermissionQuery effectivePermissionQuery;

    @Mock
    private EmployeeService employeeService;

    private EffectivePermissionsService service;

    @BeforeEach
    void setUp() {
        service = new EffectivePermissionsService(effectivePermissionQuery, employeeService,
                Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    void should_ListPermissionOnceWithAllSources_When_GrantedByRoleAndDirectly() {
        List<UUID> employees = List.of(EMPLOYEE_ID);
        when(effectivePermissionQuery.findGrants(employees, NOW)).thenReturn(List.of(
                roleGrant(EMPLOYEE_ID, REPORT_READ_ID, "REPORT_READ"),
                directGrant(EMPLOYEE_ID, REPORT_READ_ID, "REPORT_READ"),
                roleGrant(EMPLOYEE_ID, FINANCE_READ_ID, "FINANCE_READ")));

        List<EffectivePermission> permissions = service.calculate(employees, NOW).get(EMPLOYEE_ID);

        assertThat(permissions).extracting(EffectivePermission::name).containsExactly("FINANCE_READ", "REPORT_READ");
        assertThat(permissions.get(1).sources())
                .extracting(EffectivePermission.PermissionSource::source)
                .containsExactly(AssignmentType.ROLE, AssignmentType.DIRECT);
        assertThat(permissions.get(1).sources().getFirst().roleName()).isEqualTo("ACCOUNTANT");
    }

    @Test
    void should_GroupPermissionsByEmployee_When_CalculatingForSeveralEmployees() {
        List<UUID> employees = List.of(EMPLOYEE_ID, OTHER_EMPLOYEE_ID);
        when(effectivePermissionQuery.findGrants(employees, NOW)).thenReturn(List.of(
                directGrant(EMPLOYEE_ID, REPORT_READ_ID, "REPORT_READ"),
                directGrant(OTHER_EMPLOYEE_ID, FINANCE_READ_ID, "FINANCE_READ")));

        Map<UUID, List<EffectivePermission>> result = service.calculate(employees, NOW);

        assertThat(result.get(EMPLOYEE_ID)).extracting(EffectivePermission::name).containsExactly("REPORT_READ");
        assertThat(result.get(OTHER_EMPLOYEE_ID)).extracting(EffectivePermission::name).containsExactly("FINANCE_READ");
    }

    @Test
    void should_ReturnEmptyList_When_EmployeeHasNoEffectiveGrants() {
        when(effectivePermissionQuery.findGrants(List.of(EMPLOYEE_ID), NOW)).thenReturn(List.of());

        assertThat(service.forEmployee(EMPLOYEE_ID).permissions()).isEmpty();
    }

    private static PermissionGrant roleGrant(UUID employeeId, UUID permissionId, String name) {
        return new PermissionGrant(employeeId, permissionId, name, AssignmentType.ROLE, UUID.randomUUID(),
                ACCOUNTANT_ROLE_ID, "ACCOUNTANT", null);
    }

    private static PermissionGrant directGrant(UUID employeeId, UUID permissionId, String name) {
        return new PermissionGrant(employeeId, permissionId, name, AssignmentType.DIRECT, UUID.randomUUID(),
                null, null, null);
    }
}
