package com.pranav.slaservice.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pranav.slaservice.dto.SlaStatusChangedEventDTO;
import com.pranav.slaservice.entity.SlaOutboxEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

@Service
public class SlaOutboxPublisher {

    private static final Logger log = LoggerFactory.getLogger(SlaOutboxPublisher.class);

    private final SlaOutboxEventService slaOutboxEventService;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final String topic;

    public SlaOutboxPublisher(SlaOutboxEventService slaOutboxEventService,
                              KafkaTemplate<String, String> kafkaTemplate,
                              ObjectMapper objectMapper,
                              @Value("${sla.kafka.topics.sla-events:sla-events}") String topic) {
        this.slaOutboxEventService = slaOutboxEventService;
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
        this.topic = topic;
    }

    @Scheduled(fixedDelay = 10000)
    public void publishPendingEvents() {
        for (SlaOutboxEvent event : slaOutboxEventService.findPublishableEvents()) {
            publish(event);
        }
    }

    void publish(SlaOutboxEvent event) {
        try {
            SlaStatusChangedEventDTO payload = objectMapper.readValue(event.getPayload(), SlaStatusChangedEventDTO.class);
            MDC.put("correlationId", payload.getCorrelationId());
            String key = String.valueOf(payload.getCaseId());
            log.info("Publishing SLA event {} for case {} to topic {}", payload.getEventType(), payload.getCaseId(), topic);
            kafkaTemplate.send(topic, key, event.getPayload()).get(10, TimeUnit.SECONDS);
            slaOutboxEventService.markPublished(event);
            log.info("Published SLA event {} for case {}", payload.getEventType(), payload.getCaseId());
        } catch (Exception ex) {
            log.warn("Failed to publish SLA outbox event {}: {}", event.getId(), ex.getMessage());
            slaOutboxEventService.markFailed(event, ex);
        } finally {
            MDC.remove("correlationId");
        }
    }
}
