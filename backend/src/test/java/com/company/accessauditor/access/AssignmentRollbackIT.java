package com.company.accessauditor.access;

import static com.company.accessauditor.support.ApiClient.id;
import static com.company.accessauditor.support.ApiClient.uniqueCode;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.company.accessauditor.auditlog.entity.AuditAction;
import com.company.accessauditor.auditlog.service.AuditLogService;
import com.company.accessauditor.support.ApiClient;
import com.company.accessauditor.support.IntegrationTest;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.util.AopTestUtils;

/**
 * An access change and its audit record must be committed together: if recording fails, the
 * assignment itself must be rolled back.
 */
@IntegrationTest
class AssignmentRollbackIT {

    @Autowired
    private ApiClient api;

    @Autowired
    private JdbcClient jdbcClient;

    @MockitoSpyBean
    private AuditLogService auditLogService;

    @Test
    void should_RollBackAssignment_When_AuditLogRecordingFails() throws Exception {
        String adminToken = api.adminToken();
        UUID employeeId = id(api.createEmployee(adminToken, id(api.createDepartment(adminToken)), "Accountant"));
        UUID roleId = id(api.createRole(adminToken, uniqueCode("ROLE")));
        doThrow(new IllegalStateException("audit storage unavailable"))
                .when(unproxied(auditLogService)).record(eq(AuditAction.ROLE_ASSIGNED), any(), any(), any(), any());

        api.perform(post("/api/v1/employees/{id}/roles", employeeId), adminToken, Map.of("roleId", roleId))
                .andExpect(status().isInternalServerError());

        Integer assignments = jdbcClient.sql("SELECT COUNT(*) FROM employee_roles WHERE employee_id = ?")
                .param(employeeId).query(Integer.class).single();
        assertThat(assignments).isZero();
    }

    /**
     * Stubs the spy itself; calling through the transactional proxy would start the MANDATORY
     * transaction check while stubbing.
     */
    private static AuditLogService unproxied(AuditLogService service) {
        return AopTestUtils.getUltimateTargetObject(service);
    }
}
