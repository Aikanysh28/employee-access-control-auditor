package com.company.accessauditor.audit.service;

import com.company.accessauditor.audit.dto.AuditRunResponse;
import com.company.accessauditor.audit.dto.AuditStartResponse;
import com.company.accessauditor.audit.entity.AuditRun;
import com.company.accessauditor.audit.entity.AuditRunStatus;
import com.company.accessauditor.audit.entity.AuditTriggerType;
import com.company.accessauditor.audit.mapper.AuditRunMapper;
import com.company.accessauditor.audit.repository.AuditRunRepository;
import com.company.accessauditor.auditlog.entity.AuditAction;
import com.company.accessauditor.auditlog.entity.AuditTargetType;
import com.company.accessauditor.auditlog.service.AuditLogService;
import com.company.accessauditor.common.exception.ConflictException;
import com.company.accessauditor.common.exception.ResourceNotFoundException;
import com.company.accessauditor.common.security.CurrentUserProvider;
import java.time.Clock;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditRunService {

    public static final String RESOURCE_NAME = "Audit run";
    private static final String ALREADY_RUNNING = "An audit is already running";

    private final AuditRunRepository auditRunRepository;
    private final AuditRunMapper auditRunMapper;
    private final AuditLogService auditLogService;
    private final CurrentUserProvider currentUserProvider;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    public AuditRunService(AuditRunRepository auditRunRepository,
                           AuditRunMapper auditRunMapper,
                           AuditLogService auditLogService,
                           CurrentUserProvider currentUserProvider,
                           ApplicationEventPublisher eventPublisher,
                           Clock clock) {
        this.auditRunRepository = auditRunRepository;
        this.auditRunMapper = auditRunMapper;
        this.auditLogService = auditLogService;
        this.currentUserProvider = currentUserProvider;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
    }

    /**
     * Registers a RUNNING audit run and schedules its execution after commit.
     *
     * @throws ConflictException when another audit is running
     */
    @Transactional
    public AuditStartResponse start(AuditTriggerType triggerType) {
        if (auditRunRepository.existsByStatus(AuditRunStatus.RUNNING)) {
            throw new ConflictException(ALREADY_RUNNING);
        }
        AuditRun run = new AuditRun(triggerType, currentUserProvider.currentUserId().orElse(null), clock.instant());
        try {
            auditRunRepository.saveAndFlush(run);
        } catch (DataIntegrityViolationException exception) {
            // Another request registered a run between the check and the insert.
            throw new ConflictException(ALREADY_RUNNING);
        }
        auditLogService.record(AuditAction.AUDIT_STARTED, AuditTargetType.AUDIT_RUN, run.getId(),
                null, auditRunMapper.toResponse(run));
        eventPublisher.publishEvent(new AuditStartedEvent(run.getId()));
        return auditRunMapper.toStartResponse(run);
    }

    @Transactional(readOnly = true)
    public Page<AuditRunResponse> list(Pageable pageable) {
        return auditRunRepository.findAll(pageable).map(auditRunMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public AuditRunResponse get(UUID id) {
        return auditRunRepository.findById(id)
                .map(auditRunMapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException(RESOURCE_NAME, id));
    }
}
