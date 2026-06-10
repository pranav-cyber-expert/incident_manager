package com.pranav.incidentmanager.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.pranav.incidentmanager.dto.IncidentEventPayloadDTO;
import com.pranav.incidentmanager.entity.OutboxEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

@Service
public class KafkaOutboxPublisher {

    private static final Logger log = LoggerFactory.getLogger(KafkaOutboxPublisher.class);
    private static final int SEND_TIMEOUT_SECONDS = 10;

    private final OutboxEventService outboxEventService;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final InternalEventConsumer internalEventConsumer;
    private final String incidentEventsTopic;
    private final OutboxMetricsService outboxMetricsService;

    public KafkaOutboxPublisher(OutboxEventService outboxEventService,
                                KafkaTemplate<String, String> kafkaTemplate,
                                ObjectMapper objectMapper,
                                InternalEventConsumer internalEventConsumer,
                                OutboxMetricsService outboxMetricsService,
                                @Value("${ims.kafka.topics.incident-events}") String incidentEventsTopic) {
        this.outboxEventService = outboxEventService;
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
        this.internalEventConsumer = internalEventConsumer;
        this.outboxMetricsService = outboxMetricsService;
        this.incidentEventsTopic = incidentEventsTopic;
    }

    @Async
    @Scheduled(fixedDelay = 30000)
    public void publishPendingEvents() {
        List<OutboxEvent> pendingEvents = outboxEventService.getPendingEvents();
        for (OutboxEvent event : pendingEvents) {
            long startNanos = System.nanoTime();
            try {
                JsonNode payloadNode = objectMapper.readTree(event.getPayload());
                String correlationId = readText(payloadNode, "correlationId");
                String eventType = readText(payloadNode, "eventType");
                if (correlationId != null && !correlationId.isBlank()) {
                    MDC.put("correlationId", correlationId);
                }
                log.info("Publishing outbox event {} for aggregate {} to topic {}", eventType != null ? eventType : event.getEventType(), event.getAggregateId(), incidentEventsTopic);
                CompletableFuture<SendResult<String, String>> sendFuture =
                        kafkaTemplate.send(incidentEventsTopic, event.getAggregateId().toString(), event.getPayload());
                sendFuture.get(SEND_TIMEOUT_SECONDS, TimeUnit.SECONDS);
                if (isIncidentLifecyclePayload(payloadNode)) {
                    IncidentEventPayloadDTO payload = objectMapper.treeToValue(payloadNode, IncidentEventPayloadDTO.class);
                    internalEventConsumer.processIncidentEvent(payload);
                }
                outboxEventService.markPublished(event);
                outboxMetricsService.recordPublished(event.getEventType(), System.nanoTime() - startNanos);
                log.info("Published outbox event {} for aggregate {}", eventType != null ? eventType : event.getEventType(), event.getAggregateId());
            } catch (Exception ex) {
                log.warn("Failed to publish outbox event {} for aggregate {}: {}", event.getEventType(), event.getAggregateId(), ex.getMessage());
                outboxEventService.markFailed(event, ex);
                outboxMetricsService.recordFailed(event.getEventType());
            } finally {
                MDC.remove("correlationId");
            }
        }
    }

    private boolean isIncidentLifecyclePayload(JsonNode payloadNode) {
        return payloadNode.hasNonNull("schemaVersion")
                && payloadNode.hasNonNull("caseId")
                && payloadNode.hasNonNull("severity")
                && payloadNode.hasNonNull("status");
    }

    private String readText(JsonNode payloadNode, String fieldName) {
        JsonNode node = payloadNode.get(fieldName);
        return node == null || node.isNull() ? null : node.asText();
    }
}
