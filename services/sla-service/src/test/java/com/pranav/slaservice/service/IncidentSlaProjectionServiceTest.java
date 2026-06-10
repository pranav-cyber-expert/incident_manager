package com.pranav.slaservice.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.pranav.slaservice.dto.IncidentEventPayloadDTO;
import com.pranav.slaservice.entity.IncidentSlaProjection;
import com.pranav.slaservice.entity.SlaPolicyProjection;
import com.pranav.slaservice.entity.SlaProjectionStatus;
import com.pranav.slaservice.repository.IncidentSlaProjectionRepository;
import com.pranav.slaservice.repository.ProcessedIncidentEventRepository;
import com.pranav.slaservice.repository.SlaDeadLetterEventRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class IncidentSlaProjectionServiceTest {

    @Mock
    private IncidentSlaProjectionRepository repository;

    @Mock
    private ProcessedIncidentEventRepository processedIncidentEventRepository;

    @Mock
    private SlaDeadLetterEventRepository slaDeadLetterEventRepository;

    @Mock
    private SlaPolicyProjectionService slaPolicyProjectionService;

    @Mock
    private SlaOutboxEventService slaOutboxEventService;

    private IncidentSlaProjectionService service;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());
        service = new IncidentSlaProjectionService(
                repository,
                processedIncidentEventRepository,
                slaDeadLetterEventRepository,
                slaPolicyProjectionService,
                slaOutboxEventService,
                objectMapper
        );
    }

    @Test
    void shouldSkipDuplicateEvent() throws Exception {
        IncidentEventPayloadDTO event = buildEvent(LocalDateTime.now());
        String payload = objectMapper.writeValueAsString(event);

        when(processedIncidentEventRepository.existsByEventKey(any())).thenReturn(true);

        service.processRawEvent(payload);

        verify(repository, never()).save(any());
        verify(processedIncidentEventRepository, never()).save(any());
    }

    @Test
    void shouldIgnoreStaleEventWithoutOverwritingProjection() throws Exception {
        LocalDateTime now = LocalDateTime.now();
        IncidentEventPayloadDTO event = buildEvent(now.minusMinutes(20));
        String payload = objectMapper.writeValueAsString(event);

        IncidentSlaProjection existingProjection = new IncidentSlaProjection();
        existingProjection.setCaseId(303L);
        existingProjection.setSeverity("HIGH");
        existingProjection.setLastEventAt(now);

        when(processedIncidentEventRepository.existsByEventKey(any())).thenReturn(false);
        when(repository.findById(303L)).thenReturn(Optional.of(existingProjection));

        service.processRawEvent(payload);

        verify(repository, never()).save(any());
        verify(processedIncidentEventRepository).save(any());
    }

    @Test
    void shouldProjectFreshEvent() throws Exception {
        LocalDateTime occurredAt = LocalDateTime.now();
        IncidentEventPayloadDTO event = buildEvent(occurredAt);
        String payload = objectMapper.writeValueAsString(event);

        SlaPolicyProjection policy = new SlaPolicyProjection();
        policy.setSeverity("HIGH");
        policy.setTargetMinutes(240);
        policy.setWarningThresholdPercent(75);

        when(processedIncidentEventRepository.existsByEventKey(any())).thenReturn(false);
        when(repository.findById(303L)).thenReturn(Optional.empty());
        when(slaPolicyProjectionService.getActiveBySeverity("HIGH")).thenReturn(policy);

        service.processRawEvent(payload);

        verify(repository).save(any());
        verify(processedIncidentEventRepository).save(any());
    }

    @Test
    void shouldProjectArchiveMetadataFromArchiveEvent() throws Exception {
        LocalDateTime occurredAt = LocalDateTime.now();
        LocalDateTime deletedAt = occurredAt.minusMinutes(1);
        IncidentEventPayloadDTO event = buildEvent(occurredAt);
        event.setEventType("CASE_ARCHIVED");
        event.setDeletedAt(deletedAt);
        event.setDeletedBy("manager@ims.local");
        event.setDeletionReason("Retention archive");
        String payload = objectMapper.writeValueAsString(event);

        SlaPolicyProjection policy = new SlaPolicyProjection();
        policy.setSeverity("HIGH");
        policy.setTargetMinutes(240);
        policy.setWarningThresholdPercent(75);

        when(processedIncidentEventRepository.existsByEventKey(any())).thenReturn(false);
        when(repository.findById(303L)).thenReturn(Optional.empty());
        when(slaPolicyProjectionService.getActiveBySeverity("HIGH")).thenReturn(policy);

        service.processRawEvent(payload);

        verify(repository).save(org.mockito.ArgumentMatchers.argThat(projection ->
                deletedAt.equals(projection.getDeletedAt())
                        && "manager@ims.local".equals(projection.getDeletedBy())
                        && "Retention archive".equals(projection.getDeletionReason())
        ));
    }

    @Test
    void shouldCaptureSlaOutboxEventWhenFreshEventChangesComputedStatus() throws Exception {
        LocalDateTime occurredAt = LocalDateTime.now();
        IncidentEventPayloadDTO event = buildEvent(occurredAt);
        event.setSlaDueAt(occurredAt.minusMinutes(1));
        String payload = objectMapper.writeValueAsString(event);

        IncidentSlaProjection existingProjection = new IncidentSlaProjection();
        existingProjection.setCaseId(303L);
        existingProjection.setSeverity("HIGH");
        existingProjection.setStatus("IN_PROGRESS");
        existingProjection.setComputedStatus(SlaProjectionStatus.ON_TRACK);
        existingProjection.setCreatedAt(occurredAt.minusMinutes(60));
        existingProjection.setSlaDueAt(occurredAt.plusMinutes(60));
        existingProjection.setLastEventAt(occurredAt.minusMinutes(5));

        when(processedIncidentEventRepository.existsByEventKey(any())).thenReturn(false);
        when(repository.findById(303L)).thenReturn(Optional.of(existingProjection));

        service.processRawEvent(payload);

        verify(slaOutboxEventService).captureStatusChanged(
                any(IncidentSlaProjection.class),
                org.mockito.ArgumentMatchers.eq(SlaProjectionStatus.ON_TRACK),
                org.mockito.ArgumentMatchers.eq(SlaProjectionStatus.BREACHED)
        );
    }

    @Test
    void shouldCaptureSlaOutboxEventWhenSchedulerChangesComputedStatus() {
        LocalDateTime now = LocalDateTime.now();
        IncidentSlaProjection incident = new IncidentSlaProjection();
        incident.setCaseId(303L);
        incident.setSeverity("HIGH");
        incident.setStatus("IN_PROGRESS");
        incident.setComputedStatus(SlaProjectionStatus.ON_TRACK);
        incident.setSlaTargetMinutes(240);
        incident.setSlaDueAt(now.minusMinutes(1));
        incident.setCreatedAt(now.minusMinutes(300));

        when(repository.findAll()).thenReturn(List.of(incident));

        service.refreshComputedStatuses();

        verify(slaOutboxEventService).captureStatusChanged(
                incident,
                SlaProjectionStatus.ON_TRACK,
                SlaProjectionStatus.BREACHED
        );
        verify(repository).saveAll(List.of(incident));
    }

    @Test
    void schedulerShouldNotRefreshArchivedIncidents() {
        LocalDateTime now = LocalDateTime.now();
        IncidentSlaProjection active = new IncidentSlaProjection();
        active.setCaseId(303L);
        active.setSeverity("HIGH");
        active.setStatus("IN_PROGRESS");
        active.setComputedStatus(SlaProjectionStatus.ON_TRACK);
        active.setSlaTargetMinutes(240);
        active.setSlaDueAt(now.minusMinutes(1));
        active.setCreatedAt(now.minusMinutes(300));

        IncidentSlaProjection archived = new IncidentSlaProjection();
        archived.setCaseId(404L);
        archived.setSeverity("CRITICAL");
        archived.setStatus("IN_PROGRESS");
        archived.setComputedStatus(SlaProjectionStatus.ON_TRACK);
        archived.setSlaTargetMinutes(60);
        archived.setSlaDueAt(now.minusMinutes(1));
        archived.setCreatedAt(now.minusMinutes(300));
        archived.setDeletedAt(now.minusMinutes(5));

        when(repository.findAll()).thenReturn(List.of(active, archived));

        service.refreshComputedStatuses();

        verify(slaOutboxEventService).captureStatusChanged(
                active,
                SlaProjectionStatus.ON_TRACK,
                SlaProjectionStatus.BREACHED
        );
        verify(repository).saveAll(List.of(active));
    }

    @Test
    void shouldPersistDeadLetterWhenPayloadIsInvalid() {
        service.processRawEvent("{invalid-json");

        verify(slaDeadLetterEventRepository).save(any());
        verify(repository, never()).save(any());
    }

    @Test
    void shouldIgnoreEscalationTriggeredPayloadWithoutDeadLetter() {
        service.processRawEvent("{\"eventType\":\"ESCALATION_TRIGGERED\",\"caseId\":707,\"triggerType\":\"SLA_BREACHED\",\"recipient\":\"INCIDENT_MANAGER\"}");

        verify(slaDeadLetterEventRepository, never()).save(any());
        verify(repository, never()).save(any());
        verify(processedIncidentEventRepository, never()).save(any());
    }

    private IncidentEventPayloadDTO buildEvent(LocalDateTime occurredAt) {
        IncidentEventPayloadDTO event = new IncidentEventPayloadDTO();
        event.setSchemaVersion("v1");
        event.setProducer("incident-service");
        event.setEventId("evt-303");
        event.setCorrelationId("corr-303");
        event.setAggregateType("CASE");
        event.setEventType("CASE_UPDATED");
        event.setCaseId(303L);
        event.setTitle("Queue backlog");
        event.setSeverity("HIGH");
        event.setStatus("IN_PROGRESS");
        event.setSlaStatus("AT_RISK");
        event.setSlaTargetMinutes(240);
        event.setSlaDueAt(occurredAt.plusHours(2));
        event.setTotalPausedMinutes(0L);
        event.setAssignmentGroupName("Core Ops");
        event.setAssigneeId(77L);
        event.setAssigneeEmail("engineer@example.com");
        event.setCreatedAt(occurredAt.minusMinutes(60));
        event.setOccurredAt(occurredAt);
        return event;
    }
}
