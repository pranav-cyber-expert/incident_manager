package com.pranav.apigateway.service;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class GatewayMetricsServiceTest {

    @Test
    void shouldRecordSuccessAndFailureMetrics() {
        SimpleMeterRegistry meterRegistry = new SimpleMeterRegistry();
        GatewayMetricsService metricsService = new GatewayMetricsService(meterRegistry);

        metricsService.recordSuccess("reporting-service", "GET", 1_000_000);
        metricsService.recordFailure("reporting-service", "GET", "DownstreamServiceException", 2_000_000);

        assertThat(meterRegistry.get("ims_gateway_downstream_requests_total")
                .tag("downstream", "reporting-service")
                .tag("method", "GET")
                .tag("outcome", "SUCCESS")
                .tag("reason", "NONE")
                .counter()
                .count()).isEqualTo(1.0);

        assertThat(meterRegistry.get("ims_gateway_downstream_requests_total")
                .tag("downstream", "reporting-service")
                .tag("method", "GET")
                .tag("outcome", "FAILURE")
                .tag("reason", "DownstreamServiceException")
                .counter()
                .count()).isEqualTo(1.0);

        assertThat(meterRegistry.get("ims_gateway_downstream_latency")
                .tag("downstream", "reporting-service")
                .tag("method", "GET")
                .timer()
                .count()).isEqualTo(2L);
    }
}
