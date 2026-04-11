package com.pranav.notificationservice.delivery;

import com.pranav.notificationservice.entity.NotificationChannel;
import com.pranav.notificationservice.entity.NotificationRecord;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class NotificationDeliveryRouterTest {

    @Test
    void shouldRouteToMatchingChannelAdapter() {
        AtomicBoolean delivered = new AtomicBoolean(false);
        NotificationDeliveryAdapter adapter = new NotificationDeliveryAdapter() {
            @Override
            public NotificationChannel channel() {
                return NotificationChannel.EMAIL;
            }

            @Override
            public void deliver(NotificationRecord record) {
                delivered.set(true);
            }
        };
        NotificationDeliveryRouter router = new NotificationDeliveryRouter(List.of(adapter));
        NotificationRecord record = new NotificationRecord();
        record.setChannel(NotificationChannel.EMAIL);

        router.deliver(record);

        assertThat(delivered).isTrue();
    }

    @Test
    void shouldFailWhenChannelHasNoAdapter() {
        NotificationDeliveryRouter router = new NotificationDeliveryRouter(List.of());
        NotificationRecord record = new NotificationRecord();
        record.setChannel(NotificationChannel.WEBHOOK);

        assertThatThrownBy(() -> router.deliver(record))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("No notification adapter configured");
    }
}
