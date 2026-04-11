package com.pranav.notificationservice.delivery;

import com.pranav.notificationservice.entity.NotificationChannel;
import com.pranav.notificationservice.entity.NotificationRecord;
import org.springframework.stereotype.Component;

@Component
public class InAppNotificationDeliveryAdapter implements NotificationDeliveryAdapter {

    @Override
    public NotificationChannel channel() {
        return NotificationChannel.IN_APP;
    }

    @Override
    public void deliver(NotificationRecord record) {
        if (record.getRecipient() == null || record.getRecipient().isBlank()) {
            throw new IllegalStateException("Recipient is required");
        }
    }
}
