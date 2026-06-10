package com.pranav.incidentmanager.service;

import com.pranav.incidentmanager.entity.CaseSeverity;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

@Service
public class IncidentMetricsService {

    private final MeterRegistry meterRegistry;

    public IncidentMetricsService(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
    }

    public void recordCaseCreated(CaseSeverity severity, boolean majorIncident, long durationNanos) {
        Counter.builder("ims_incident_created_total")
                .description("Total incidents created")
                .tag("severity", severity.name())
                .tag("major_incident", Boolean.toString(majorIncident))
                .register(meterRegistry)
                .increment();

        Timer.builder("ims_incident_create_duration")
                .description("Time spent creating incidents")
                .register(meterRegistry)
                .record(durationNanos, TimeUnit.NANOSECONDS);
    }
}
