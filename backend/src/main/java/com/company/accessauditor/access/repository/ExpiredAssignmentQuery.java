package com.company.accessauditor.access.repository;

import com.company.accessauditor.access.dto.AssignmentType;
import com.company.accessauditor.access.dto.ExpiredAssignment;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * Finds role and direct assignments that are still marked ACTIVE although they expired at the given
 * moment, for a set of employees in a single query.
 */
@Repository
public class ExpiredAssignmentQuery {

    private static final String SQL = """
            SELECT er.employee_id, 'ROLE' AS type, er.id AS assignment_id,
                   br.id AS target_id, br.name AS target_name, er.expires_at
            FROM employee_roles er
            JOIN business_roles br ON br.id = er.role_id
            WHERE er.employee_id IN (:employeeIds)
              AND er.status = 'ACTIVE'
              AND er.expires_at <= :moment
            UNION ALL
            SELECT ep.employee_id, 'DIRECT', ep.id,
                   p.id, p.name, ep.expires_at
            FROM employee_permissions ep
            JOIN permissions p ON p.id = ep.permission_id
            WHERE ep.employee_id IN (:employeeIds)
              AND ep.status = 'ACTIVE'
              AND ep.expires_at <= :moment
            """;

    private final JdbcClient jdbcClient;

    public ExpiredAssignmentQuery(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    public List<ExpiredAssignment> find(Collection<UUID> employeeIds, Instant moment) {
        if (employeeIds.isEmpty()) {
            return List.of();
        }
        return jdbcClient.sql(SQL)
                .param("employeeIds", employeeIds)
                .param("moment", Timestamp.from(moment))
                .query((resultSet, rowNumber) -> new ExpiredAssignment(
                        resultSet.getObject("employee_id", UUID.class),
                        AssignmentType.valueOf(resultSet.getString("type")),
                        resultSet.getObject("assignment_id", UUID.class),
                        resultSet.getObject("target_id", UUID.class),
                        resultSet.getString("target_name"),
                        resultSet.getTimestamp("expires_at").toInstant()))
                .list();
    }
}
