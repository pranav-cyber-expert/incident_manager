package com.pranav.incidentmanager.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.pranav.incidentmanager.dto.IncidentEventPayloadDTO;
import com.pranav.incidentmanager.entity.OutboxAggregateType;
import com.pranav.incidentmanager.entity.OutboxEvent;
import com.pranav.incidentmanager.entity.OutboxEventStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.springframework.kafka.core.KafkaTemplate;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class KafkaOutboxPublisherTest {

    @Mock
    private OutboxEventService outboxEventService;

    @Mock
    private KafkaTemplate<String, String> kafkaTemplate;

    @Mock
    private InternalEventConsumer internalEventConsumer;

    private KafkaOutboxPublisher publisher;
    private ObjectMapper objectMapper;
    private OutboxMetricsService outboxMetricsService;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());
        outboxMetricsService = new OutboxMetricsService(new SimpleMeterRegistry());
        publisher = new KafkaOutboxPublisher(
                outboxEventService,
                kafkaTemplate,
                objectMapper,
                internalEventConsumer,
                outboxMetricsService,
                "incident-events"
        );
    }

    @Test
    void shouldPublishUsingCaseIdAsKafkaKey() throws Exception {
        IncidentEventPayloadDTO payload = new IncidentEventPayloadDTO();
        payload.setSchemaVersion("v1");
        payload.setProducer("incident-service");
        payload.setEventId("evt-505");
        payload.setCorrelationId("corr-505");
        payload.setAggregateType("CASE");
        payload.setEventType("CASE_CREATED");
        payload.setCaseId(505L);
        payload.setTitle("Cache saturation");
        payload.setSeverity("HIGH");
        payload.setStatus("OPEN");
        payload.setSlaStatus("ON_TRACK");
        payload.setSlaTargetMinutes(240);
        payload.setSlaDueAt(LocalDateTime.now().plusHours(4));
        payload.setMajorIncident(false);
        payload.setCreatedAt(LocalDateTime.now().minusMinutes(10));
        payload.setOccurredAt(LocalDateTime.now());

        OutboxEvent outboxEvent = new OutboxEvent();
        outboxEvent.setAggregateType(OutboxAggregateType.CASE);
        outboxEvent.setAggregateId(505L);
        outboxEvent.setEventType("CASE_CREATED");
        outboxEvent.setPayload(objectMapper.writeValueAsString(payload));
        outboxEvent.setStatus(OutboxEventStatus.PENDING);

        when(outboxEventService.getPendingEvents()).thenReturn(List.of(outboxEvent));
        when(kafkaTemplate.send("incident-events", "505", outboxEvent.getPayload()))
                .thenReturn(CompletableFuture.completedFuture(null));

        publisher.publishPendingEvents();

        verify(kafkaTemplate).send("incident-events", "505", outboxEvent.getPayload());
        verify(internalEventConsumer).processIncidentEvent(any(IncidentEventPayloadDTO.class));
        verify(outboxEventService).markPublished(outboxEvent);
    }

    @Test
    void shouldRetryOutboxEventWhenKafkaAcknowledgementFails() throws Exception {
        IncidentEventPayloadDTO payload = buildPayload(606L);
        OutboxEvent outboxEvent = buildOutboxEvent(606L, payload);

        when(outboxEventService.getPendingEvents()).thenReturn(List.of(outboxEvent));
        when(kafkaTemplate.send("incident-events", "606", outboxEvent.getPayload()))
                .thenReturn(CompletableFuture.failedFuture(new IllegalStateException("Kafka unavailable")));

        publisher.publishPendingEvents();

        verify(internalEventConsumer, never()).processIncidentEvent(any(IncidentEventPayloadDTO.class));
        verify(outboxEventService, never()).markPublished(outboxEvent);
        verify(outboxEventService).markFailed(any(OutboxEvent.class), any(Exception.class));
    }

    @Test
    void shouldPublishNonIncidentPayloadWithoutCallingInternalIncidentConsumer() {
        OutboxEvent outboxEvent = new OutboxEvent();
        outboxEvent.setAggregateType(OutboxAggregateType.CASE);
        outboxEvent.setAggregateId(707L);
        outboxEvent.setEventType("ESCALATION_TRIGGERED");
        outboxEvent.setPayload("{\"eventType\":\"ESCALATION_TRIGGERED\",\"caseId\":707,\"triggerType\":\"SLA_BREACHED\",\"recipient\":\"INCIDENT_MANAGER\"}");
        outboxEvent.setStatus(OutboxEventStatus.PENDING);

        when(outboxEventService.getPendingEvents()).thenReturn(List.of(outboxEvent));
        when(kafkaTemplate.send("incident-events", "707", outboxEvent.getPayload()))
                .thenReturn(CompletableFuture.completedFuture(null));

        publisher.publishPendingEvents();

        verify(kafkaTemplate).send("incident-events", "707", outboxEvent.getPayload());
        verify(internalEventConsumer, never()).processIncidentEvent(any(IncidentEventPayloadDTO.class));
        verify(outboxEventService).markPublished(outboxEvent);
    }

    private IncidentEventPayloadDTO buildPayload(Long caseId) {
        IncidentEventPayloadDTO payload = new IncidentEventPayloadDTO();
        payload.setSchemaVersion("v1");
        payload.setProducer("incident-service");
        payload.setEventId("evt-" + caseId);
        payload.setCorrelationId("corr-" + caseId);
        payload.setAggregateType("CASE");
        payload.setEventType("CASE_CREATED");
        payload.setCaseId(caseId);
        payload.setTitle("Cache saturation");
        payload.setSeverity("HIGH");
        payload.setStatus("OPEN");
        payload.setSlaStatus("ON_TRACK");
        payload.setSlaTargetMinutes(240);
        payload.setSlaDueAt(LocalDateTime.now().plusHours(4));
        payload.setMajorIncident(false);
        payload.setCreatedAt(LocalDateTime.now().minusMinutes(10));
        payload.setOccurredAt(LocalDateTime.now());
        return payload;
    }

    private OutboxEvent buildOutboxEvent(Long caseId, IncidentEventPayloadDTO payload) throws Exception {
        OutboxEvent outboxEvent = new OutboxEvent();
        outboxEvent.setAggregateType(OutboxAggregateType.CASE);
        outboxEvent.setAggregateId(caseId);
        outboxEvent.setEventType("CASE_CREATED");
        outboxEvent.setPayload(objectMapper.writeValueAsString(payload));
        outboxEvent.setStatus(OutboxEventStatus.PENDING);
        return outboxEvent;
    }
}
