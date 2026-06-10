package com.pranav.incidentmanager.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.pranav.incidentmanager.dto.CaseRequestDTO;
import com.pranav.incidentmanager.dto.IdentityTeamReferenceDTO;
import com.pranav.incidentmanager.entity.Case;
import com.pranav.incidentmanager.entity.CaseSeverity;
import com.pranav.incidentmanager.entity.CaseStatus;
import com.pranav.incidentmanager.entity.Impact;
import com.pranav.incidentmanager.entity.Priority;
import com.pranav.incidentmanager.entity.SlaStatus;
import com.pranav.incidentmanager.entity.Urgency;
import com.pranav.incidentmanager.exception.BusinessRuleViolationException;
import com.pranav.incidentmanager.repository.CaseRepository;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CaseServiceTest {

    @Mock
    private CaseRepository caseRepository;
    @Mock
    private IdentityReferenceService identityReferenceService;
    @Mock
    private SlaService slaService;
    @Mock
    private CaseAuditService caseAuditService;
    @Mock
    private NotificationService notificationService;
    @Mock
    private CaseRcaService caseRcaService;
    @Mock
    private CaseCommentService caseCommentService;
    @Mock
    private OutboxEventService outboxEventService;

    private IncidentEventPayloadFactory incidentEventPayloadFactory;
    private IncidentMetricsService incidentMetricsService;
    private PriorityCalculationService priorityCalculationService;
    private CaseService caseService;

    @BeforeEach
    void setUp() {
        incidentEventPayloadFactory = new IncidentEventPayloadFactory();
        incidentMetricsService = new IncidentMetricsService(new SimpleMeterRegistry());
        priorityCalculationService = new PriorityCalculationService();
        caseService = new CaseService(
                caseRepository,
                identityReferenceService,
                slaService,
                caseAuditService,
                notificationService,
                caseRcaService,
                caseCommentService,
                outboxEventService,
                incidentEventPayloadFactory,
                buildObjectMapper(),
                incidentMetricsService,
                priorityCalculationService
        );
    }

    private ObjectMapper buildObjectMapper() {
        ObjectMapper objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());
        objectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        return objectMapper;
    }

    @Test
    void createCaseShouldInitializeHighSeveritySlaAndMajorIncident() {
        IdentityTeamReferenceDTO team = new IdentityTeamReferenceDTO();
        team.setId(7L);
        team.setName("Core Platform");

        CaseRequestDTO dto = new CaseRequestDTO();
        dto.setTitle("Kafka broker unavailable");
        dto.setDescription("Consumers cannot reach broker");
        dto.setSeverity("CRITICAL");
        dto.setImpact("ENTERPRISE");
        dto.setUrgency("HIGH");
        dto.setAssignmentGroupId(7L);

        when(identityReferenceService.getTeamById(7L)).thenReturn(team);
        when(slaService.resolveTargetMinutes(CaseSeverity.CRITICAL)).thenReturn(60);
        when(slaService.calculateDueAt(any(LocalDateTime.class), any(CaseSeverity.class)))
                .thenAnswer(invocation -> ((LocalDateTime) invocation.getArgument(0)).plusMinutes(60));
        when(slaService.calculateAckDueAt(any(LocalDateTime.class), any(CaseSeverity.class)))
                .thenAnswer(invocation -> ((LocalDateTime) invocation.getArgument(0)).plusMinutes(15));
        when(caseRepository.save(any(Case.class))).thenAnswer(invocation -> {
            Case incident = invocation.getArgument(0);
            incident.setId(101L);
            return incident;
        });

        Case created = caseService.createCase(dto);

        assertThat(created.getId()).isEqualTo(101L);
        assertThat(created.getStatus()).isEqualTo(CaseStatus.OPEN);
        assertThat(created.getSeverity()).isEqualTo(CaseSeverity.CRITICAL);
        assertThat(created.getImpact()).isEqualTo(Impact.ENTERPRISE);
        assertThat(created.getUrgency()).isEqualTo(Urgency.HIGH);
        assertThat(created.getPriority()).isEqualTo(Priority.P1);
        assertThat(created.getSlaTargetMinutes()).isEqualTo(60);
        assertThat(created.getSlaStatus()).isEqualTo(SlaStatus.ON_TRACK);
        assertThat(created.getAckSlaDueAt()).isEqualTo(created.getCreatedAt().plusMinutes(15));
        assertThat(created.getAckSlaStatus()).isEqualTo(SlaStatus.ON_TRACK);
        assertThat(created.getMajorIncident()).isTrue();
        assertThat(created.getMajorIncidentDeclaredAt()).isNotNull();
        assertThat(created.getAssignmentGroupId()).isEqualTo(7L);
        assertThat(created.getAssignmentGroupName()).isEqualTo("Core Platform");
        verify(outboxEventService).createEvent(any(), anyLong(), anyString(), anyString());
    }

    @Test
    void caseRequestShouldNotExposeClientControlledPriority() throws Exception {
        assertThat(CaseRequestDTO.class.getDeclaredField("impact").getName()).isEqualTo("impact");
        assertThat(CaseRequestDTO.class.getDeclaredField("urgency").getName()).isEqualTo("urgency");
        assertThatThrownBy(() -> CaseRequestDTO.class.getDeclaredField("priority"))
                .isInstanceOf(NoSuchFieldException.class);
    }

    @Test
    void updateCaseShouldRejectSeverityDowngradeForEngineer() {
        IdentityTeamReferenceDTO existingTeam = new IdentityTeamReferenceDTO();
        existingTeam.setId(1L);
        existingTeam.setName("Ops");

        Case existing = new Case();
        existing.setId(1L);
        existing.setStatus(CaseStatus.OPEN);
        existing.setSeverity(CaseSeverity.CRITICAL);
        existing.setAssignmentGroupId(1L);
        existing.setAssignmentGroupName("Ops");
        existing.setCreatedAt(LocalDateTime.now().minusMinutes(15));
        existing.setSlaDueAt(LocalDateTime.now().plusMinutes(45));
        existing.setSlaTargetMinutes(60);
        existing.setSlaStatus(SlaStatus.ON_TRACK);

        CaseRequestDTO dto = new CaseRequestDTO();
        dto.setTitle("Reduced blast radius");
        dto.setDescription("Impact narrowed");
        dto.setSeverity("HIGH");
        dto.setImpact("HIGH");
        dto.setUrgency("MEDIUM");
        dto.setAssignmentGroupId(1L);
        dto.setSeverityChangeReason("reassessed");

        when(caseRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(identityReferenceService.getTeamById(1L)).thenReturn(existingTeam);

        assertThatThrownBy(() -> caseService.updateCase(1L, dto, "ENGINEER"))
                .isInstanceOf(BusinessRuleViolationException.class)
                .hasMessageContaining("Only MANAGER or ADMIN can downgrade severity");
    }

    @Test
    void resumeSlaShouldShiftDueAtByPausedMinutes() {
        LocalDateTime originalDueAt = LocalDateTime.now().plusMinutes(30);
        LocalDateTime pausedAt = LocalDateTime.now().minusMinutes(25);

        Case incident = new Case();
        incident.setId(9L);
        incident.setStatus(CaseStatus.IN_PROGRESS);
        incident.setSeverity(CaseSeverity.HIGH);
        incident.setImpact(Impact.HIGH);
        incident.setUrgency(Urgency.MEDIUM);
        incident.setPriority(Priority.P2);
        incident.setAssignmentGroupId(1L);
        incident.setAssignmentGroupName("Ops");
        incident.setSlaTargetMinutes(240);
        incident.setSlaDueAt(originalDueAt);
        incident.setSlaPausedAt(pausedAt);
        incident.setTotalPausedMinutes(10L);
        incident.setSlaPauseReason("Vendor dependency");
        incident.setCreatedAt(LocalDateTime.now().minusMinutes(60));

        when(caseRepository.findById(9L)).thenReturn(Optional.of(incident));
        when(slaService.calculateStatus(any(Case.class), any(LocalDateTime.class))).thenReturn(SlaStatus.ON_TRACK);
        when(caseRepository.save(any(Case.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Case resumed = caseService.resumeSla(9L, "ENGINEER");

        assertThat(resumed.getSlaPausedAt()).isNull();
        assertThat(resumed.getSlaPauseReason()).isNull();
        assertThat(resumed.getTotalPausedMinutes()).isGreaterThanOrEqualTo(35L);
        assertThat(resumed.getSlaDueAt()).isAfter(originalDueAt.plusMinutes(24));
        verify(outboxEventService).createEvent(any(), anyLong(), anyString(), anyString());
    }

    @Test
    void declareMajorIncidentShouldPromoteLowSeverityToHigh() {
        Case incident = new Case();
        incident.setId(77L);
        incident.setStatus(CaseStatus.OPEN);
        incident.setSeverity(CaseSeverity.LOW);
        incident.setImpact(Impact.MEDIUM);
        incident.setUrgency(Urgency.MEDIUM);
        incident.setPriority(Priority.P3);
        incident.setAssignmentGroupId(3L);
        incident.setAssignmentGroupName("Support");
        incident.setCreatedAt(LocalDateTime.now().minusMinutes(5));
        incident.setSlaTargetMinutes(7200);
        incident.setSlaDueAt(LocalDateTime.now().plusDays(5));
        incident.setTotalPausedMinutes(0L);
        incident.setSlaStatus(SlaStatus.ON_TRACK);
        incident.setMajorIncident(false);

        when(caseRepository.findById(77L)).thenReturn(Optional.of(incident));
        when(slaService.resolveTargetMinutes(CaseSeverity.HIGH)).thenReturn(240);
        when(slaService.calculateDueAt(any(LocalDateTime.class), any(CaseSeverity.class)))
                .thenAnswer(invocation -> ((LocalDateTime) invocation.getArgument(0)).plusMinutes(240));
        when(slaService.calculateAckDueAt(any(LocalDateTime.class), any(CaseSeverity.class)))
                .thenAnswer(invocation -> ((LocalDateTime) invocation.getArgument(0)).plusMinutes(30));
        when(slaService.calculateAckStatus(any(Case.class), any(LocalDateTime.class))).thenReturn(SlaStatus.ON_TRACK);
        when(slaService.calculateStatus(any(Case.class), any(LocalDateTime.class))).thenReturn(SlaStatus.ON_TRACK);
        when(caseRepository.save(any(Case.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Case declared = caseService.declareMajorIncident(77L, "Cross-customer outage", "MANAGER");

        assertThat(declared.getMajorIncident()).isTrue();
        assertThat(declared.getMajorIncidentDeclaredAt()).isNotNull();
        assertThat(declared.getSeverity()).isEqualTo(CaseSeverity.HIGH);
        assertThat(declared.getSlaTargetMinutes()).isEqualTo(240);
        verify(outboxEventService).createEvent(any(), anyLong(), anyString(), anyString());
    }

    @Test
    void updateCaseShouldRecalculatePriorityWhenImpactOrUrgencyChanges() {
        IdentityTeamReferenceDTO team = new IdentityTeamReferenceDTO();
        team.setId(4L);
        team.setName("Payments");

        Case existing = new Case();
        existing.setId(44L);
        existing.setTitle("Payment worker delay");
        existing.setDescription("Queue is slow");
        existing.setStatus(CaseStatus.OPEN);
        existing.setSeverity(CaseSeverity.HIGH);
        existing.setImpact(Impact.MEDIUM);
        existing.setUrgency(Urgency.MEDIUM);
        existing.setPriority(Priority.P3);
        existing.setAssignmentGroupId(4L);
        existing.setAssignmentGroupName("Payments");
        existing.setCreatedAt(LocalDateTime.now().minusMinutes(10));
        existing.setSlaDueAt(LocalDateTime.now().plusMinutes(230));
        existing.setSlaTargetMinutes(240);
        existing.setSlaStatus(SlaStatus.ON_TRACK);
        existing.setTotalPausedMinutes(0L);
        existing.setMajorIncident(true);

        CaseRequestDTO dto = new CaseRequestDTO();
        dto.setTitle("Payment worker delay");
        dto.setDescription("Queue is slow");
        dto.setSeverity("HIGH");
        dto.setImpact("ENTERPRISE");
        dto.setUrgency("LOW");
        dto.setAssignmentGroupId(4L);

        when(caseRepository.findById(44L)).thenReturn(Optional.of(existing));
        when(identityReferenceService.getTeamById(4L)).thenReturn(team);
        when(slaService.resolveTargetMinutes(CaseSeverity.HIGH)).thenReturn(240);
        when(slaService.calculateDueAt(any(LocalDateTime.class), any(CaseSeverity.class)))
                .thenAnswer(invocation -> ((LocalDateTime) invocation.getArgument(0)).plusMinutes(240));
        when(slaService.calculateAckDueAt(any(LocalDateTime.class), any(CaseSeverity.class)))
                .thenAnswer(invocation -> ((LocalDateTime) invocation.getArgument(0)).plusMinutes(30));
        when(slaService.calculateAckStatus(any(Case.class), any(LocalDateTime.class))).thenReturn(SlaStatus.ON_TRACK);
        when(slaService.calculateStatus(any(Case.class), any(LocalDateTime.class))).thenReturn(SlaStatus.ON_TRACK);
        when(caseRepository.save(any(Case.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Case updated = caseService.updateCase(44L, dto, "MANAGER");

        assertThat(updated.getImpact()).isEqualTo(Impact.ENTERPRISE);
        assertThat(updated.getUrgency()).isEqualTo(Urgency.LOW);
        assertThat(updated.getPriority()).isEqualTo(Priority.P2);
        verify(caseAuditService).log(any(Case.class), anyString(), anyString(), org.mockito.ArgumentMatchers.contains("priority from P3 to P2"));
        verify(outboxEventService).createEvent(any(), anyLong(), anyString(), anyString());
    }

    @Test
    void openToAcknowledgedShouldSetAcknowledgedAtAndPublishLifecycleEvent() {
        Case incident = lifecycleIncident(CaseStatus.OPEN);
        when(caseRepository.findById(10L)).thenReturn(Optional.of(incident));
        when(slaService.calculateAckStatus(any(Case.class), any(LocalDateTime.class))).thenReturn(SlaStatus.MET);
        when(slaService.calculateStatus(any(Case.class), any(LocalDateTime.class))).thenReturn(SlaStatus.ON_TRACK);
        when(caseRepository.save(any(Case.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Case updated = caseService.updateStatus(10L, CaseStatus.ACKNOWLEDGED, null, "ENGINEER");

        assertThat(updated.getStatus()).isEqualTo(CaseStatus.ACKNOWLEDGED);
        assertThat(updated.getAcknowledgedAt()).isNotNull();
        assertThat(updated.getAckSlaStatus()).isEqualTo(SlaStatus.MET);
        verify(caseAuditService).log(any(Case.class), eq("CASE_ACKNOWLEDGED"), eq("ENGINEER"), org.mockito.ArgumentMatchers.contains("OPEN to ACKNOWLEDGED"));
        verify(outboxEventService).createEvent(any(), eq(10L), eq("CASE_ACKNOWLEDGED"), anyString());
    }

    @Test
    void openToAcknowledgedShouldFreezeBreachedAckSlaWhenLate() {
        Case incident = lifecycleIncident(CaseStatus.OPEN);
        incident.setId(27L);
        incident.setAckSlaDueAt(LocalDateTime.now().minusMinutes(5));
        when(caseRepository.findById(27L)).thenReturn(Optional.of(incident));
        when(slaService.calculateAckStatus(any(Case.class), any(LocalDateTime.class))).thenReturn(SlaStatus.BREACHED);
        when(slaService.calculateStatus(any(Case.class), any(LocalDateTime.class))).thenReturn(SlaStatus.ON_TRACK);
        when(caseRepository.save(any(Case.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Case updated = caseService.updateStatus(27L, CaseStatus.ACKNOWLEDGED, null, "ENGINEER");

        assertThat(updated.getAckSlaStatus()).isEqualTo(SlaStatus.BREACHED);
        verify(outboxEventService).createEvent(any(), eq(27L), eq("CASE_ACKNOWLEDGED"), anyString());
    }

    @Test
    void refreshSlaStatusesShouldBreachOldUnacknowledgedIncident() {
        Case incident = lifecycleIncident(CaseStatus.OPEN);
        incident.setId(28L);
        incident.setAckSlaDueAt(LocalDateTime.now().minusMinutes(10));
        incident.setAckSlaStatus(SlaStatus.ON_TRACK);
        when(caseRepository.findByStatusNotInAndDeletedAtIsNull(anyList())).thenReturn(java.util.List.of(incident));
        when(slaService.calculateStatus(any(Case.class), any(LocalDateTime.class))).thenReturn(SlaStatus.ON_TRACK);
        when(slaService.calculateAckStatus(any(Case.class), any(LocalDateTime.class))).thenReturn(SlaStatus.BREACHED);
        when(caseRepository.saveAll(anyList())).thenAnswer(invocation -> invocation.getArgument(0));

        caseService.refreshSlaStatuses();

        assertThat(incident.getAckSlaStatus()).isEqualTo(SlaStatus.BREACHED);
        verify(caseRepository).findByStatusNotInAndDeletedAtIsNull(java.util.List.of(CaseStatus.CLOSED, CaseStatus.CANCELLED));
        verify(outboxEventService).createEvent(any(), eq(28L), eq("ACK_SLA_STATUS_CHANGED"), anyString());
    }

    @Test
    void refreshSlaStatusesShouldNotScanTerminalIncidents() {
        when(caseRepository.findByStatusNotInAndDeletedAtIsNull(anyList())).thenReturn(java.util.List.of());

        caseService.refreshSlaStatuses();

        verify(caseRepository).findByStatusNotInAndDeletedAtIsNull(java.util.List.of(CaseStatus.CLOSED, CaseStatus.CANCELLED));
        verify(outboxEventService, never()).createEvent(any(), anyLong(), eq("ACK_SLA_STATUS_CHANGED"), anyString());
    }

    @Test
    void archiveCaseShouldSetArchiveMetadataAndPreserveRelatedRecords() {
        Case incident = lifecycleIncident(CaseStatus.CLOSED);
        incident.setId(29L);
        when(caseRepository.findById(29L)).thenReturn(Optional.of(incident));
        when(caseRepository.save(any(Case.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Case archived = caseService.archiveCase(29L, "Regulatory retention archive", "MANAGER", "manager@ims.local");

        assertThat(archived.getDeletedAt()).isNotNull();
        assertThat(archived.getDeletedBy()).isEqualTo("manager@ims.local");
        assertThat(archived.getDeletionReason()).isEqualTo("Regulatory retention archive");
        verify(caseAuditService).log(any(Case.class), eq("CASE_ARCHIVED"), eq("manager@ims.local"), org.mockito.ArgumentMatchers.contains("Regulatory retention archive"));
        verify(outboxEventService).createEvent(any(), eq(29L), eq("CASE_ARCHIVED"), anyString());
        verify(notificationService, never()).deleteNotifications(anyLong());
        verify(caseRcaService, never()).deleteByIncidentId(anyLong());
        verify(caseCommentService, never()).deleteByIncidentId(anyLong());
        verify(caseRepository, never()).delete(any(Case.class));
    }

    @Test
    void archiveCaseShouldRequireManagerOrAdminAndReason() {
        Case incident = lifecycleIncident(CaseStatus.OPEN);
        incident.setId(30L);
        when(caseRepository.findById(30L)).thenReturn(Optional.of(incident));

        assertThatThrownBy(() -> caseService.archiveCase(30L, "cleanup", "ENGINEER", "engineer@ims.local"))
                .isInstanceOf(BusinessRuleViolationException.class)
                .hasMessageContaining("not allowed");
        assertThatThrownBy(() -> caseService.archiveCase(30L, " ", "ADMIN", "admin@ims.local"))
                .isInstanceOf(BusinessRuleViolationException.class)
                .hasMessageContaining("Archive reason is required");
    }

    @Test
    void deleteCaseShouldSoftArchiveAndRequireExplicitReason() {
        Case incident = lifecycleIncident(CaseStatus.OPEN);
        incident.setId(34L);
        when(caseRepository.findById(34L)).thenReturn(Optional.of(incident));
        when(caseRepository.save(any(Case.class))).thenAnswer(invocation -> invocation.getArgument(0));

        assertThatThrownBy(() -> caseService.deleteCase(34L, null, "MANAGER", "manager@ims.local"))
                .isInstanceOf(BusinessRuleViolationException.class)
                .hasMessageContaining("Archive reason is required");

        Case archived = caseService.deleteCase(34L, "DELETE compatibility archive", "ADMIN", "admin@ims.local");

        assertThat(archived.getDeletedAt()).isNotNull();
        assertThat(archived.getDeletedBy()).isEqualTo("admin@ims.local");
        assertThat(archived.getDeletionReason()).isEqualTo("DELETE compatibility archive");
        verify(caseRepository, never()).delete(any(Case.class));
    }

    @Test
    void repeatedArchiveRequestShouldBeRejectedWithoutDuplicateAuditOrEvent() {
        Case archived = lifecycleIncident(CaseStatus.CLOSED);
        archived.setId(35L);
        archived.setDeletedAt(LocalDateTime.now());
        archived.setDeletedBy("manager@ims.local");
        archived.setDeletionReason("Already archived");
        when(caseRepository.findById(35L)).thenReturn(Optional.of(archived));

        assertThatThrownBy(() -> caseService.archiveCase(35L, "second archive", "MANAGER", "manager@ims.local"))
                .isInstanceOf(BusinessRuleViolationException.class)
                .hasMessageContaining("Archived case cannot be modified");

        verify(caseRepository, never()).save(any(Case.class));
        verify(caseAuditService, never()).log(any(Case.class), eq("CASE_ARCHIVED"), anyString(), anyString());
        verify(outboxEventService, never()).createEvent(any(), anyLong(), eq("CASE_ARCHIVED"), anyString());
    }

    @Test
    void archivedCaseShouldRejectMutationsButRemainReadable() {
        Case archived = lifecycleIncident(CaseStatus.RESOLVED);
        archived.setId(31L);
        archived.setDeletedAt(LocalDateTime.now());
        archived.setDeletedBy("manager@ims.local");
        archived.setDeletionReason("Archived");
        when(caseRepository.findById(31L)).thenReturn(Optional.of(archived));

        assertThat(caseService.getCaseById(31L).getDeletedAt()).isNotNull();
        verify(caseRepository, never()).save(any(Case.class));
        assertThatThrownBy(() -> caseService.updateStatus(31L, CaseStatus.CLOSED, "close", "MANAGER"))
                .isInstanceOf(BusinessRuleViolationException.class)
                .hasMessageContaining("Archived case cannot be modified");
        assertThatThrownBy(() -> caseService.pauseSla(31L, "wait", "MANAGER"))
                .isInstanceOf(BusinessRuleViolationException.class)
                .hasMessageContaining("Archived case cannot be modified");
        assertThatThrownBy(() -> caseService.resumeSla(31L, "MANAGER"))
                .isInstanceOf(BusinessRuleViolationException.class)
                .hasMessageContaining("Archived case cannot be modified");
        assertThatThrownBy(() -> caseService.ensureCaseCanBeMutated(archived, "No mutation"))
                .isInstanceOf(BusinessRuleViolationException.class)
                .hasMessageContaining("Archived case cannot be modified");
    }

    @Test
    void archivedCaseShouldRejectUpdate() {
        Case archived = lifecycleIncident(CaseStatus.OPEN);
        archived.setId(32L);
        archived.setDeletedAt(LocalDateTime.now());
        CaseRequestDTO dto = new CaseRequestDTO();
        dto.setTitle("Archived update");
        dto.setDescription("Should fail");
        dto.setSeverity("HIGH");
        dto.setImpact("HIGH");
        dto.setUrgency("MEDIUM");
        dto.setAssignmentGroupId(1L);
        when(caseRepository.findById(32L)).thenReturn(Optional.of(archived));

        assertThatThrownBy(() -> caseService.updateCase(32L, dto, "MANAGER"))
                .isInstanceOf(BusinessRuleViolationException.class)
                .hasMessageContaining("Archived case cannot be modified");
    }

    @Test
    void listShouldExcludeArchivedCasesByDefault() {
        PageRequest pageable = PageRequest.of(0, 10);
        when(caseRepository.findByDeletedAtIsNull(pageable))
                .thenReturn(new PageImpl<>(List.of(lifecycleIncident(CaseStatus.OPEN)), pageable, 1));

        Page<Case> page = caseService.getAllCases(pageable);

        assertThat(page.getTotalElements()).isEqualTo(1);
        verify(caseRepository).findByDeletedAtIsNull(pageable);
        verify(caseRepository, never()).findAll(pageable);
    }

    @Test
    void auditDeletionShouldNotBePublicBusinessApi() {
        assertThat(CaseAuditService.class.getMethods())
                .noneMatch(method -> method.getName().equals("deleteAuditHistory"));
    }

    @Test
    void acknowledgedToInProgressShouldPublishWorkStartedEvent() {
        Case incident = lifecycleIncident(CaseStatus.ACKNOWLEDGED);
        incident.setId(11L);
        incident.setAcknowledgedAt(LocalDateTime.now().minusMinutes(5));
        when(caseRepository.findById(11L)).thenReturn(Optional.of(incident));
        when(slaService.calculateStatus(any(Case.class), any(LocalDateTime.class))).thenReturn(SlaStatus.ON_TRACK);
        when(caseRepository.save(any(Case.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Case updated = caseService.updateStatus(11L, CaseStatus.IN_PROGRESS, null, "MANAGER");

        assertThat(updated.getStatus()).isEqualTo(CaseStatus.IN_PROGRESS);
        verify(caseAuditService).log(any(Case.class), eq("CASE_WORK_STARTED"), eq("MANAGER"), org.mockito.ArgumentMatchers.contains("ACKNOWLEDGED to IN_PROGRESS"));
        verify(outboxEventService).createEvent(any(), eq(11L), eq("CASE_WORK_STARTED"), anyString());
    }

    @Test
    void inProgressToResolvedShouldRequireReasonAndSetResolvedAtOnly() {
        Case incident = lifecycleIncident(CaseStatus.IN_PROGRESS);
        incident.setId(12L);
        when(caseRepository.findById(12L)).thenReturn(Optional.of(incident));
        when(slaService.calculateStatus(any(Case.class), any(LocalDateTime.class))).thenReturn(SlaStatus.MET);
        when(caseRepository.save(any(Case.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Case updated = caseService.updateStatus(12L, CaseStatus.RESOLVED, "Fixed by restarting broker", "ENGINEER");

        assertThat(updated.getStatus()).isEqualTo(CaseStatus.RESOLVED);
        assertThat(updated.getResolvedAt()).isNotNull();
        assertThat(updated.getClosedAt()).isNull();
        verify(caseAuditService).log(any(Case.class), eq("CASE_RESOLVED"), eq("ENGINEER"), org.mockito.ArgumentMatchers.contains("Fixed by restarting broker"));
        verify(outboxEventService).createEvent(any(), eq(12L), eq("CASE_RESOLVED"), anyString());
    }

    @Test
    void resolvedToClosedShouldRequireManagerAdminOrServiceDeskAndSetClosedAt() {
        Case incident = lifecycleIncident(CaseStatus.RESOLVED);
        incident.setId(13L);
        incident.setResolvedAt(LocalDateTime.now().minusMinutes(3));
        when(caseRepository.findById(13L)).thenReturn(Optional.of(incident));
        when(slaService.calculateStatus(any(Case.class), any(LocalDateTime.class))).thenReturn(SlaStatus.MET);
        when(caseRepository.save(any(Case.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Case updated = caseService.updateStatus(13L, CaseStatus.CLOSED, "Customer confirmed", "SERVICE_DESK");

        assertThat(updated.getStatus()).isEqualTo(CaseStatus.CLOSED);
        assertThat(updated.getResolvedAt()).isNotNull();
        assertThat(updated.getClosedAt()).isNotNull();
        verify(caseAuditService).log(any(Case.class), eq("CASE_CLOSED"), eq("SERVICE_DESK"), org.mockito.ArgumentMatchers.contains("Customer confirmed"));
        verify(outboxEventService).createEvent(any(), eq(13L), eq("CASE_CLOSED"), anyString());
    }

    @Test
    void resolvedToInProgressShouldReopenAndClearCurrentResolvedAt() {
        Case incident = lifecycleIncident(CaseStatus.RESOLVED);
        incident.setId(14L);
        incident.setResolvedAt(LocalDateTime.now().minusMinutes(10));
        when(caseRepository.findById(14L)).thenReturn(Optional.of(incident));
        when(slaService.calculateStatus(any(Case.class), any(LocalDateTime.class))).thenReturn(SlaStatus.ON_TRACK);
        when(caseRepository.save(any(Case.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Case updated = caseService.updateStatus(14L, CaseStatus.IN_PROGRESS, "Issue reproduced", "ADMIN");

        assertThat(updated.getStatus()).isEqualTo(CaseStatus.IN_PROGRESS);
        assertThat(updated.getResolvedAt()).isNull();
        verify(caseAuditService).log(any(Case.class), eq("CASE_REOPENED"), eq("ADMIN"), org.mockito.ArgumentMatchers.contains("Issue reproduced"));
        verify(outboxEventService).createEvent(any(), eq(14L), eq("CASE_REOPENED"), anyString());
    }

    @Test
    void managerCanCancelOpenAcknowledgedAndInProgressIncidents() {
        assertCancellationWorks(15L, CaseStatus.OPEN);
        assertCancellationWorks(16L, CaseStatus.ACKNOWLEDGED);
        assertCancellationWorks(17L, CaseStatus.IN_PROGRESS);
    }

    @Test
    void closedAndCancelledAreTerminal() {
        Case closed = lifecycleIncident(CaseStatus.CLOSED);
        Case cancelled = lifecycleIncident(CaseStatus.CANCELLED);
        when(caseRepository.findById(18L)).thenReturn(Optional.of(closed));
        when(caseRepository.findById(19L)).thenReturn(Optional.of(cancelled));

        assertThatThrownBy(() -> caseService.updateStatus(18L, CaseStatus.IN_PROGRESS, "try reopen", "ADMIN"))
                .isInstanceOf(BusinessRuleViolationException.class)
                .hasMessageContaining("Terminal case cannot be modified");
        assertThatThrownBy(() -> caseService.updateStatus(19L, CaseStatus.IN_PROGRESS, "try reopen", "ADMIN"))
                .isInstanceOf(BusinessRuleViolationException.class)
                .hasMessageContaining("Terminal case cannot be modified");
    }

    @Test
    void invalidLifecycleJumpsShouldFail() {
        Case open = lifecycleIncident(CaseStatus.OPEN);
        when(caseRepository.findById(20L)).thenReturn(Optional.of(open));

        assertThatThrownBy(() -> caseService.updateStatus(20L, CaseStatus.CLOSED, "close now", "MANAGER"))
                .isInstanceOf(BusinessRuleViolationException.class)
                .hasMessageContaining("Invalid status transition from OPEN to CLOSED");
        assertThatThrownBy(() -> caseService.updateStatus(20L, CaseStatus.RESOLVED, "resolve now", "ENGINEER"))
                .isInstanceOf(BusinessRuleViolationException.class)
                .hasMessageContaining("Invalid status transition from OPEN to RESOLVED");
    }

    @Test
    void lifecycleShouldRejectInvalidRoles() {
        Case resolved = lifecycleIncident(CaseStatus.RESOLVED);
        Case open = lifecycleIncident(CaseStatus.OPEN);
        when(caseRepository.findById(21L)).thenReturn(Optional.of(resolved));
        when(caseRepository.findById(22L)).thenReturn(Optional.of(open));

        assertThatThrownBy(() -> caseService.updateStatus(21L, CaseStatus.CLOSED, "done", "ENGINEER"))
                .isInstanceOf(BusinessRuleViolationException.class)
                .hasMessageContaining("not allowed");
        assertThatThrownBy(() -> caseService.updateStatus(22L, CaseStatus.CANCELLED, "duplicate", "SERVICE_DESK"))
                .isInstanceOf(BusinessRuleViolationException.class)
                .hasMessageContaining("not allowed");
    }

    @Test
    void lifecycleShouldRequireReasonForResolvedClosedReopenedAndCancelled() {
        when(caseRepository.findById(23L)).thenReturn(Optional.of(lifecycleIncident(CaseStatus.IN_PROGRESS)));
        when(caseRepository.findById(24L)).thenReturn(Optional.of(lifecycleIncident(CaseStatus.RESOLVED)));
        when(caseRepository.findById(25L)).thenReturn(Optional.of(lifecycleIncident(CaseStatus.RESOLVED)));
        when(caseRepository.findById(26L)).thenReturn(Optional.of(lifecycleIncident(CaseStatus.OPEN)));

        assertThatThrownBy(() -> caseService.updateStatus(23L, CaseStatus.RESOLVED, null, "ENGINEER"))
                .isInstanceOf(BusinessRuleViolationException.class)
                .hasMessageContaining("Resolution reason is required");
        assertThatThrownBy(() -> caseService.updateStatus(24L, CaseStatus.CLOSED, " ", "MANAGER"))
                .isInstanceOf(BusinessRuleViolationException.class)
                .hasMessageContaining("Closure reason is required");
        assertThatThrownBy(() -> caseService.updateStatus(25L, CaseStatus.IN_PROGRESS, null, "ENGINEER"))
                .isInstanceOf(BusinessRuleViolationException.class)
                .hasMessageContaining("Reopen reason is required");
        assertThatThrownBy(() -> caseService.updateStatus(26L, CaseStatus.CANCELLED, null, "ADMIN"))
                .isInstanceOf(BusinessRuleViolationException.class)
                .hasMessageContaining("Cancellation reason is required");
    }

    private void assertCancellationWorks(Long caseId, CaseStatus currentStatus) {
        Case incident = lifecycleIncident(currentStatus);
        incident.setId(caseId);
        when(caseRepository.findById(caseId)).thenReturn(Optional.of(incident));
        when(slaService.calculateStatus(any(Case.class), any(LocalDateTime.class))).thenReturn(SlaStatus.ON_TRACK);
        when(caseRepository.save(any(Case.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Case updated = caseService.updateStatus(caseId, CaseStatus.CANCELLED, "Duplicate incident", "MANAGER");

        assertThat(updated.getStatus()).isEqualTo(CaseStatus.CANCELLED);
        assertThat(updated.getClosedAt()).isNotNull();
        verify(caseAuditService).log(any(Case.class), eq("CASE_CANCELLED"), eq("MANAGER"), org.mockito.ArgumentMatchers.contains(currentStatus + " to CANCELLED"));
        verify(outboxEventService).createEvent(any(), eq(caseId), eq("CASE_CANCELLED"), anyString());
    }

    private Case lifecycleIncident(CaseStatus status) {
        Case incident = new Case();
        incident.setId(10L);
        incident.setTitle("Lifecycle incident");
        incident.setDescription("Lifecycle transition test");
        incident.setStatus(status);
        incident.setSeverity(CaseSeverity.HIGH);
        incident.setImpact(Impact.HIGH);
        incident.setUrgency(Urgency.MEDIUM);
        incident.setPriority(Priority.P2);
        incident.setAssignmentGroupId(1L);
        incident.setAssignmentGroupName("Ops");
        incident.setCreatedAt(LocalDateTime.now().minusMinutes(30));
        incident.setSlaDueAt(LocalDateTime.now().plusMinutes(210));
        incident.setSlaTargetMinutes(240);
        incident.setSlaStatus(SlaStatus.ON_TRACK);
        incident.setAckSlaDueAt(LocalDateTime.now().plusMinutes(30));
        incident.setAckSlaStatus(SlaStatus.ON_TRACK);
        incident.setTotalPausedMinutes(0L);
        incident.setMajorIncident(true);
        return incident;
    }
}
