package com.pranav.notificationservice.delivery;

import com.pranav.notificationservice.entity.NotificationChannel;
import com.pranav.notificationservice.entity.NotificationRecord;

public interface NotificationDeliveryAdapter {
    NotificationChannel channel();
    void deliver(NotificationRecord record);
}
