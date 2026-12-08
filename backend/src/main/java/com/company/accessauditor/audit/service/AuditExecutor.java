package com.company.accessauditor.audit.service;

import com.company.accessauditor.audit.engine.AuditEngine;
import com.company.accessauditor.audit.entity.AuditRun;
import com.company.accessauditor.audit.entity.AuditRunTotals;
import com.company.accessauditor.audit.repository.AuditRunRepository;
import com.company.accessauditor.violation.service.ViolationService;
import java.time.Clock;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Executes a registered audit run and records how it ended.
 */
@Component
public class AuditExecutor {

    private static final Logger log = LoggerFactory.getLogger(AuditExecutor.class);
    private static final String FAILURE_MESSAGE = "The audit failed with an internal error (%s); see the application log";

    private final AuditEngine auditEngine;
    private final AuditRunRepository auditRunRepository;
    private final ViolationService violationService;
    private final TransactionTemplate transactionTemplate;
    private final Clock clock;

    public AuditExecutor(AuditEngine auditEngine,
                         AuditRunRepository auditRunRepository,
                         ViolationService violationService,
                         PlatformTransactionManager transactionManager,
                         Clock clock) {
        this.auditEngine = auditEngine;
        this.auditRunRepository = auditRunRepository;
        this.violationService = violationService;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
        this.clock = clock;
    }

    public void execute(UUID auditRunId) {
        AuditRun run = auditRunRepository.findById(auditRunId)
                .orElseThrow(() -> new IllegalStateException("Audit run " + auditRunId + " does not exist"));
        log.info("Audit run {} started", auditRunId);
        try {
            AuditRunTotals totals = auditEngine.run(auditRunId, run.getStartedAt());
            transactionTemplate.executeWithoutResult(status -> {
                int cleared = violationService.markConditionsCleared(auditRunId, run.getStartedAt());
                AuditRun current = auditRunRepository.getReferenceById(auditRunId);
                current.complete(clock.instant(), totals);
                log.info("Audit run {} completed: {} employees, {} violations, {} conditions cleared",
                        auditRunId, totals.employees(), totals.violations(), cleared);
            });
        } catch (RuntimeException exception) {
            log.error("Audit run {} failed", auditRunId, exception);
            markFailed(auditRunId, exception);
        }
    }

    private void markFailed(UUID auditRunId, RuntimeException cause) {
        try {
            transactionTemplate.executeWithoutResult(status -> auditRunRepository.getReferenceById(auditRunId)
                    .fail(clock.instant(), FAILURE_MESSAGE.formatted(cause.getClass().getSimpleName())));
        } catch (RuntimeException exception) {
            log.error("Could not mark audit run {} as failed", auditRunId, exception);
        }
    }
}
