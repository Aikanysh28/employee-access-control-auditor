package com.company.accessauditor.policy;

import static com.company.accessauditor.support.ApiClient.id;
import static com.company.accessauditor.support.ApiClient.unique;
import static com.company.accessauditor.support.ApiClient.uniqueCode;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.company.accessauditor.support.ApiClient;
import com.company.accessauditor.support.IntegrationTest;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

@IntegrationTest
class PolicyManagementIT {

    @Autowired
    private ApiClient api;

    private String adminToken;

    @BeforeEach
    void setUp() throws Exception {
        adminToken = api.adminToken();
    }

    @Test
    void should_CreateJobTitlePolicy_When_RequestIsValid() throws Exception {
        UUID permissionId = id(api.createPermission(adminToken, uniqueCode("FINANCE_READ")));
        String jobTitle = unique("Accountant");

        api.perform(post("/api/v1/access-policies"), adminToken, jobTitlePolicy(jobTitle, permissionId))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.policyType").value("JOB_TITLE"))
                .andExpect(jsonPath("$.jobTitle").value(jobTitle))
                .andExpect(jsonPath("$.allowedPermissions.length()").value(1));
    }

    @Test
    void should_Return409_When_SecondActivePolicyTargetsSameJobTitleInAnotherCase() throws Exception {
        UUID permissionId = id(api.createPermission(adminToken, uniqueCode("FINANCE_READ")));
        String jobTitle = unique("Accountant");
        api.readCreated(api.perform(post("/api/v1/access-policies"), adminToken, jobTitlePolicy(jobTitle, permissionId)));

        api.perform(post("/api/v1/access-policies"), adminToken,
                        jobTitlePolicy(jobTitle.toUpperCase(), permissionId))
                .andExpect(status().isConflict());
    }

    @Test
    void should_Return400_When_DepartmentPolicyHasNoDepartment() throws Exception {
        Map<String, Object> body = new HashMap<>();
        body.put("name", unique("policy"));
        body.put("policyType", "DEPARTMENT");
        body.put("jobTitle", "Accountant");
        body.put("allowedPermissionIds", List.of());

        api.perform(post("/api/v1/access-policies"), adminToken, body)
                .andExpect(status().isBadRequest());
    }

    @Test
    void should_Return403_When_AuditorCreatesPolicy() throws Exception {
        String email = unique("auditor") + "@company.test";
        api.createUser(adminToken, email, Set.of("AUDITOR"));
        String auditorToken = api.login(email, ApiClient.DEFAULT_PASSWORD);

        api.perform(post("/api/v1/access-policies"), auditorToken, jobTitlePolicy(unique("Clerk"), null))
                .andExpect(status().isForbidden());
        api.perform(get("/api/v1/access-policies"), auditorToken).andExpect(status().isOk());
    }

    @Test
    void should_Return400_When_SodRuleHasSinglePermission() throws Exception {
        UUID permissionId = id(api.createPermission(adminToken, uniqueCode("PAYMENT_CREATE")));

        api.perform(post("/api/v1/sod-rules"), adminToken, Map.of(
                        "name", unique("rule"),
                        "severity", "CRITICAL",
                        "conflictingPermissionIds", List.of(permissionId)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void should_CreateSodRule_When_TwoPermissionsConflict() throws Exception {
        UUID create = id(api.createPermission(adminToken, uniqueCode("PAYMENT_CREATE")));
        UUID approve = id(api.createPermission(adminToken, uniqueCode("PAYMENT_APPROVE")));

        api.perform(post("/api/v1/sod-rules"), adminToken, Map.of(
                        "name", unique("PAYMENT_CONFLICT"),
                        "description", "Employee cannot create and approve payments",
                        "severity", "CRITICAL",
                        "conflictingPermissionIds", List.of(create, approve)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.conflictingPermissions.length()").value(2))
                .andExpect(jsonPath("$.severity").value("CRITICAL"));
    }

    private static Map<String, Object> jobTitlePolicy(String jobTitle, UUID permissionId) {
        return Map.of(
                "name", unique("policy"),
                "policyType", "JOB_TITLE",
                "jobTitle", jobTitle,
                "allowedPermissionIds", permissionId == null ? List.of() : List.of(permissionId));
    }
}
