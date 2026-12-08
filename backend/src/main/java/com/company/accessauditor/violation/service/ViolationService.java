package com.company.accessauditor.violation.service;

import com.company.accessauditor.auditlog.entity.AuditAction;
import com.company.accessauditor.auditlog.entity.AuditTargetType;
import com.company.accessauditor.auditlog.service.AuditLogService;
import com.company.accessauditor.common.exception.ResourceNotFoundException;
import com.company.accessauditor.common.security.CurrentUserProvider;
import com.company.accessauditor.employee.service.EmployeeService;
import com.company.accessauditor.violation.dto.ChangeViolationStatusRequest;
import com.company.accessauditor.violation.dto.DetectedViolation;
import com.company.accessauditor.violation.dto.RecordingResult;
import com.company.accessauditor.violation.dto.ViolationCommentRequest;
import com.company.accessauditor.violation.dto.ViolationCommentResponse;
import com.company.accessauditor.violation.dto.ViolationFilter;
import com.company.accessauditor.violation.dto.ViolationResponse;
import com.company.accessauditor.violation.dto.ViolationStatusChangeResponse;
import com.company.accessauditor.violation.entity.Violation;
import com.company.accessauditor.violation.entity.ViolationComment;
import com.company.accessauditor.violation.entity.ViolationStatus;
import com.company.accessauditor.violation.entity.ViolationStatusChange;
import com.company.accessauditor.violation.mapper.ViolationMapper;
import com.company.accessauditor.violation.repository.LiveViolation;
import com.company.accessauditor.violation.repository.ViolationCommentRepository;
import com.company.accessauditor.violation.repository.ViolationRepository;
import com.company.accessauditor.violation.repository.ViolationSpecifications;
import com.company.accessauditor.violation.repository.ViolationStatusChangeRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Records audit findings following the violation lifecycle and lets users review them.
 * See docs/business-rules.md, section "Violations".
 */
@Service
public class ViolationService {

    public static final String RESOURCE_NAME = "Violation";
    private static final int MAX_DESCRIPTION_LENGTH = 1000;

    private final ViolationRepository violationRepository;
    private final ViolationCommentRepository commentRepository;
    private final ViolationStatusChangeRepository statusChangeRepository;
    private final ViolationMapper violationMapper;
    private final EmployeeService employeeService;
    private final AuditLogService auditLogService;
    private final CurrentUserProvider currentUserProvider;
    private final Clock clock;

    public ViolationService(ViolationRepository violationRepository,
                            ViolationCommentRepository commentRepository,
                            ViolationStatusChangeRepository statusChangeRepository,
                            ViolationMapper violationMapper,
                            EmployeeService employeeService,
                            AuditLogService auditLogService,
                            CurrentUserProvider currentUserProvider,
                            Clock clock) {
        this.violationRepository = violationRepository;
        this.commentRepository = commentRepository;
        this.statusChangeRepository = statusChangeRepository;
        this.violationMapper = violationMapper;
        this.employeeService = employeeService;
        this.auditLogService = auditLogService;
        this.currentUserProvider = currentUserProvider;
        this.clock = clock;
    }

    /**
     * Records the findings of one batch of employees of an audit run:
     * <ul>
     *     <li>no live violation with the fingerprint: a new OPEN violation;</li>
     *     <li>an OPEN or IN_PROGRESS one: its last detection is updated, no duplicate;</li>
     *     <li>a FALSE_POSITIVE one whose condition has not cleared: suppressed, no new record.</li>
     * </ul>
     * RESOLVED violations are never live, so a resolved issue that reappears gets a new record.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public RecordingResult recordDetections(UUID auditRunId, Instant detectedAt, List<DetectedViolation> detections) {
        if (detections.isEmpty()) {
            return RecordingResult.EMPTY;
        }
        Map<String, DetectedViolation> byFingerprint = detections.stream()
                .collect(Collectors.toMap(DetectedViolation::fingerprint, Function.identity(),
                        (first, duplicate) -> first, LinkedHashMap::new));
        Collection<UUID> employeeIds = byFingerprint.values().stream()
                .map(DetectedViolation::employeeId)
                .collect(Collectors.toSet());
        Map<String, LiveViolation> liveByFingerprint = violationRepository.findLiveByEmployeeIds(employeeIds)
                .stream()
                .collect(Collectors.toMap(LiveViolation::fingerprint, Function.identity()));

        List<UUID> redetectedIds = new ArrayList<>();
        List<Violation> created = new ArrayList<>();
        int suppressed = 0;
        for (DetectedViolation detection : byFingerprint.values()) {
            LiveViolation live = liveByFingerprint.get(detection.fingerprint());
            if (live == null) {
                created.add(newViolation(auditRunId, detectedAt, detection));
            } else {
                redetectedIds.add(live.id());
                if (live.isSuppressed()) {
                    suppressed++;
                }
            }
        }
        if (!redetectedIds.isEmpty()) {
            violationRepository.markRedetected(redetectedIds, auditRunId, detectedAt);
        }
        violationRepository.saveAll(created);
        statusChangeRepository.saveAll(created.stream()
                .map(violation -> new ViolationStatusChange(
                        violation.getId(), null, ViolationStatus.OPEN, null, detectedAt))
                .toList());
        return new RecordingResult(created.size(), redetectedIds.size() - suppressed, suppressed);
    }

    /**
     * Ends the run's view of issues it did not detect: they get {@code condition_cleared_at}, which
     * also ends the suppression of false positives. Call only after a run completed successfully.
     *
     * @return the number of violations whose condition cleared
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public int markConditionsCleared(UUID auditRunId, Instant runStartedAt) {
        return violationRepository.markConditionsCleared(auditRunId, runStartedAt, clock.instant());
    }

    @Transactional(readOnly = true)
    public Page<ViolationResponse> search(ViolationFilter filter, Pageable pageable) {
        return violationRepository.findAll(ViolationSpecifications.matching(filter), pageable)
                .map(violationMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public ViolationResponse get(UUID id) {
        return violationMapper.toResponse(getEntity(id));
    }

    @Transactional
    public ViolationResponse changeStatus(UUID id, ChangeViolationStatusRequest request) {
        Violation violation = getEntity(id);
        ViolationResponse before = violationMapper.toResponse(violation);
        UUID userId = requireCurrentUserId();
        Instant now = clock.instant();

        violation.changeStatus(request.status(), userId, now);
        ViolationResponse after = violationMapper.toResponse(violationRepository.saveAndFlush(violation));
        statusChangeRepository.save(new ViolationStatusChange(id, before.status(), request.status(), userId, now));
        if (request.comment() != null && !request.comment().isBlank()) {
            commentRepository.save(new ViolationComment(id, userId, request.comment().strip(), now));
        }
        AuditAction action = request.status() == ViolationStatus.RESOLVED
                ? AuditAction.VIOLATION_RESOLVED
                : AuditAction.VIOLATION_STATUS_CHANGED;
        auditLogService.record(action, AuditTargetType.VIOLATION, id, before, after);
        return after;
    }

    @Transactional
    public ViolationCommentResponse addComment(UUID id, ViolationCommentRequest request) {
        requireExists(id);
        ViolationComment comment = commentRepository.save(
                new ViolationComment(id, requireCurrentUserId(), request.text().strip(), clock.instant()));
        ViolationCommentResponse response = violationMapper.toResponse(comment);
        auditLogService.record(AuditAction.VIOLATION_COMMENTED, AuditTargetType.VIOLATION, id, null, response);
        return response;
    }

    @Transactional(readOnly = true)
    public List<ViolationCommentResponse> comments(UUID id) {
        requireExists(id);
        return commentRepository.findByViolationIdOrderByCreatedAtAsc(id).stream()
                .map(violationMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ViolationStatusChangeResponse> history(UUID id) {
        requireExists(id);
        return statusChangeRepository.findByViolationIdOrderByChangedAtAsc(id).stream()
                .map(violationMapper::toResponse)
                .toList();
    }

    private Violation newViolation(UUID auditRunId, Instant detectedAt, DetectedViolation detection) {
        return new Violation(
                employeeService.getReference(detection.employeeId()),
                auditRunId,
                detection.ruleId(),
                detection.violationType(),
                detection.severity(),
                truncate(detection.description()),
                detection.fingerprint(),
                detectedAt);
    }

    private Violation getEntity(UUID id) {
        return violationRepository.findWithEmployeeById(id)
                .orElseThrow(() -> new ResourceNotFoundException(RESOURCE_NAME, id));
    }

    private void requireExists(UUID id) {
        if (!violationRepository.existsById(id)) {
            throw new ResourceNotFoundException(RESOURCE_NAME, id);
        }
    }

    private UUID requireCurrentUserId() {
        return currentUserProvider.currentUserId()
                .orElseThrow(() -> new IllegalStateException("No authenticated user"));
    }

    private static String truncate(String description) {
        return description.length() <= MAX_DESCRIPTION_LENGTH
                ? description
                : description.substring(0, MAX_DESCRIPTION_LENGTH);
    }
}
