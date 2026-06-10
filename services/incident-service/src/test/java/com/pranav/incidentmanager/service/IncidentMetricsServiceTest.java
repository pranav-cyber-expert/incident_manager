package com.pranav.incidentmanager.service;

import com.pranav.incidentmanager.entity.CaseSeverity;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class IncidentMetricsServiceTest {

    @Test
    void shouldRecordIncidentCreationMetrics() {
        SimpleMeterRegistry meterRegistry = new SimpleMeterRegistry();
        IncidentMetricsService metricsService = new IncidentMetricsService(meterRegistry);

        metricsService.recordCaseCreated(CaseSeverity.HIGH, true, 1_000_000);

        assertThat(meterRegistry.get("ims_incident_created_total")
                .tag("severity", "HIGH")
                .tag("major_incident", "true")
                .counter()
                .count()).isEqualTo(1.0);

        assertThat(meterRegistry.get("ims_incident_create_duration")
                .timer()
                .count()).isEqualTo(1L);
    }
}
