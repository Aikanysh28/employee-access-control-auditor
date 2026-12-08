package com.company.accessauditor.audit.engine;

import com.company.accessauditor.access.dto.EffectivePermission;
import com.company.accessauditor.access.dto.ExpiredAssignment;
import com.company.accessauditor.access.service.EffectivePermissionsService;
import com.company.accessauditor.access.service.ExpiredAccessService;
import com.company.accessauditor.audit.entity.AuditRunTotals;
import com.company.accessauditor.audit.rule.AuditRule;
import com.company.accessauditor.audit.rule.ViolationResult;
import com.company.accessauditor.config.AuditProperties;
import com.company.accessauditor.employee.entity.Employee;
import com.company.accessauditor.employee.service.EmployeeService;
import com.company.accessauditor.violation.dto.DetectedViolation;
import com.company.accessauditor.violation.dto.RecordingResult;
import com.company.accessauditor.violation.service.ViolationFingerprint;
import com.company.accessauditor.violation.service.ViolationService;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Evaluates every audit rule for every employee and records the findings.
 * <p>
 * Employees are processed in batches, each in its own transaction, so a large organization never
 * holds one long transaction. Every check uses the start of the run as its reference time, and the
 * policies and SoD rules are read once at the start.
 */
@Component
public class AuditEngine {

    private final List<AuditRule> rules;
    private final AuditReferenceDataLoader referenceDataLoader;
    private final EmployeeService employeeService;
    private final EffectivePermissionsService effectivePermissionsService;
    private final ExpiredAccessService expiredAccessService;
    private final ViolationService violationService;
    private final TransactionTemplate transactionTemplate;
    private final int batchSize;

    public AuditEngine(List<AuditRule> rules,
                       AuditReferenceDataLoader referenceDataLoader,
                       EmployeeService employeeService,
                       EffectivePermissionsService effectivePermissionsService,
                       ExpiredAccessService expiredAccessService,
                       ViolationService violationService,
                       PlatformTransactionManager transactionManager,
                       AuditProperties auditProperties) {
        this.rules = List.copyOf(rules);
        this.referenceDataLoader = referenceDataLoader;
        this.employeeService = employeeService;
        this.effectivePermissionsService = effectivePermissionsService;
        this.expiredAccessService = expiredAccessService;
        this.violationService = violationService;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
        this.batchSize = auditProperties.batchSize();
    }

    /**
     * Runs all rules for all employees. Batches already recorded stay recorded if a later batch
     * fails; the caller marks the run as failed.
     */
    public AuditRunTotals run(UUID auditRunId, Instant auditTime) {
        AuditReferenceData referenceData = referenceDataLoader.load();
        AuditRunTotals totals = AuditRunTotals.EMPTY;
        UUID cursor = EmployeeService.FIRST_BATCH;
        while (true) {
            UUID batchCursor = cursor;
            BatchResult batch = transactionTemplate.execute(
                    status -> processBatch(auditRunId, auditTime, referenceData, batchCursor));
            if (batch == null || batch.lastEmployeeId() == null) {
                return totals;
            }
            totals = totals.plus(batch.totals());
            cursor = batch.lastEmployeeId();
        }
    }

    private BatchResult processBatch(UUID auditRunId, Instant auditTime, AuditReferenceData referenceData,
                                     UUID afterId) {
        List<Employee> employees = employeeService.findBatchAfter(afterId, batchSize);
        if (employees.isEmpty()) {
            return BatchResult.END;
        }
        List<UUID> employeeIds = employees.stream().map(Employee::getId).toList();
        Map<UUID, List<EffectivePermission>> permissions =
                effectivePermissionsService.calculate(employeeIds, auditTime);
        Map<UUID, List<ExpiredAssignment>> expiredAssignments =
                expiredAccessService.findExpiredButActive(employeeIds, auditTime);

        List<DetectedViolation> detections = new ArrayList<>();
        int withoutJobTitlePolicy = 0;
        int withoutDepartmentPolicy = 0;
        for (Employee employee : employees) {
            AuditContext context = new AuditContext(
                    EmployeeSnapshot.of(employee),
                    permissions.getOrDefault(employee.getId(), List.of()),
                    expiredAssignments.getOrDefault(employee.getId(), List.of()),
                    referenceData,
                    auditTime);
            detections.addAll(evaluate(context));
            if (context.employee().isActive()) {
                withoutJobTitlePolicy += context.jobTitlePolicy().isEmpty() ? 1 : 0;
                withoutDepartmentPolicy += context.departmentPolicy().isEmpty() ? 1 : 0;
            }
        }
        RecordingResult recorded = violationService.recordDetections(auditRunId, auditTime, detections);
        AuditRunTotals totals = new AuditRunTotals(
                employees.size(), recorded.reported(), withoutJobTitlePolicy, withoutDepartmentPolicy);
        return new BatchResult(employees.getLast().getId(), totals);
    }

    private List<DetectedViolation> evaluate(AuditContext context) {
        UUID employeeId = context.employee().id();
        List<DetectedViolation> detections = new ArrayList<>();
        for (AuditRule rule : rules) {
            for (ViolationResult result : rule.evaluate(context)) {
                detections.add(new DetectedViolation(
                        employeeId,
                        result.ruleId(),
                        rule.getViolationType(),
                        result.severity(),
                        result.description(),
                        ViolationFingerprint.of(result.ruleId(), employeeId, result.subject())));
            }
        }
        return detections;
    }

    /**
     * @param lastEmployeeId cursor for the next batch, or {@code null} when there are no more employees
     */
    private record BatchResult(UUID lastEmployeeId, AuditRunTotals totals) {

        static final BatchResult END = new BatchResult(null, AuditRunTotals.EMPTY);
    }
}
