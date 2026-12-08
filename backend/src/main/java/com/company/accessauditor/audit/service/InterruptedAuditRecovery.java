package com.company.accessauditor.audit.service;

import com.company.accessauditor.audit.repository.AuditRunRepository;
import java.time.Clock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * A run that was RUNNING when the application stopped can never finish and would block every new
 * audit. On startup such runs are marked as FAILED. This assumes a single application instance.
 */
@Component
public class InterruptedAuditRecovery implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(InterruptedAuditRecovery.class);
    static final String MESSAGE = "Interrupted by an application restart";

    private final AuditRunRepository auditRunRepository;
    private final Clock clock;

    public InterruptedAuditRecovery(AuditRunRepository auditRunRepository, Clock clock) {
        this.auditRunRepository = auditRunRepository;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments arguments) {
        int failed = auditRunRepository.failRunning(clock.instant(), MESSAGE);
        if (failed > 0) {
            log.warn("Marked {} interrupted audit run(s) as FAILED", failed);
        }
    }
}
