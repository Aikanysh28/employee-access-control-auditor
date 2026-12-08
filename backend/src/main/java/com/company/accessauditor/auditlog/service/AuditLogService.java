package com.company.accessauditor.auditlog.service;

import com.company.accessauditor.auditlog.dto.AuditLogFilter;
import com.company.accessauditor.auditlog.dto.AuditLogResponse;
import com.company.accessauditor.auditlog.entity.AuditAction;
import com.company.accessauditor.auditlog.entity.AuditLog;
import com.company.accessauditor.auditlog.entity.AuditTargetType;
import com.company.accessauditor.auditlog.mapper.AuditLogMapper;
import com.company.accessauditor.auditlog.repository.AuditLogRepository;
import com.company.accessauditor.auditlog.repository.AuditLogSpecifications;
import com.company.accessauditor.common.security.CurrentUserProvider;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Clock;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;
    private final AuditLogMapper auditLogMapper;
    private final CurrentUserProvider currentUserProvider;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    public AuditLogService(AuditLogRepository auditLogRepository,
                           AuditLogMapper auditLogMapper,
                           CurrentUserProvider currentUserProvider,
                           ObjectMapper objectMapper,
                           Clock clock) {
        this.auditLogRepository = auditLogRepository;
        this.auditLogMapper = auditLogMapper;
        this.currentUserProvider = currentUserProvider;
        this.objectMapper = objectMapper;
        this.clock = clock;
    }

    /**
     * Records an action of the current user. Must run inside the transaction of the change itself,
     * so the change and its audit record are committed or rolled back together.
     *
     * @param oldValue snapshot before the change, or {@code null}; must not contain secrets
     * @param newValue snapshot after the change, or {@code null}; must not contain secrets
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void record(AuditAction action, AuditTargetType targetType, UUID targetId,
                       Object oldValue, Object newValue) {
        AuditLog auditLog = new AuditLog(
                currentUserProvider.currentUserId().orElse(null),
                action,
                targetType,
                targetId,
                toJson(oldValue),
                toJson(newValue),
                clock.instant());
        auditLogRepository.save(auditLog);
    }

    @Transactional(readOnly = true)
    public Page<AuditLogResponse> search(AuditLogFilter filter, Pageable pageable) {
        return auditLogRepository.findAll(AuditLogSpecifications.matching(filter), pageable)
                .map(auditLogMapper::toResponse);
    }

    private JsonNode toJson(Object value) {
        return value == null ? null : objectMapper.valueToTree(value);
    }
}
