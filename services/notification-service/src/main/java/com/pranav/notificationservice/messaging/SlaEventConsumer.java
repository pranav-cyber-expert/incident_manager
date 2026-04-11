package com.pranav.notificationservice.messaging;

import com.pranav.notificationservice.service.NotificationProjectionService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class SlaEventConsumer {

    private final NotificationProjectionService notificationProjectionService;

    public SlaEventConsumer(NotificationProjectionService notificationProjectionService) {
        this.notificationProjectionService = notificationProjectionService;
    }

    @KafkaListener(topics = "${notification.kafka.topics.sla-events}", groupId = "${spring.kafka.consumer.group-id}")
    public void consume(String payload) {
        notificationProjectionService.processRawSlaEvent(payload);
    }
}
