package com.company.accessauditor.access.repository;

import com.company.accessauditor.access.dto.AssignmentType;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * Reads the permission grants that are effective at a given moment for a set of employees, in a
 * single query over role-based and direct assignments.
 */
@Repository
public class EffectivePermissionQuery {

    private static final String SQL = """
            SELECT er.employee_id, p.id AS permission_id, p.name AS permission_name,
                   'ROLE' AS source, er.id AS assignment_id, br.id AS role_id, br.name AS role_name,
                   er.expires_at
            FROM employee_roles er
            JOIN business_roles br ON br.id = er.role_id AND br.status = 'ACTIVE'
            JOIN role_permissions rp ON rp.role_id = br.id
            JOIN permissions p ON p.id = rp.permission_id AND p.status = 'ACTIVE'
            WHERE er.employee_id IN (:employeeIds)
              AND er.status = 'ACTIVE'
              AND er.revoked_at IS NULL
              AND (er.expires_at IS NULL OR er.expires_at > :moment)
            UNION ALL
            SELECT ep.employee_id, p.id, p.name,
                   'DIRECT', ep.id, NULL, NULL,
                   ep.expires_at
            FROM employee_permissions ep
            JOIN permissions p ON p.id = ep.permission_id AND p.status = 'ACTIVE'
            WHERE ep.employee_id IN (:employeeIds)
              AND ep.status = 'ACTIVE'
              AND ep.revoked_at IS NULL
              AND (ep.expires_at IS NULL OR ep.expires_at > :moment)
            """;

    private final JdbcClient jdbcClient;

    public EffectivePermissionQuery(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    public List<PermissionGrant> findGrants(Collection<UUID> employeeIds, Instant moment) {
        if (employeeIds.isEmpty()) {
            return List.of();
        }
        return jdbcClient.sql(SQL)
                .param("employeeIds", employeeIds)
                .param("moment", Timestamp.from(moment))
                .query((resultSet, rowNumber) -> new PermissionGrant(
                        resultSet.getObject("employee_id", UUID.class),
                        resultSet.getObject("permission_id", UUID.class),
                        resultSet.getString("permission_name"),
                        AssignmentType.valueOf(resultSet.getString("source")),
                        resultSet.getObject("assignment_id", UUID.class),
                        resultSet.getObject("role_id", UUID.class),
                        resultSet.getString("role_name"),
                        toInstant(resultSet.getTimestamp("expires_at"))))
                .list();
    }

    private static Instant toInstant(Timestamp timestamp) {
        return timestamp == null ? null : timestamp.toInstant();
    }

    /**
     * One row of the query: a permission granted to an employee by one assignment.
     */
    public record PermissionGrant(
            UUID employeeId,
            UUID permissionId,
            String permissionName,
            AssignmentType source,
            UUID assignmentId,
            UUID roleId,
            String roleName,
            Instant expiresAt) {
    }
}
