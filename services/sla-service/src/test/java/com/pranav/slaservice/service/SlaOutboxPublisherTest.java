package com.pranav.slaservice.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.pranav.slaservice.dto.SlaStatusChangedEventDTO;
import com.pranav.slaservice.entity.SlaOutboxEvent;
import com.pranav.slaservice.entity.SlaOutboxEventStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SlaOutboxPublisherTest {

    @Mock
    private SlaOutboxEventService slaOutboxEventService;

    @Mock
    private KafkaTemplate<String, String> kafkaTemplate;

    private SlaOutboxPublisher publisher;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());
        publisher = new SlaOutboxPublisher(slaOutboxEventService, kafkaTemplate, objectMapper, "sla-events");
    }

    @Test
    void shouldPublishSlaEventUsingCaseIdAsKafkaKey() throws Exception {
        SlaOutboxEvent event = buildOutboxEvent(707L);
        when(slaOutboxEventService.findPublishableEvents()).thenReturn(List.of(event));
        when(kafkaTemplate.send("sla-events", "707", event.getPayload()))
                .thenReturn(CompletableFuture.completedFuture(null));

        publisher.publishPendingEvents();

        verify(kafkaTemplate).send("sla-events", "707", event.getPayload());
        verify(slaOutboxEventService).markPublished(event);
        verify(slaOutboxEventService, never()).markFailed(
                org.mockito.ArgumentMatchers.any(SlaOutboxEvent.class),
                org.mockito.ArgumentMatchers.any(Exception.class)
        );
    }

    @Test
    void shouldMarkSlaEventFailedWhenKafkaPublishFails() throws Exception {
        SlaOutboxEvent event = buildOutboxEvent(808L);
        when(slaOutboxEventService.findPublishableEvents()).thenReturn(List.of(event));
        when(kafkaTemplate.send("sla-events", "808", event.getPayload()))
                .thenReturn(CompletableFuture.failedFuture(new IllegalStateException("Kafka unavailable")));

        publisher.publishPendingEvents();

        verify(slaOutboxEventService, never()).markPublished(event);
        verify(slaOutboxEventService).markFailed(org.mockito.ArgumentMatchers.eq(event), org.mockito.ArgumentMatchers.any(Exception.class));
    }

    private SlaOutboxEvent buildOutboxEvent(Long caseId) throws Exception {
        SlaStatusChangedEventDTO payload = new SlaStatusChangedEventDTO();
        payload.setSchemaVersion("v1");
        payload.setEventId("sla-evt-" + caseId);
        payload.setProducer("sla-service");
        payload.setEventType("SLA_BREACHED");
        payload.setAggregateType("SLA");
        payload.setCaseId(caseId);
        payload.setTitle("Payment incident");
        payload.setSeverity("HIGH");
        payload.setIncidentStatus("IN_PROGRESS");
        payload.setPreviousSlaStatus("AT_RISK");
        payload.setCurrentSlaStatus("BREACHED");
        payload.setSlaDueAt(LocalDateTime.now().minusMinutes(5));
        payload.setOccurredAt(LocalDateTime.now());
        payload.setCorrelationId("corr-" + caseId);

        SlaOutboxEvent event = new SlaOutboxEvent();
        event.setCaseId(caseId);
        event.setEventType("SLA_BREACHED");
        event.setPayload(objectMapper.writeValueAsString(payload));
        event.setStatus(SlaOutboxEventStatus.PENDING);
        return event;
    }
}
