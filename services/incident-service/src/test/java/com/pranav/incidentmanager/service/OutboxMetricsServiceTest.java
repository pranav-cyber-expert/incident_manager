package com.pranav.incidentmanager.service;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class OutboxMetricsServiceTest {

    @Test
    void shouldRecordPublishAndFailureMetrics() {
        SimpleMeterRegistry meterRegistry = new SimpleMeterRegistry();
        OutboxMetricsService metricsService = new OutboxMetricsService(meterRegistry);

        metricsService.recordPublished("CASE_CREATED", 2_000_000);
        metricsService.recordFailed("CASE_CREATED");

        assertThat(meterRegistry.get("ims_outbox_published_total")
                .tag("event_type", "CASE_CREATED")
                .counter()
                .count()).isEqualTo(1.0);

        assertThat(meterRegistry.get("ims_outbox_publish_failed_total")
                .tag("event_type", "CASE_CREATED")
                .counter()
                .count()).isEqualTo(1.0);

        assertThat(meterRegistry.get("ims_outbox_publish_duration")
                .tag("event_type", "CASE_CREATED")
                .timer()
                .count()).isEqualTo(1L);
    }
}
