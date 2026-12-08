package com.company.accessauditor.audit.service;

import com.company.accessauditor.config.AuditExecutionConfig;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Starts a registered audit in the background once the run is committed, so the API answers
 * immediately with the RUNNING run.
 */
@Component
public class AuditExecutionListener {

    private final AuditExecutor auditExecutor;

    public AuditExecutionListener(AuditExecutor auditExecutor) {
        this.auditExecutor = auditExecutor;
    }

    @Async(AuditExecutionConfig.AUDIT_TASK_EXECUTOR)
    @TransactionalEventListener
    public void onAuditStarted(AuditStartedEvent event) {
        auditExecutor.execute(event.auditRunId());
    }
}
