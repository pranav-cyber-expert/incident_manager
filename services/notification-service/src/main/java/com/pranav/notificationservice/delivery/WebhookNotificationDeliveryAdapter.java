package com.pranav.notificationservice.delivery;

import com.pranav.notificationservice.entity.NotificationChannel;
import com.pranav.notificationservice.entity.NotificationRecord;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Map;

@Component
public class WebhookNotificationDeliveryAdapter implements NotificationDeliveryAdapter {

    private final WebhookNotificationProperties properties;
    private final RestClient restClient;

    public WebhookNotificationDeliveryAdapter(WebhookNotificationProperties properties,
                                              RestClient.Builder restClientBuilder) {
        this.properties = properties;
        this.restClient = restClientBuilder.build();
    }

    @Override
    public NotificationChannel channel() {
        return NotificationChannel.WEBHOOK;
    }

    @Override
    public void deliver(NotificationRecord record) {
        if (record.getRecipient() == null || record.getRecipient().isBlank()) {
            throw new IllegalStateException("Recipient is required");
        }
        if (record.getMessage() != null && record.getMessage().length() > properties.getMaxPayloadLength()) {
            throw new IllegalStateException("Webhook payload too large");
        }
        if (!properties.isEnabled()) {
            return;
        }
        if (properties.getEndpointUrl() == null || properties.getEndpointUrl().isBlank()) {
            throw new IllegalStateException("Webhook endpoint URL is required when webhook delivery is enabled");
        }

        restClient.post()
                .uri(properties.getEndpointUrl())
                .body(Map.of(
                        "notificationId", record.getId(),
                        "caseId", record.getCaseId(),
                        "eventType", record.getEventType(),
                        "recipient", record.getRecipient(),
                        "message", record.getMessage()
                ))
                .retrieve()
                .toBodilessEntity();
    }
}
