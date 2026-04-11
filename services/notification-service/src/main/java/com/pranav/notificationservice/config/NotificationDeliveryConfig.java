package com.pranav.notificationservice.config;

import com.pranav.notificationservice.delivery.EmailNotificationProperties;
import com.pranav.notificationservice.delivery.WebhookNotificationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
@EnableConfigurationProperties({
        EmailNotificationProperties.class,
        WebhookNotificationProperties.class
})
public class NotificationDeliveryConfig {

    @Bean
    public RestClient.Builder restClientBuilder() {
        return RestClient.builder();
    }
}
