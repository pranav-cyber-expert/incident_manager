package com.pranav.notificationservice.delivery;

import com.pranav.notificationservice.entity.NotificationChannel;
import com.pranav.notificationservice.entity.NotificationRecord;
import org.springframework.stereotype.Component;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Component
public class NotificationDeliveryRouter {

    private final Map<NotificationChannel, NotificationDeliveryAdapter> adapters = new EnumMap<>(NotificationChannel.class);

    public NotificationDeliveryRouter(List<NotificationDeliveryAdapter> adapters) {
        for (NotificationDeliveryAdapter adapter : adapters) {
            this.adapters.put(adapter.channel(), adapter);
        }
    }

    public void deliver(NotificationRecord record) {
        NotificationDeliveryAdapter adapter = adapters.get(record.getChannel());
        if (adapter == null) {
            throw new IllegalStateException("No notification adapter configured for channel " + record.getChannel());
        }
        adapter.deliver(record);
    }
}
