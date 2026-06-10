package com.pranav.apigateway.service;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

@Service
public class GatewayMetricsService {

    private final MeterRegistry meterRegistry;

    public GatewayMetricsService(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
    }

    public void recordSuccess(String downstream, String method, long durationNanos) {
        Counter.builder("ims_gateway_downstream_requests_total")
                .description("Total successful downstream gateway calls")
                .tag("downstream", downstream)
                .tag("method", method)
                .tag("outcome", "SUCCESS")
                .tag("reason", "NONE")
                .register(meterRegistry)
                .increment();

        Timer.builder("ims_gateway_downstream_latency")
                .description("Latency of downstream gateway calls")
                .tag("downstream", downstream)
                .tag("method", method)
                .register(meterRegistry)
                .record(durationNanos, TimeUnit.NANOSECONDS);
    }

    public void recordFailure(String downstream, String method, String reason, long durationNanos) {
        Counter.builder("ims_gateway_downstream_requests_total")
                .description("Total downstream gateway calls")
                .tag("downstream", downstream)
                .tag("method", method)
                .tag("outcome", "FAILURE")
                .tag("reason", sanitizeReason(reason))
                .register(meterRegistry)
                .increment();

        Timer.builder("ims_gateway_downstream_latency")
                .description("Latency of downstream gateway calls")
                .tag("downstream", downstream)
                .tag("method", method)
                .register(meterRegistry)
                .record(durationNanos, TimeUnit.NANOSECONDS);
    }

    private String sanitizeReason(String reason) {
        return (reason == null || reason.isBlank()) ? "UNKNOWN" : reason;
    }
}
