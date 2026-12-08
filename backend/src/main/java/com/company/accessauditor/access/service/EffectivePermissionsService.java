package com.company.accessauditor.access.service;

import com.company.accessauditor.access.dto.EffectivePermission;
import com.company.accessauditor.access.dto.EffectivePermission.PermissionSource;
import com.company.accessauditor.access.dto.EffectivePermissionsResponse;
import com.company.accessauditor.access.repository.EffectivePermissionQuery;
import com.company.accessauditor.access.repository.EffectivePermissionQuery.PermissionGrant;
import com.company.accessauditor.employee.service.EmployeeService;
import java.time.Clock;
import java.time.Instant;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The single source of truth for an employee's effective corporate permissions. Used by the
 * employee endpoints, the audit engine and reports.
 * <p>
 * A grant is effective when its assignment is ACTIVE, not revoked and not expired at the given
 * moment, and the role (for role grants) and the permission are ACTIVE.
 */
@Service
public class EffectivePermissionsService {

    private final EffectivePermissionQuery effectivePermissionQuery;
    private final EmployeeService employeeService;
    private final Clock clock;

    public EffectivePermissionsService(EffectivePermissionQuery effectivePermissionQuery,
                                       EmployeeService employeeService,
                                       Clock clock) {
        this.effectivePermissionQuery = effectivePermissionQuery;
        this.employeeService = employeeService;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public EffectivePermissionsResponse forEmployee(UUID employeeId) {
        employeeService.requireExists(employeeId);
        Instant now = clock.instant();
        List<EffectivePermission> permissions = calculate(List.of(employeeId), now)
                .getOrDefault(employeeId, List.of());
        return new EffectivePermissionsResponse(employeeId, now, permissions);
    }

    /**
     * Calculates effective permissions of many employees with one database query.
     *
     * @return permissions by employee id, sorted by permission name; employees without effective
     *         permissions are absent from the map
     */
    @Transactional(readOnly = true)
    public Map<UUID, List<EffectivePermission>> calculate(Collection<UUID> employeeIds, Instant moment) {
        Map<UUID, List<PermissionGrant>> grantsByEmployee = effectivePermissionQuery.findGrants(employeeIds, moment)
                .stream()
                .collect(Collectors.groupingBy(PermissionGrant::employeeId));
        Map<UUID, List<EffectivePermission>> result = new HashMap<>();
        grantsByEmployee.forEach((employeeId, grants) -> result.put(employeeId, mergeByPermission(grants)));
        return result;
    }

    private static List<EffectivePermission> mergeByPermission(List<PermissionGrant> grants) {
        Map<UUID, List<PermissionGrant>> grantsByPermission = grants.stream()
                .collect(Collectors.groupingBy(PermissionGrant::permissionId, LinkedHashMap::new, Collectors.toList()));
        return grantsByPermission.values().stream()
                .map(EffectivePermissionsService::toEffectivePermission)
                .sorted(Comparator.comparing(EffectivePermission::name))
                .toList();
    }

    private static EffectivePermission toEffectivePermission(List<PermissionGrant> grantsOfOnePermission) {
        PermissionGrant first = grantsOfOnePermission.getFirst();
        List<PermissionSource> sources = grantsOfOnePermission.stream()
                .map(grant -> new PermissionSource(
                        grant.source(), grant.assignmentId(), grant.roleId(), grant.roleName(), grant.expiresAt()))
                .sorted(Comparator.comparing(PermissionSource::source)
                        .thenComparing(source -> source.roleName() == null ? "" : source.roleName()))
                .toList();
        return new EffectivePermission(first.permissionId(), first.permissionName(), sources);
    }
}
