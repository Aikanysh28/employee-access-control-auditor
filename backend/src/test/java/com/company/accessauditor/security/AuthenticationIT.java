package com.company.accessauditor.security;

import static com.company.accessauditor.support.ApiClient.id;
import static com.company.accessauditor.support.ApiClient.unique;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.company.accessauditor.support.ApiClient;
import com.company.accessauditor.support.IntegrationTest;
import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@IntegrationTest
class AuthenticationIT {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ApiClient api;

    private String adminToken;

    @BeforeEach
    void setUp() throws Exception {
        adminToken = api.adminToken();
    }

    @Test
    void should_ReturnBearerToken_When_CredentialsAreValid() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"%s"}
                                """.formatted(ApiClient.BOOTSTRAP_ADMIN_EMAIL, ApiClient.BOOTSTRAP_ADMIN_PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(3600))
                .andExpect(jsonPath("$.accessToken").isNotEmpty());
    }

    @Test
    void should_Return401_When_PasswordIsIncorrect() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"wrong-password"}
                                """.formatted(ApiClient.BOOTSTRAP_ADMIN_EMAIL)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void should_Return401_When_ProtectedEndpointCalledWithoutToken() throws Exception {
        mockMvc.perform(get("/api/v1/employees")).andExpect(status().isUnauthorized());
    }

    @Test
    void should_Return401_When_TokenIsInvalid() throws Exception {
        api.perform(get("/api/v1/employees"), "not-a-valid-token").andExpect(status().isUnauthorized());
    }

    @Test
    void should_CreateAuditorUser_When_AdminRequestsIt() throws Exception {
        String email = unique("auditor") + "@company.test";

        JsonNode auditor = api.createUser(adminToken, email, Set.of("AUDITOR"));

        assertThat(auditor.get("systemRoles")).extracting(JsonNode::asText).containsExactly("AUDITOR");
        assertThat(auditor.has("password")).isFalse();
        assertThat(auditor.has("passwordHash")).isFalse();
        assertThat(api.login(email, ApiClient.DEFAULT_PASSWORD)).isNotBlank();
    }

    @Test
    void should_Return403_When_ViewerCreatesEmployee() throws Exception {
        String viewerToken = newUserToken(Set.of("VIEWER"));
        JsonNode department = api.createDepartment(adminToken);

        api.perform(post("/api/v1/employees"), viewerToken,
                        api.employeeBody(id(department), "Accountant", unique("e") + "@company.test"))
                .andExpect(status().isForbidden());
    }

    @Test
    void should_Return401_When_InactiveUserLogsIn() throws Exception {
        String email = unique("inactive") + "@company.test";
        JsonNode user = api.createUser(adminToken, email, Set.of("VIEWER"));
        api.perform(patch("/api/v1/users/{id}/status", id(user)), adminToken, Map.of("status", "INACTIVE"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"%s"}
                                """.formatted(email, ApiClient.DEFAULT_PASSWORD)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void should_RejectLoginAndExistingToken_When_LinkedEmployeeIsInactive() throws Exception {
        String email = unique("linked") + "@company.test";
        JsonNode user = api.createUser(adminToken, email, Set.of("VIEWER"));
        JsonNode employee = api.createEmployee(adminToken, id(api.createDepartment(adminToken)), "Accountant");
        api.perform(post("/api/v1/employees/{id}/user", id(employee)), adminToken, Map.of("userId", id(user)))
                .andExpect(status().isOk());
        String issuedToken = api.login(email, ApiClient.DEFAULT_PASSWORD);

        api.perform(patch("/api/v1/employees/{id}/status", id(employee)), adminToken, Map.of("status", "INACTIVE"))
                .andExpect(status().isOk());

        api.perform(get("/api/v1/employees"), issuedToken).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"%s"}
                                """.formatted(email, ApiClient.DEFAULT_PASSWORD)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void should_NotChangeEmployeeLastLogin_When_LinkedUserLogsIn() throws Exception {
        String email = unique("login") + "@company.test";
        JsonNode user = api.createUser(adminToken, email, Set.of("VIEWER"));
        JsonNode employee = api.createEmployee(adminToken, id(api.createDepartment(adminToken)), "Accountant");
        UUID employeeId = id(employee);
        api.perform(post("/api/v1/employees/{id}/user", employeeId), adminToken, Map.of("userId", id(user)))
                .andExpect(status().isOk());
        Instant corporateLogin = Instant.now().minus(10, ChronoUnit.DAYS).truncatedTo(ChronoUnit.SECONDS);
        api.perform(patch("/api/v1/employees/{id}/last-login", employeeId), adminToken,
                Map.of("lastLoginAt", corporateLogin.toString())).andExpect(status().isOk());

        api.login(email, ApiClient.DEFAULT_PASSWORD);

        JsonNode reloaded = api.read(api.perform(get("/api/v1/employees/{id}", employeeId), adminToken));
        assertThat(Instant.parse(reloaded.get("lastLoginAt").asText())).isEqualTo(corporateLogin);
    }

    @Test
    void should_ApplyCurrentRoles_When_RolesChangeAfterTokenWasIssued() throws Exception {
        String email = unique("promoted") + "@company.test";
        JsonNode user = api.createUser(adminToken, email, Set.of("VIEWER"));
        String token = api.login(email, ApiClient.DEFAULT_PASSWORD);
        api.perform(get("/api/v1/departments"), token).andExpect(status().isForbidden());

        api.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .put("/api/v1/users/{id}/system-roles", id(user)), adminToken,
                Map.of("systemRoles", Set.of("AUDITOR"))).andExpect(status().isOk());

        api.perform(get("/api/v1/departments"), token).andExpect(status().isOk());
    }

    private String newUserToken(Set<String> roles) throws Exception {
        String email = unique("user") + "@company.test";
        api.createUser(adminToken, email, roles);
        return api.login(email, ApiClient.DEFAULT_PASSWORD);
    }
}
