package com.pranav.reportingservice.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.pranav.reportingservice.dto.IncidentEventPayloadDTO;
import com.pranav.reportingservice.entity.IncidentProjection;
import com.pranav.reportingservice.repository.IncidentProjectionRepository;
import com.pranav.reportingservice.repository.ProcessedIncidentEventRepository;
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
import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(MockitoExtension.class)
class ReportingProjectionServiceTest {

    @Mock
    private IncidentProjectionRepository incidentProjectionRepository;

    @Mock
    private ProcessedIncidentEventRepository processedIncidentEventRepository;

    private ReportingProjectionService service;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());
        service = new ReportingProjectionService(
                incidentProjectionRepository,
                processedIncidentEventRepository,
                objectMapper
        );
    }

    @Test
    void shouldSkipDuplicateEvent() throws Exception {
        IncidentEventPayloadDTO event = buildEvent(LocalDateTime.now());
        String payload = objectMapper.writeValueAsString(event);

        when(processedIncidentEventRepository.existsByEventKey(any())).thenReturn(true);

        service.processRawEvent(payload);

        verify(incidentProjectionRepository, never()).save(any());
        verify(processedIncidentEventRepository, never()).save(any());
    }

    @Test
    void shouldIgnoreStaleEventWithoutOverwritingProjection() throws Exception {
        LocalDateTime now = LocalDateTime.now();
        IncidentEventPayloadDTO event = buildEvent(now.minusMinutes(15));
        String payload = objectMapper.writeValueAsString(event);

        IncidentProjection existingProjection = new IncidentProjection();
        existingProjection.setCaseId(202L);
        existingProjection.setLastEventAt(now);

        when(processedIncidentEventRepository.existsByEventKey(any())).thenReturn(false);
        when(incidentProjectionRepository.findById(202L)).thenReturn(Optional.of(existingProjection));

        service.processRawEvent(payload);

        verify(incidentProjectionRepository, never()).save(any());
        verify(processedIncidentEventRepository).save(any());
    }

    @Test
    void shouldCalculateOperationalMetrics() {
        LocalDateTime now = LocalDateTime.now();
        IncidentProjection closedBreached = projection(
                1L,
                "HIGH",
                "CLOSED",
                "BREACHED",
                true,
                now.minusHours(4),
                now.minusHours(3),
                now.minusHours(1),
                now.minusMinutes(30)
        );
        IncidentProjection openCritical = projection(
                2L,
                "CRITICAL",
                "IN_PROGRESS",
                "AT_RISK",
                false,
                now.minusHours(2),
                now.minusMinutes(90),
                null,
                null
        );

        when(incidentProjectionRepository.findAll()).thenReturn(List.of(closedBreached, openCritical));

        var metrics = service.getOperationalMetrics();

        assertThat(metrics.getTotalIncidents()).isEqualTo(2);
        assertThat(metrics.getOpenIncidents()).isEqualTo(1);
        assertThat(metrics.getClosedIncidents()).isEqualTo(1);
        assertThat(metrics.getBreachedIncidents()).isEqualTo(1);
        assertThat(metrics.getMajorIncidents()).isEqualTo(1);
        assertThat(metrics.getHighSeverityOpenIncidents()).isEqualTo(1);
        assertThat(metrics.getBreachRatePercent()).isEqualTo(50.0);
        assertThat(metrics.getMajorIncidentRatePercent()).isEqualTo(50.0);
        assertThat(metrics.getAverageMttaMinutes()).isEqualTo(45.0);
        assertThat(metrics.getAverageMttrMinutes()).isEqualTo(180.0);
    }

    private IncidentEventPayloadDTO buildEvent(LocalDateTime occurredAt) {
        IncidentEventPayloadDTO event = new IncidentEventPayloadDTO();
        event.setSchemaVersion("v1");
        event.setProducer("incident-manager");
        event.setEventId("evt-202");
        event.setCorrelationId("corr-202");
        event.setAggregateType("CASE");
        event.setEventType("CASE_UPDATED");
        event.setCaseId(202L);
        event.setTitle("Database latency");
        event.setSeverity("CRITICAL");
        event.setStatus("IN_PROGRESS");
        event.setSlaStatus("AT_RISK");
        event.setMajorIncident(true);
        event.setCreatedAt(occurredAt.minusMinutes(30));
        event.setOccurredAt(occurredAt);
        return event;
    }

    private IncidentProjection projection(Long caseId,
                                          String severity,
                                          String status,
                                          String slaStatus,
                                          boolean majorIncident,
                                          LocalDateTime createdAt,
                                          LocalDateTime acknowledgedAt,
                                          LocalDateTime resolvedAt,
                                          LocalDateTime closedAt) {
        IncidentProjection projection = new IncidentProjection();
        projection.setCaseId(caseId);
        projection.setSeverity(severity);
        projection.setStatus(status);
        projection.setSlaStatus(slaStatus);
        projection.setMajorIncident(majorIncident);
        projection.setCreatedAt(createdAt);
        projection.setAcknowledgedAt(acknowledgedAt);
        projection.setResolvedAt(resolvedAt);
        projection.setClosedAt(closedAt);
        return projection;
    }
}
