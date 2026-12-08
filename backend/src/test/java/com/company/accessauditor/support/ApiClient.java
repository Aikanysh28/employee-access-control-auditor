package com.company.accessauditor.support;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDate;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

/**
 * Small helper for integration tests: logs in and creates test data through the public API, so
 * the data goes through the same validation and audit logging as in production.
 */
@TestComponent
public class ApiClient {

    public static final String BOOTSTRAP_ADMIN_EMAIL = "bootstrap-admin@test.local";
    public static final String BOOTSTRAP_ADMIN_PASSWORD = "Bootstrap-Admin-Password-1";
    public static final String DEFAULT_PASSWORD = "Test-Password-123";

    private final MockMvc mockMvc;
    private final ObjectMapper objectMapper;

    public ApiClient(MockMvc mockMvc, ObjectMapper objectMapper) {
        this.mockMvc = mockMvc;
        this.objectMapper = objectMapper;
    }

    public static String unique(String prefix) {
        return prefix + "-" + UUID.randomUUID().toString().substring(0, 8);
    }

    public static String uniqueCode(String prefix) {
        return prefix + "_" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    public String adminToken() throws Exception {
        return login(BOOTSTRAP_ADMIN_EMAIL, BOOTSTRAP_ADMIN_PASSWORD);
    }

    public String login(String email, String password) throws Exception {
        String body = mockMvc.perform(json(post("/api/v1/auth/login"), Map.of("email", email, "password", password)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body).get("accessToken").asText();
    }

    public ResultActions perform(MockHttpServletRequestBuilder request, String token, Object body) throws Exception {
        MockHttpServletRequestBuilder builder = request.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
        return mockMvc.perform(body == null ? builder : json(builder, body));
    }

    public ResultActions perform(MockHttpServletRequestBuilder request, String token) throws Exception {
        return perform(request, token, null);
    }

    public JsonNode createUser(String adminToken, String email, Set<String> systemRoles) throws Exception {
        return readCreated(perform(post("/api/v1/users"), adminToken,
                Map.of("email", email, "password", DEFAULT_PASSWORD, "systemRoles", systemRoles)));
    }

    public JsonNode createDepartment(String adminToken) throws Exception {
        return readCreated(perform(post("/api/v1/departments"), adminToken, Map.of("name", unique("Department"))));
    }

    public JsonNode createEmployee(String adminToken, UUID departmentId, String jobTitle) throws Exception {
        return readCreated(perform(post("/api/v1/employees"), adminToken, employeeBody(departmentId, jobTitle,
                unique("employee") + "@company.test")));
    }

    public Map<String, Object> employeeBody(UUID departmentId, String jobTitle, String email) {
        return Map.of(
                "employeeNumber", unique("E"),
                "firstName", "Test",
                "lastName", "Employee",
                "email", email,
                "departmentId", departmentId,
                "jobTitle", jobTitle,
                "hiredAt", LocalDate.of(2024, 1, 15).toString());
    }

    public JsonNode createPermission(String adminToken, String name) throws Exception {
        return readCreated(perform(post("/api/v1/permissions"), adminToken,
                Map.of("name", name, "resource", "TEST", "action", "ACT")));
    }

    public JsonNode createRole(String adminToken, String name, UUID... permissionIds) throws Exception {
        JsonNode role = readCreated(perform(post("/api/v1/roles"), adminToken, Map.of("name", name)));
        for (UUID permissionId : permissionIds) {
            perform(post("/api/v1/roles/{id}/permissions/{permissionId}", id(role), permissionId), adminToken)
                    .andExpect(status().isOk());
        }
        return role;
    }

    public JsonNode readCreated(ResultActions result) throws Exception {
        String body = result.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body);
    }

    public JsonNode read(ResultActions result) throws Exception {
        return objectMapper.readTree(result.andReturn().getResponse().getContentAsString());
    }

    public static UUID id(JsonNode node) {
        return UUID.fromString(node.get("id").asText());
    }

    private MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder builder, Object body) throws Exception {
        return builder.contentType(MediaType.APPLICATION_JSON).content(objectMapper.writeValueAsString(body));
    }
}
