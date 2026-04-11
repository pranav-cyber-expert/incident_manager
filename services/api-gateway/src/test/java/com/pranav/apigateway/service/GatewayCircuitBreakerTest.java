package com.pranav.apigateway.service;

import com.pranav.apigateway.exception.DownstreamServiceException;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GatewayCircuitBreakerTest {

    @Test
    void shouldOpenCircuitAfterConfiguredFailures() {
        GatewayCircuitBreaker circuitBreaker = new GatewayCircuitBreaker(
                2,
                30_000,
                Clock.fixed(Instant.parse("2026-04-08T00:00:00Z"), ZoneOffset.UTC)
        );

        assertThatThrownBy(() -> circuitBreaker.execute("reporting-service", () -> {
            throw new DownstreamServiceException("failed", null, null);
        })).isInstanceOf(DownstreamServiceException.class);

        assertThatThrownBy(() -> circuitBreaker.execute("reporting-service", () -> {
            throw new DownstreamServiceException("failed again", null, null);
        })).isInstanceOf(DownstreamServiceException.class);

        assertThatThrownBy(() -> circuitBreaker.execute("reporting-service", () -> "ok"))
                .isInstanceOf(DownstreamServiceException.class)
                .hasMessageContaining("circuit is open");
    }

    @Test
    void shouldResetFailuresAfterSuccess() {
        GatewayCircuitBreaker circuitBreaker = new GatewayCircuitBreaker(
                2,
                30_000,
                Clock.fixed(Instant.parse("2026-04-08T00:00:00Z"), ZoneOffset.UTC)
        );

        assertThatThrownBy(() -> circuitBreaker.execute("sla-service", () -> {
            throw new DownstreamServiceException("failed", null, null);
        })).isInstanceOf(DownstreamServiceException.class);

        assertThatCode(() -> circuitBreaker.execute("sla-service", () -> "ok"))
                .doesNotThrowAnyException();

        assertThatThrownBy(() -> circuitBreaker.execute("sla-service", () -> {
            throw new DownstreamServiceException("failed again", null, null);
        })).isInstanceOf(DownstreamServiceException.class);

        assertThatCode(() -> circuitBreaker.execute("sla-service", () -> "ok"))
                .doesNotThrowAnyException();
    }
}
