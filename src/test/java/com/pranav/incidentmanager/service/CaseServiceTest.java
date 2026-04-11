package com.pranav.incidentmanager.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.pranav.incidentmanager.dto.CaseRequestDTO;
import com.pranav.incidentmanager.entity.*;
import com.pranav.incidentmanager.exception.BusinessRuleViolationException;
import com.pranav.incidentmanager.repository.CaseRepository;
import com.pranav.incidentmanager.repository.TeamRepository;
import com.pranav.incidentmanager.repository.UserRepository;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CaseServiceTest {

    @Mock
    private CaseRepository caseRepository;
    @Mock
    private TeamRepository teamRepository;
    @Mock
    private UserRepository userRepository;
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

    private CaseService caseService;

    @BeforeEach
    void setUp() {
        incidentEventPayloadFactory = new IncidentEventPayloadFactory();
        incidentMetricsService = new IncidentMetricsService(new SimpleMeterRegistry());
        caseService = new CaseService(
                caseRepository,
                teamRepository,
                userRepository,
                slaService,
                caseAuditService,
                notificationService,
                caseRcaService,
                caseCommentService,
                outboxEventService,
                incidentEventPayloadFactory,
                buildObjectMapper(),
                incidentMetricsService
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
        Team team = new Team();
        team.setId(7L);
        team.setName("Core Platform");

        CaseRequestDTO dto = new CaseRequestDTO();
        dto.setTitle("Kafka broker unavailable");
        dto.setDescription("Consumers cannot reach broker");
        dto.setSeverity("CRITICAL");
        dto.setAssignmentGroupId(7L);

        when(teamRepository.findById(7L)).thenReturn(Optional.of(team));
        when(slaService.resolveTargetMinutes(CaseSeverity.CRITICAL)).thenReturn(60);
        when(slaService.calculateDueAt(any(LocalDateTime.class), any(CaseSeverity.class)))
                .thenAnswer(invocation -> ((LocalDateTime) invocation.getArgument(0)).plusMinutes(60));
        when(caseRepository.save(any(Case.class))).thenAnswer(invocation -> {
            Case incident = invocation.getArgument(0);
            incident.setId(101L);
            return incident;
        });

        Case created = caseService.createCase(dto);

        assertThat(created.getId()).isEqualTo(101L);
        assertThat(created.getStatus()).isEqualTo(CaseStatus.OPEN);
        assertThat(created.getSeverity()).isEqualTo(CaseSeverity.CRITICAL);
        assertThat(created.getSlaTargetMinutes()).isEqualTo(60);
        assertThat(created.getSlaStatus()).isEqualTo(SlaStatus.ON_TRACK);
        assertThat(created.getMajorIncident()).isTrue();
        assertThat(created.getMajorIncidentDeclaredAt()).isNotNull();
        verify(outboxEventService).createEvent(any(), anyLong(), anyString(), anyString());
    }

    @Test
    void updateCaseShouldRejectSeverityDowngradeForEngineer() {
        Team existingTeam = new Team();
        existingTeam.setId(1L);
        existingTeam.setName("Ops");

        Case existing = new Case();
        existing.setId(1L);
        existing.setStatus(CaseStatus.OPEN);
        existing.setSeverity(CaseSeverity.CRITICAL);
        existing.setAssignmentGroup(existingTeam);
        existing.setCreatedAt(LocalDateTime.now().minusMinutes(15));
        existing.setSlaDueAt(LocalDateTime.now().plusMinutes(45));
        existing.setSlaTargetMinutes(60);
        existing.setSlaStatus(SlaStatus.ON_TRACK);

        CaseRequestDTO dto = new CaseRequestDTO();
        dto.setTitle("Reduced blast radius");
        dto.setDescription("Impact narrowed");
        dto.setSeverity("HIGH");
        dto.setAssignmentGroupId(1L);
        dto.setSeverityChangeReason("reassessed");

        when(caseRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(teamRepository.findById(1L)).thenReturn(Optional.of(existingTeam));

        assertThatThrownBy(() -> caseService.updateCase(1L, dto, "ENGINEER"))
                .isInstanceOf(BusinessRuleViolationException.class)
                .hasMessageContaining("Only MANAGER or ADMIN can downgrade severity");
    }

    @Test
    void resumeSlaShouldShiftDueAtByPausedMinutes() {
        Team team = new Team();
        team.setId(1L);
        team.setName("Ops");

        LocalDateTime originalDueAt = LocalDateTime.now().plusMinutes(30);
        LocalDateTime pausedAt = LocalDateTime.now().minusMinutes(25);

        Case incident = new Case();
        incident.setId(9L);
        incident.setStatus(CaseStatus.IN_PROGRESS);
        incident.setSeverity(CaseSeverity.HIGH);
        incident.setAssignmentGroup(team);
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
        Team team = new Team();
        team.setId(3L);
        team.setName("Support");

        Case incident = new Case();
        incident.setId(77L);
        incident.setStatus(CaseStatus.OPEN);
        incident.setSeverity(CaseSeverity.LOW);
        incident.setAssignmentGroup(team);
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
        when(slaService.calculateStatus(any(Case.class), any(LocalDateTime.class))).thenReturn(SlaStatus.ON_TRACK);
        when(caseRepository.save(any(Case.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Case declared = caseService.declareMajorIncident(77L, "Cross-customer outage", "MANAGER");

        assertThat(declared.getMajorIncident()).isTrue();
        assertThat(declared.getMajorIncidentDeclaredAt()).isNotNull();
        assertThat(declared.getSeverity()).isEqualTo(CaseSeverity.HIGH);
        assertThat(declared.getSlaTargetMinutes()).isEqualTo(240);
        verify(outboxEventService).createEvent(any(), anyLong(), anyString(), anyString());
    }
}
