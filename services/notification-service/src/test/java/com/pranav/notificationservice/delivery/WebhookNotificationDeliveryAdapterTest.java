package com.pranav.notificationservice.delivery;

import com.pranav.notificationservice.entity.NotificationRecord;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class WebhookNotificationDeliveryAdapterTest {

    @Test
    void shouldRejectWebhookPayloadThatIsTooLarge() {
        WebhookNotificationProperties properties = new WebhookNotificationProperties();
        properties.setEnabled(false);
        properties.setMaxPayloadLength(5);
        WebhookNotificationDeliveryAdapter adapter = new WebhookNotificationDeliveryAdapter(
                properties,
                RestClient.builder()
        );
        NotificationRecord record = new NotificationRecord();
        record.setRecipient("WEBHOOK_TARGET");
        record.setMessage("too-long-message");

        assertThatThrownBy(() -> adapter.deliver(record))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Webhook payload too large");
    }
}
