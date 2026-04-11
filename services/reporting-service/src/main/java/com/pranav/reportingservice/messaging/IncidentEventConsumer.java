package com.pranav.reportingservice.messaging;

import com.pranav.reportingservice.service.ReportingProjectionService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class IncidentEventConsumer {

    private final ReportingProjectionService reportingProjectionService;

    public IncidentEventConsumer(ReportingProjectionService reportingProjectionService) {
        this.reportingProjectionService = reportingProjectionService;
    }

    @KafkaListener(topics = "${reporting.kafka.topics.incident-events}", groupId = "${spring.kafka.consumer.group-id}")
    public void consume(String payload) {
        reportingProjectionService.processRawEvent(payload);
    }
}
