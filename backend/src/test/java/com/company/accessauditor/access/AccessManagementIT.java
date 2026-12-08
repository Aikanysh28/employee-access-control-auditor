package com.company.accessauditor.access;

import static com.company.accessauditor.support.ApiClient.id;
import static com.company.accessauditor.support.ApiClient.unique;
import static com.company.accessauditor.support.ApiClient.uniqueCode;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.company.accessauditor.support.ApiClient;
import com.company.accessauditor.support.IntegrationTest;
import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.StreamSupport;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;

@IntegrationTest
class AccessManagementIT {

    @Autowired
    private ApiClient api;

    @Autowired
    private JdbcClient jdbcClient;

    private String adminToken;
    private UUID departmentId;

    @BeforeEach
    void setUp() throws Exception {
        adminToken = api.adminToken();
        departmentId = id(api.createDepartment(adminToken));
    }

    @Test
    void should_Return201_When_EmployeeEmailIsUnique() throws Exception {
        api.perform(post("/api/v1/employees"), adminToken,
                        api.employeeBody(departmentId, "Accountant", unique("new") + "@company.test"))
                .andExpect(status().isCreated());
    }

    @Test
    void should_Return409_When_EmployeeEmailAlreadyExists() throws Exception {
        String email = unique("dup") + "@company.test";
        api.readCreated(api.perform(post("/api/v1/employees"), adminToken,
                api.employeeBody(departmentId, "Accountant", email)));

        api.perform(post("/api/v1/employees"), adminToken,
                        api.employeeBody(departmentId, "Accountant", email.toUpperCase()))
                .andExpect(status().isConflict());
    }

    @Test
    void should_Return404_When_AssignedRoleDoesNotExist() throws Exception {
        UUID employeeId = id(api.createEmployee(adminToken, departmentId, "Accountant"));

        api.perform(post("/api/v1/employees/{id}/roles", employeeId), adminToken, Map.of("roleId", UUID.randomUUID()))
                .andExpect(status().isNotFound());
    }

    @Test
    void should_Return409_When_RoleIsAlreadyActivelyAssigned() throws Exception {
        UUID employeeId = id(api.createEmployee(adminToken, departmentId, "Accountant"));
        UUID roleId = id(api.createRole(adminToken, uniqueCode("ROLE")));
        api.perform(post("/api/v1/employees/{id}/roles", employeeId), adminToken, Map.of("roleId", roleId))
                .andExpect(status().isCreated());

        api.perform(post("/api/v1/employees/{id}/roles", employeeId), adminToken, Map.of("roleId", roleId))
                .andExpect(status().isConflict());
    }

    @Test
    void should_CombineRoleAndDirectPermissionsOnce_When_CalculatingEffectivePermissions() throws Exception {
        UUID employeeId = id(api.createEmployee(adminToken, departmentId, "Accountant"));
        JsonNode financeRead = api.createPermission(adminToken, uniqueCode("FINANCE_READ"));
        JsonNode reportRead = api.createPermission(adminToken, uniqueCode("REPORT_READ"));
        UUID roleId = id(api.createRole(adminToken, uniqueCode("ACCOUNTANT"), id(financeRead), id(reportRead)));
        api.perform(post("/api/v1/employees/{id}/roles", employeeId), adminToken, Map.of("roleId", roleId))
                .andExpect(status().isCreated());
        api.perform(post("/api/v1/employees/{id}/permissions", employeeId), adminToken,
                Map.of("permissionId", id(reportRead))).andExpect(status().isCreated());

        JsonNode permissions = effectivePermissions(employeeId);

        assertThat(names(permissions)).containsExactlyInAnyOrder(
                financeRead.get("name").asText(), reportRead.get("name").asText());
        JsonNode report = find(permissions, reportRead.get("name").asText());
        assertThat(report.get("sources")).extracting(source -> source.get("source").asText())
                .containsExactly("ROLE", "DIRECT");
    }

    @Test
    void should_ExcludeRevokedAssignment_When_CalculatingEffectivePermissions() throws Exception {
        UUID employeeId = id(api.createEmployee(adminToken, departmentId, "Accountant"));
        JsonNode permission = api.createPermission(adminToken, uniqueCode("USER_DELETE"));
        api.perform(post("/api/v1/employees/{id}/permissions", employeeId), adminToken,
                Map.of("permissionId", id(permission))).andExpect(status().isCreated());

        api.perform(delete("/api/v1/employees/{id}/permissions/{permissionId}", employeeId, id(permission)), adminToken)
                .andExpect(status().isNoContent());

        assertThat(names(effectivePermissions(employeeId))).isEmpty();
        JsonNode history = api.read(api.perform(get("/api/v1/employees/{id}/assignments", employeeId), adminToken));
        assertThat(history.get(0).get("status").asText()).isEqualTo("REVOKED");
    }

    @Test
    void should_ExcludeExpiredAssignment_When_CalculatingEffectivePermissions() throws Exception {
        UUID employeeId = id(api.createEmployee(adminToken, departmentId, "Accountant"));
        JsonNode permission = api.createPermission(adminToken, uniqueCode("TEMP_ACCESS"));
        JsonNode assignment = api.readCreated(api.perform(post("/api/v1/employees/{id}/permissions", employeeId),
                adminToken, Map.of("permissionId", id(permission),
                        "expiresAt", Instant.now().plus(1, ChronoUnit.DAYS).toString())));
        moveAssignmentIntoPast(id(assignment));

        assertThat(names(effectivePermissions(employeeId))).isEmpty();
    }

    @Test
    void should_ExpireOldAssignmentAndCreateNew_When_ReassigningAfterExpiry() throws Exception {
        UUID employeeId = id(api.createEmployee(adminToken, departmentId, "Accountant"));
        JsonNode permission = api.createPermission(adminToken, uniqueCode("TEMP_ACCESS"));
        JsonNode first = api.readCreated(api.perform(post("/api/v1/employees/{id}/permissions", employeeId),
                adminToken, Map.of("permissionId", id(permission),
                        "expiresAt", Instant.now().plus(1, ChronoUnit.DAYS).toString())));
        moveAssignmentIntoPast(id(first));

        api.perform(post("/api/v1/employees/{id}/permissions", employeeId), adminToken,
                Map.of("permissionId", id(permission))).andExpect(status().isCreated());

        JsonNode history = api.read(api.perform(get("/api/v1/employees/{id}/assignments", employeeId), adminToken));
        assertThat(history).extracting(entry -> entry.get("status").asText())
                .containsExactlyInAnyOrder("ACTIVE", "EXPIRED");
        assertThat(names(effectivePermissions(employeeId))).containsExactly(permission.get("name").asText());
    }

    @Test
    void should_ExcludeInactiveRolePermissions_When_CalculatingEffectivePermissions() throws Exception {
        UUID employeeId = id(api.createEmployee(adminToken, departmentId, "Developer"));
        JsonNode permission = api.createPermission(adminToken, uniqueCode("CODE_PUSH"));
        UUID roleId = id(api.createRole(adminToken, uniqueCode("DEVELOPER"), id(permission)));
        api.perform(post("/api/v1/employees/{id}/roles", employeeId), adminToken, Map.of("roleId", roleId))
                .andExpect(status().isCreated());

        api.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .patch("/api/v1/roles/{id}/status", roleId), adminToken, Map.of("status", "INACTIVE"))
                .andExpect(status().isOk());

        assertThat(names(effectivePermissions(employeeId))).isEmpty();
    }

    @Test
    void should_RecordAuditLog_When_RoleIsAssigned() throws Exception {
        UUID employeeId = id(api.createEmployee(adminToken, departmentId, "Accountant"));
        UUID roleId = id(api.createRole(adminToken, uniqueCode("ROLE")));

        api.perform(post("/api/v1/employees/{id}/roles", employeeId), adminToken, Map.of("roleId", roleId))
                .andExpect(status().isCreated());

        JsonNode logs = api.read(api.perform(get("/api/v1/employees/{id}/audit-logs", employeeId), adminToken));
        assertThat(logs.get("content")).extracting(entry -> entry.get("action").asText())
                .contains("EMPLOYEE_CREATED", "ROLE_ASSIGNED");
    }

    @Test
    void should_RejectAuditLogModification_When_UpdatedDirectlyInDatabase() {
        org.assertj.core.api.Assertions.assertThatThrownBy(() ->
                        jdbcClient.sql("UPDATE audit_logs SET action = 'TAMPERED'").update())
                .hasMessageContaining("append-only");
    }

    private void moveAssignmentIntoPast(UUID assignmentId) {
        Instant assignedAt = Instant.now().minus(10, ChronoUnit.DAYS);
        Instant expiredAt = Instant.now().minus(1, ChronoUnit.DAYS);
        jdbcClient.sql("UPDATE employee_permissions SET assigned_at = ?, expires_at = ? WHERE id = ?")
                .params(java.sql.Timestamp.from(assignedAt), java.sql.Timestamp.from(expiredAt), assignmentId)
                .update();
    }

    private JsonNode effectivePermissions(UUID employeeId) throws Exception {
        return api.read(api.perform(get("/api/v1/employees/{id}/effective-permissions", employeeId), adminToken)
                .andExpect(status().isOk())).get("permissions");
    }

    private static List<String> names(JsonNode permissions) {
        return StreamSupport.stream(permissions.spliterator(), false).map(node -> node.get("name").asText()).toList();
    }

    private static JsonNode find(JsonNode permissions, String name) {
        return StreamSupport.stream(permissions.spliterator(), false)
                .filter(node -> node.get("name").asText().equals(name))
                .findFirst().orElseThrow();
    }
}
