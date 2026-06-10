package com.pranav.reportingservice.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.pranav.reportingservice.dto.IncidentEventPayloadDTO;
import com.pranav.reportingservice.entity.IncidentProjection;
import com.pranav.reportingservice.repository.IncidentProjectionRepository;
import com.pranav.reportingservice.repository.ProcessedIncidentEventRepository;
import com.pranav.reportingservice.repository.ReportingDeadLetterEventRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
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

    @Mock
    private ReportingDeadLetterEventRepository reportingDeadLetterEventRepository;

    private ReportingProjectionService service;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());
        service = new ReportingProjectionService(
                incidentProjectionRepository,
                processedIncidentEventRepository,
                reportingDeadLetterEventRepository,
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
    void shouldProjectArchiveMetadataFromArchiveEvent() throws Exception {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime deletedAt = now.minusMinutes(1);
        IncidentEventPayloadDTO event = buildEvent(now);
        event.setEventType("CASE_ARCHIVED");
        event.setDeletedAt(deletedAt);
        event.setDeletedBy("manager@ims.local");
        event.setDeletionReason("Retention archive");
        String payload = objectMapper.writeValueAsString(event);

        when(processedIncidentEventRepository.existsByEventKey(any())).thenReturn(false);
        when(incidentProjectionRepository.findById(202L)).thenReturn(Optional.empty());

        service.processRawEvent(payload);

        verify(incidentProjectionRepository).save(org.mockito.ArgumentMatchers.argThat(projection ->
                deletedAt.equals(projection.getDeletedAt())
                        && "manager@ims.local".equals(projection.getDeletedBy())
                        && "Retention archive".equals(projection.getDeletionReason())
        ));
    }

    @Test
    void shouldExcludeArchivedIncidentsFromOperationalMetrics() {
        LocalDateTime now = LocalDateTime.now();
        IncidentProjection active = projection(
                21L,
                "HIGH",
                "IN_PROGRESS",
                "ON_TRACK",
                false,
                now.minusHours(1),
                null,
                null,
                null
        );
        IncidentProjection archived = projection(
                22L,
                "CRITICAL",
                "IN_PROGRESS",
                "BREACHED",
                true,
                now.minusHours(2),
                null,
                null,
                null
        );
        archived.setDeletedAt(now);
        when(incidentProjectionRepository.findAll()).thenReturn(List.of(active, archived));

        var metrics = service.getOperationalMetrics();
        var summary = service.getSummary();

        assertThat(metrics.getTotalIncidents()).isEqualTo(1);
        assertThat(metrics.getHighSeverityOpenIncidents()).isEqualTo(1);
        assertThat(summary.getTotalIncidents()).isEqualTo(1);
        assertThat(summary.getMajorIncidents()).isZero();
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

    @Test
    void shouldBuildTrendSeriesForRequestedWindow() {
        LocalDate today = LocalDate.now();
        LocalDateTime todayMorning = today.atTime(10, 0);
        LocalDateTime yesterdayMorning = today.minusDays(1).atTime(10, 0);
        LocalDateTime twoDaysAgoMorning = today.minusDays(2).atTime(10, 0);
        IncidentProjection createdToday = projection(
                11L,
                "HIGH",
                "OPEN",
                "ON_TRACK",
                false,
                todayMorning,
                null,
                null,
                null
        );
        createdToday.setLastEventAt(todayMorning);

        IncidentProjection closedYesterday = projection(
                12L,
                "MEDIUM",
                "CLOSED",
                "ON_TRACK",
                false,
                yesterdayMorning.minusHours(4),
                yesterdayMorning.minusHours(3),
                yesterdayMorning.minusHours(1),
                yesterdayMorning
        );
        closedYesterday.setLastEventAt(yesterdayMorning);

        IncidentProjection breachedToday = projection(
                13L,
                "CRITICAL",
                "IN_PROGRESS",
                "BREACHED",
                true,
                twoDaysAgoMorning,
                twoDaysAgoMorning.plusHours(1),
                null,
                null
        );
        breachedToday.setLastEventAt(todayMorning.plusHours(1));

        when(incidentProjectionRepository.findAll()).thenReturn(List.of(createdToday, closedYesterday, breachedToday));

        var trends = service.getTrendSeries(3);

        assertThat(trends.getDays()).isEqualTo(3);
        assertThat(trends.getPoints()).hasSize(3);
        assertThat(trends.getPoints().get(2).getCreatedIncidents()).isEqualTo(1);
        assertThat(trends.getPoints().get(2).getBreachedIncidents()).isEqualTo(1);
        assertThat(trends.getPoints().get(1).getClosedIncidents()).isEqualTo(1);
    }

    @Test
    void shouldPersistDeadLetterWhenPayloadIsInvalid() {
        service.processRawEvent("{invalid-json");

        verify(reportingDeadLetterEventRepository).save(any());
        verify(incidentProjectionRepository, never()).save(any());
    }

    @Test
    void shouldIgnoreEscalationTriggeredPayloadWithoutDeadLetter() {
        service.processRawEvent("{\"eventType\":\"ESCALATION_TRIGGERED\",\"caseId\":707,\"triggerType\":\"SLA_BREACHED\",\"recipient\":\"INCIDENT_MANAGER\"}");

        verify(reportingDeadLetterEventRepository, never()).save(any());
        verify(incidentProjectionRepository, never()).save(any());
        verify(processedIncidentEventRepository, never()).save(any());
    }

    private IncidentEventPayloadDTO buildEvent(LocalDateTime occurredAt) {
        IncidentEventPayloadDTO event = new IncidentEventPayloadDTO();
        event.setSchemaVersion("v1");
        event.setProducer("incident-service");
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
