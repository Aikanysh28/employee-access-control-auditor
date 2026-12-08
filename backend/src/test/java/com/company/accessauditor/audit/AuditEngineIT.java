package com.company.accessauditor.audit;

import static com.company.accessauditor.support.ApiClient.id;
import static com.company.accessauditor.support.ApiClient.unique;
import static com.company.accessauditor.support.ApiClient.uniqueCode;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.company.accessauditor.support.ApiClient;
import com.company.accessauditor.support.IntegrationTest;
import com.fasterxml.jackson.databind.JsonNode;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;

/**
 * The mandatory audit scenarios of the specification, run through the public API against
 * PostgreSQL. Every test uses its own employees, so findings for other test data do not matter.
 */
@IntegrationTest
class AuditEngineIT {

    private static final Duration AUDIT_TIMEOUT = Duration.ofSeconds(30);
    private static final String EXCESSIVE = "EXCESSIVE_PRIVILEGES";

    @Autowired
    private ApiClient api;

    @Autowired
    private JdbcClient jdbcClient;

    private String adminToken;

    @BeforeEach
    void setUp() throws Exception {
        adminToken = api.adminToken();
    }

    @Test
    void should_CreateViolation_When_AuditDetectsExcessivePrivileges() throws Exception {
        Fixture fixture = employeeWithExtraPermission();

        JsonNode run = runAudit();

        List<JsonNode> violations = violations(fixture.employeeId(), EXCESSIVE);
        assertThat(violations).hasSize(1);
        JsonNode violation = violations.getFirst();
        assertThat(violation.get("status").asText()).isEqualTo("OPEN");
        assertThat(violation.get("severity").asText()).isEqualTo("HIGH");
        assertThat(violation.get("auditRunId").asText()).isEqualTo(run.get("id").asText());
        assertThat(violation.get("description").asText()).contains(fixture.extraPermissionName());
    }

    @Test
    void should_NotDuplicateActiveViolation_When_AuditRunsTwice() throws Exception {
        Fixture fixture = employeeWithExtraPermission();
        JsonNode first = runAudit();

        JsonNode second = runAudit();

        List<JsonNode> violations = violations(fixture.employeeId(), EXCESSIVE);
        assertThat(violations).hasSize(1);
        assertThat(violations.getFirst().get("auditRunId").asText()).isEqualTo(first.get("id").asText());
        assertThat(violations.getFirst().get("lastAuditRunId").asText()).isEqualTo(second.get("id").asText());
    }

    @Test
    void should_ReportNoPolicyConfigured_When_JobTitleAndDepartmentPoliciesAreMissing() throws Exception {
        UUID departmentId = id(api.createDepartment(adminToken));
        String jobTitle = unique("Unmapped Title");
        UUID employeeId = id(api.createEmployee(adminToken, departmentId, jobTitle));
        UUID permissionId = id(api.createPermission(adminToken, uniqueCode("REPORT_READ")));
        assignPermission(employeeId, permissionId);
        JsonNode withoutPolicies = runAudit();

        createJobTitlePolicy(jobTitle, permissionId);
        createDepartmentPolicy(departmentId, permissionId);
        JsonNode withPolicies = runAudit();

        assertThat(withoutPolicies.get("employeesWithoutJobTitlePolicy").asInt())
                .isEqualTo(withPolicies.get("employeesWithoutJobTitlePolicy").asInt() + 1);
        assertThat(withoutPolicies.get("employeesWithoutDepartmentPolicy").asInt())
                .isEqualTo(withPolicies.get("employeesWithoutDepartmentPolicy").asInt() + 1);
        assertThat(violations(employeeId, EXCESSIVE)).isEmpty();
        assertThat(violations(employeeId, "UNAUTHORIZED_DEPARTMENT_ACCESS")).isEmpty();
    }

    @Test
    void should_CreateSodViolation_When_EmployeeHasConflictingPermissions() throws Exception {
        UUID employeeId = id(api.createEmployee(adminToken, id(api.createDepartment(adminToken)), unique("Clerk")));
        UUID create = id(api.createPermission(adminToken, uniqueCode("PAYMENT_CREATE")));
        UUID approve = id(api.createPermission(adminToken, uniqueCode("PAYMENT_APPROVE")));
        UUID roleId = id(api.createRole(adminToken, uniqueCode("PAYMENTS"), create));
        api.perform(post("/api/v1/employees/{id}/roles", employeeId), adminToken, Map.of("roleId", roleId))
                .andExpect(status().isCreated());
        assignPermission(employeeId, approve);
        UUID ruleId = id(api.readCreated(api.perform(post("/api/v1/sod-rules"), adminToken, Map.of(
                "name", uniqueCode("PAYMENT_CONFLICT"),
                "severity", "CRITICAL",
                "conflictingPermissionIds", List.of(create, approve)))));

        runAudit();

        List<JsonNode> violations = violations(employeeId, "SOD_CONFLICT");
        assertThat(violations).hasSize(1);
        assertThat(violations.getFirst().get("severity").asText()).isEqualTo("CRITICAL");
        assertThat(violations.getFirst().get("ruleId").asText()).isEqualTo("SOD:" + ruleId);
    }

    @Test
    void should_CreateViolation_When_PermissionIsOutsideDepartmentPolicy() throws Exception {
        UUID departmentId = id(api.createDepartment(adminToken));
        UUID employeeId = id(api.createEmployee(adminToken, departmentId, unique("Analyst")));
        assignPermission(employeeId, id(api.createPermission(adminToken, uniqueCode("HR_READ"))));
        createDepartmentPolicy(departmentId, null);

        runAudit();

        assertThat(violations(employeeId, "UNAUTHORIZED_DEPARTMENT_ACCESS")).hasSize(1);
    }

    @Test
    void should_CreateViolation_When_AssignmentExpiredButIsStillActive() throws Exception {
        UUID employeeId = id(api.createEmployee(adminToken, id(api.createDepartment(adminToken)), unique("Clerk")));
        UUID permissionId = id(api.createPermission(adminToken, uniqueCode("TEMP_ACCESS")));
        assignPermission(employeeId, permissionId);
        Instant past = Instant.now().minus(2, ChronoUnit.DAYS);
        jdbcClient.sql("""
                        UPDATE employee_permissions SET assigned_at = :assignedAt, expires_at = :expiresAt
                        WHERE employee_id = :employeeId AND permission_id = :permissionId
                        """)
                .param("assignedAt", Timestamp.from(past.minus(1, ChronoUnit.DAYS)))
                .param("expiresAt", Timestamp.from(past))
                .param("employeeId", employeeId)
                .param("permissionId", permissionId)
                .update();

        runAudit();

        List<JsonNode> violations = violations(employeeId, "EXPIRED_ACCESS");
        assertThat(violations).hasSize(1);
        assertThat(violations.getFirst().get("severity").asText()).isEqualTo("MEDIUM");
    }

    @Test
    void should_CreateInactiveAccountViolation_When_LastLoginIsOlderThanThreshold() throws Exception {
        UUID departmentId = id(api.createDepartment(adminToken));
        UUID inactive = id(api.createEmployee(adminToken, departmentId, unique("Clerk")));
        UUID active = id(api.createEmployee(adminToken, departmentId, unique("Clerk")));
        updateLastLogin(inactive, Instant.now().minus(200, ChronoUnit.DAYS));
        updateLastLogin(active, Instant.now().minus(1, ChronoUnit.DAYS));

        runAudit();

        List<JsonNode> violations = violations(inactive, "INACTIVE_ACCOUNT");
        assertThat(violations).hasSize(1);
        assertThat(violations.getFirst().get("ruleId").asText()).isEqualTo("INACTIVE_ACCOUNT");
        assertThat(violations(active, "INACTIVE_ACCOUNT")).isEmpty();
    }

    @Test
    void should_NotCreateDuplicate_When_FalsePositiveIssueRepeats() throws Exception {
        Fixture fixture = employeeWithExtraPermission();
        runAudit();
        UUID violationId = id(violations(fixture.employeeId(), EXCESSIVE).getFirst());
        changeStatus(violationId, "FALSE_POSITIVE");

        runAudit();

        List<JsonNode> violations = violations(fixture.employeeId(), EXCESSIVE);
        assertThat(violations).hasSize(1);
        assertThat(violations.getFirst().get("status").asText()).isEqualTo("FALSE_POSITIVE");
        assertThat(violations.getFirst().get("conditionClearedAt").isNull()).isTrue();
    }

    @Test
    void should_AllowNewViolation_When_FalsePositiveCauseChanges() throws Exception {
        Fixture fixture = employeeWithExtraPermission();
        runAudit();
        UUID falsePositiveId = id(violations(fixture.employeeId(), EXCESSIVE).getFirst());
        changeStatus(falsePositiveId, "FALSE_POSITIVE");
        api.perform(delete("/api/v1/employees/{id}/permissions/{permissionId}",
                        fixture.employeeId(), fixture.extraPermissionId()), adminToken)
                .andExpect(status().isNoContent());
        runAudit();
        assertThat(violation(falsePositiveId).get("conditionClearedAt").isNull()).isFalse();

        assignPermission(fixture.employeeId(), fixture.extraPermissionId());
        runAudit();

        List<JsonNode> violations = violations(fixture.employeeId(), EXCESSIVE);
        assertThat(violations).extracting(node -> node.get("status").asText())
                .containsExactlyInAnyOrder("FALSE_POSITIVE", "OPEN");
    }

    @Test
    void should_CreateNewViolation_When_ResolvedIssueReappears() throws Exception {
        Fixture fixture = employeeWithExtraPermission();
        runAudit();
        UUID resolvedId = id(violations(fixture.employeeId(), EXCESSIVE).getFirst());
        changeStatus(resolvedId, "RESOLVED");

        runAudit();

        List<JsonNode> violations = violations(fixture.employeeId(), EXCESSIVE);
        assertThat(violations).extracting(node -> node.get("status").asText())
                .containsExactlyInAnyOrder("RESOLVED", "OPEN");
    }

    @Test
    void should_Return409_When_AuditIsAlreadyRunning() throws Exception {
        UUID runningId = UUID.randomUUID();
        jdbcClient.sql("""
                        INSERT INTO audit_runs (id, status, trigger_type, started_at)
                        VALUES (:id, 'RUNNING', 'MANUAL', now())
                        """)
                .param("id", runningId)
                .update();
        try {
            api.perform(post("/api/v1/audits"), adminToken).andExpect(status().isConflict());
        } finally {
            jdbcClient.sql("UPDATE audit_runs SET status = 'FAILED', completed_at = now() WHERE id = :id")
                    .param("id", runningId)
                    .update();
        }
    }

    @Test
    void should_Return403_When_ViewerStartsAudit() throws Exception {
        String email = unique("viewer") + "@company.test";
        api.createUser(adminToken, email, java.util.Set.of("VIEWER"));
        String viewerToken = api.login(email, ApiClient.DEFAULT_PASSWORD);

        api.perform(post("/api/v1/audits"), viewerToken).andExpect(status().isForbidden());
        api.perform(get("/api/v1/audits"), viewerToken).andExpect(status().isOk());
        api.perform(get("/api/v1/violations"), viewerToken).andExpect(status().isOk());
    }

    @Test
    void should_TrackStatusHistoryAndComments_When_ViolationIsReviewed() throws Exception {
        Fixture fixture = employeeWithExtraPermission();
        runAudit();
        UUID violationId = id(violations(fixture.employeeId(), EXCESSIVE).getFirst());

        api.perform(patch("/api/v1/violations/{id}/status", violationId), adminToken,
                        Map.of("status", "IN_PROGRESS", "comment", "Checking with the manager"))
                .andExpect(status().isOk());
        api.readCreated(api.perform(post("/api/v1/violations/{id}/comments", violationId), adminToken,
                Map.of("text", "Manager confirmed the access is not needed")));
        JsonNode resolved = changeStatus(violationId, "RESOLVED");

        assertThat(resolved.get("resolvedAt").isNull()).isFalse();
        assertThat(resolved.get("resolvedBy").isNull()).isFalse();
        JsonNode history = api.read(api.perform(get("/api/v1/violations/{id}/history", violationId), adminToken));
        assertThat(history).extracting(node -> node.get("newStatus").asText())
                .containsExactly("OPEN", "IN_PROGRESS", "RESOLVED");
        JsonNode comments = api.read(api.perform(get("/api/v1/violations/{id}/comments", violationId), adminToken));
        assertThat(comments).hasSize(2);
        api.perform(patch("/api/v1/violations/{id}/status", violationId), adminToken, Map.of("status", "OPEN"))
                .andExpect(status().isUnprocessableEntity());
    }

    private Fixture employeeWithExtraPermission() throws Exception {
        String jobTitle = unique("Accountant");
        UUID employeeId = id(api.createEmployee(adminToken, id(api.createDepartment(adminToken)), jobTitle));
        UUID allowed = id(api.createPermission(adminToken, uniqueCode("FINANCE_READ")));
        String extraName = uniqueCode("PAYROLL_EDIT");
        UUID extra = id(api.createPermission(adminToken, extraName));
        createJobTitlePolicy(jobTitle, allowed);
        assignPermission(employeeId, allowed);
        assignPermission(employeeId, extra);
        return new Fixture(employeeId, extra, extraName);
    }

    private void createJobTitlePolicy(String jobTitle, UUID permissionId) throws Exception {
        api.readCreated(api.perform(post("/api/v1/access-policies"), adminToken, Map.of(
                "name", unique("policy"),
                "policyType", "JOB_TITLE",
                "jobTitle", jobTitle,
                "allowedPermissionIds", List.of(permissionId))));
    }

    private void createDepartmentPolicy(UUID departmentId, UUID permissionId) throws Exception {
        api.readCreated(api.perform(post("/api/v1/access-policies"), adminToken, Map.of(
                "name", unique("policy"),
                "policyType", "DEPARTMENT",
                "departmentId", departmentId,
                "allowedPermissionIds", permissionId == null ? List.of() : List.of(permissionId))));
    }

    private void assignPermission(UUID employeeId, UUID permissionId) throws Exception {
        api.perform(post("/api/v1/employees/{id}/permissions", employeeId), adminToken,
                        Map.of("permissionId", permissionId))
                .andExpect(status().isCreated());
    }

    private void updateLastLogin(UUID employeeId, Instant lastLoginAt) throws Exception {
        api.perform(patch("/api/v1/employees/{id}/last-login", employeeId), adminToken,
                        Map.of("lastLoginAt", lastLoginAt.toString()))
                .andExpect(status().isOk());
    }

    private JsonNode changeStatus(UUID violationId, String newStatus) throws Exception {
        return api.read(api.perform(patch("/api/v1/violations/{id}/status", violationId), adminToken,
                        Map.of("status", newStatus))
                .andExpect(status().isOk()));
    }

    /**
     * Starts an audit and waits until it is no longer RUNNING.
     */
    private JsonNode runAudit() throws Exception {
        JsonNode started = api.read(api.perform(post("/api/v1/audits"), adminToken)
                .andExpect(status().isAccepted()));
        assertThat(started.get("status").asText()).isEqualTo("RUNNING");
        String auditId = started.get("auditId").asText();
        JsonNode[] finished = new JsonNode[1];
        await().atMost(AUDIT_TIMEOUT).until(() -> {
            finished[0] = api.read(api.perform(get("/api/v1/audits/{id}", auditId), adminToken));
            return !"RUNNING".equals(finished[0].get("status").asText());
        });
        assertThat(finished[0].get("status").asText()).isEqualTo("COMPLETED");
        return finished[0];
    }

    private List<JsonNode> violations(UUID employeeId, String violationType) throws Exception {
        JsonNode page = api.read(api.perform(get("/api/v1/violations")
                .param("employeeId", employeeId.toString())
                .param("violationType", violationType)
                .param("size", "100"), adminToken));
        List<JsonNode> content = new ArrayList<>();
        page.get("content").forEach(content::add);
        return content;
    }

    private JsonNode violation(UUID violationId) throws Exception {
        return api.read(api.perform(get("/api/v1/violations/{id}", violationId), adminToken));
    }

    private record Fixture(UUID employeeId, UUID extraPermissionId, String extraPermissionName) {
    }
}
