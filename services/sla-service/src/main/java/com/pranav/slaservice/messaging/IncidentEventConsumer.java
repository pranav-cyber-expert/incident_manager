package com.pranav.slaservice.messaging;

import com.pranav.slaservice.service.IncidentSlaProjectionService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class IncidentEventConsumer {

    private final IncidentSlaProjectionService incidentSlaProjectionService;

    public IncidentEventConsumer(IncidentSlaProjectionService incidentSlaProjectionService) {
        this.incidentSlaProjectionService = incidentSlaProjectionService;
    }

    @KafkaListener(topics = "${sla.kafka.topics.incident-events}", groupId = "${spring.kafka.consumer.group-id}")
    public void consume(String payload) {
        incidentSlaProjectionService.processRawEvent(payload);
    }
}
