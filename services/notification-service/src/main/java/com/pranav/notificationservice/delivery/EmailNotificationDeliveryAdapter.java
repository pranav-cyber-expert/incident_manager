package com.pranav.notificationservice.delivery;

import com.pranav.notificationservice.entity.NotificationChannel;
import com.pranav.notificationservice.entity.NotificationRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class EmailNotificationDeliveryAdapter implements NotificationDeliveryAdapter {

    private static final Logger log = LoggerFactory.getLogger(EmailNotificationDeliveryAdapter.class);

    private final EmailNotificationProperties properties;

    public EmailNotificationDeliveryAdapter(EmailNotificationProperties properties) {
        this.properties = properties;
    }

    @Override
    public NotificationChannel channel() {
        return NotificationChannel.EMAIL;
    }

    @Override
    public void deliver(NotificationRecord record) {
        if (record.getRecipient() == null || record.getRecipient().isBlank()) {
            throw new IllegalStateException("Recipient is required");
        }
        if (!properties.isEnabled()) {
            log.info("Email delivery disabled; simulated email from {} to {} for notification {}",
                    properties.getFromAddress(),
                    record.getRecipient(),
                    record.getId());
            return;
        }

        // Real SMTP or provider integration belongs here once provider credentials are configured.
        log.info("Email delivery adapter accepted notification {} for recipient {}", record.getId(), record.getRecipient());
    }
}
