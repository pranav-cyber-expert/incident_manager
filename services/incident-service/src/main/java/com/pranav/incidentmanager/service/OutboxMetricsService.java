package com.pranav.incidentmanager.service;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

@Service
public class OutboxMetricsService {

    private final MeterRegistry meterRegistry;

    public OutboxMetricsService(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
    }

    public void recordPublished(String eventType, long durationNanos) {
        Counter.builder("ims_outbox_published_total")
                .description("Total successfully published outbox events")
                .tag("event_type", eventType)
                .register(meterRegistry)
                .increment();

        Timer.builder("ims_outbox_publish_duration")
                .description("Time spent publishing outbox events")
                .tag("event_type", eventType)
                .register(meterRegistry)
                .record(durationNanos, TimeUnit.NANOSECONDS);
    }

    public void recordFailed(String eventType) {
        Counter.builder("ims_outbox_publish_failed_total")
                .description("Total failed outbox publish attempts")
                .tag("event_type", eventType)
                .register(meterRegistry)
                .increment();
    }
}
