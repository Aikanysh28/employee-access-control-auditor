package com.company.accessauditor.violation.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.company.accessauditor.auditlog.service.AuditLogService;
import com.company.accessauditor.common.domain.Severity;
import com.company.accessauditor.common.security.CurrentUserProvider;
import com.company.accessauditor.employee.service.EmployeeService;
import com.company.accessauditor.violation.dto.DetectedViolation;
import com.company.accessauditor.violation.dto.RecordingResult;
import com.company.accessauditor.violation.entity.Violation;
import com.company.accessauditor.violation.entity.ViolationStatus;
import com.company.accessauditor.violation.entity.ViolationType;
import com.company.accessauditor.violation.mapper.ViolationMapper;
import com.company.accessauditor.violation.repository.LiveViolation;
import com.company.accessauditor.violation.repository.ViolationCommentRepository;
import com.company.accessauditor.violation.repository.ViolationRepository;
import com.company.accessauditor.violation.repository.ViolationStatusChangeRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ViolationServiceTest {

    private static final Instant DETECTED_AT = Instant.parse("2026-06-01T02:00:00Z");

    @Mock
    private ViolationRepository violationRepository;
    @Mock
    private ViolationCommentRepository commentRepository;
    @Mock
    private ViolationStatusChangeRepository statusChangeRepository;
    @Mock
    private ViolationMapper violationMapper;
    @Mock
    private EmployeeService employeeService;
    @Mock
    private AuditLogService auditLogService;
    @Mock
    private CurrentUserProvider currentUserProvider;
    @Captor
    private ArgumentCaptor<List<Violation>> createdCaptor;

    private ViolationService violationService;
    private final UUID runId = UUID.randomUUID();
    private final UUID employeeId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        violationService = new ViolationService(violationRepository, commentRepository, statusChangeRepository,
                violationMapper, employeeService, auditLogService, currentUserProvider,
                Clock.fixed(DETECTED_AT, ZoneOffset.UTC));
    }

    @Test
    void should_CreateOpenViolation_When_NoLiveViolationHasFingerprint() {
        when(violationRepository.findLiveByEmployeeIds(anyCollection())).thenReturn(List.of());

        RecordingResult result = violationService.recordDetections(runId, DETECTED_AT, List.of(detection("a")));

        assertThat(result).isEqualTo(new RecordingResult(1, 0, 0));
        verify(violationRepository).saveAll(createdCaptor.capture());
        assertThat(createdCaptor.getValue()).singleElement().satisfies(violation -> {
            assertThat(violation.getStatus()).isEqualTo(ViolationStatus.OPEN);
            assertThat(violation.getFingerprint()).isEqualTo("a");
        });
        verify(violationRepository, never()).markRedetected(anyCollection(), any(), any());
    }

    @Test
    void should_UpdateExistingViolation_When_ActiveViolationIsDetectedAgain() {
        UUID existingId = UUID.randomUUID();
        when(violationRepository.findLiveByEmployeeIds(anyCollection()))
                .thenReturn(List.of(new LiveViolation(existingId, "a", ViolationStatus.IN_PROGRESS)));

        RecordingResult result = violationService.recordDetections(runId, DETECTED_AT, List.of(detection("a")));

        assertThat(result).isEqualTo(new RecordingResult(0, 1, 0));
        verify(violationRepository).markRedetected(List.of(existingId), runId, DETECTED_AT);
        verify(violationRepository).saveAll(createdCaptor.capture());
        assertThat(createdCaptor.getValue()).isEmpty();
    }

    @Test
    void should_SuppressDetection_When_FalsePositiveConditionPersists() {
        UUID falsePositiveId = UUID.randomUUID();
        when(violationRepository.findLiveByEmployeeIds(anyCollection()))
                .thenReturn(List.of(new LiveViolation(falsePositiveId, "a", ViolationStatus.FALSE_POSITIVE)));

        RecordingResult result = violationService.recordDetections(runId, DETECTED_AT, List.of(detection("a")));

        assertThat(result).isEqualTo(new RecordingResult(0, 0, 1));
        assertThat(result.reported()).isZero();
        verify(violationRepository).markRedetected(List.of(falsePositiveId), runId, DETECTED_AT);
    }

    @Test
    void should_RecordOnce_When_BatchContainsSameFingerprintTwice() {
        when(violationRepository.findLiveByEmployeeIds(anyCollection())).thenReturn(List.of());

        RecordingResult result = violationService.recordDetections(runId, DETECTED_AT,
                List.of(detection("a"), detection("a")));

        assertThat(result.created()).isEqualTo(1);
    }

    @Test
    void should_DoNothing_When_ThereAreNoDetections() {
        RecordingResult result = violationService.recordDetections(runId, DETECTED_AT, List.of());

        assertThat(result).isEqualTo(RecordingResult.EMPTY);
        verify(violationRepository, never()).findLiveByEmployeeIds(anyCollection());
        verify(statusChangeRepository, never()).saveAll(anyList());
        verify(violationRepository, never()).markConditionsCleared(eq(runId), any(), any());
    }

    private DetectedViolation detection(String fingerprint) {
        return new DetectedViolation(employeeId, "RULE", ViolationType.EXCESSIVE_PRIVILEGES, Severity.HIGH,
                "description", fingerprint);
    }
}
