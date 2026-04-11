package com.pranav.apigateway.service;

import com.pranav.apigateway.exception.DownstreamServiceException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

@Service
public class GatewayCircuitBreaker {

    private final Map<String, CircuitState> states = new ConcurrentHashMap<>();
    private final int failureThreshold;
    private final long openDurationMs;
    private final Clock clock;

    @Autowired
    public GatewayCircuitBreaker(@Value("${gateway.circuit-breaker.failure-threshold:3}") int failureThreshold,
                                 @Value("${gateway.circuit-breaker.open-duration-ms:30000}") long openDurationMs) {
        this(failureThreshold, openDurationMs, Clock.systemUTC());
    }

    GatewayCircuitBreaker(int failureThreshold, long openDurationMs, Clock clock) {
        this.failureThreshold = Math.max(1, failureThreshold);
        this.openDurationMs = Math.max(1000, openDurationMs);
        this.clock = clock;
    }

    public <T> T execute(String downstreamName, Supplier<T> action) {
        CircuitState state = states.computeIfAbsent(downstreamName, ignored -> new CircuitState());
        if (state.isOpen(now(), openDurationMs)) {
            throw new DownstreamServiceException(
                    "Downstream circuit is open for " + downstreamName,
                    "CIRCUIT_OPEN",
                    null
            );
        }

        try {
            T result = action.get();
            state.recordSuccess();
            return result;
        } catch (RuntimeException ex) {
            state.recordFailure(now(), failureThreshold);
            throw ex;
        }
    }

    private Instant now() {
        return Instant.now(clock);
    }

    private static final class CircuitState {
        private int consecutiveFailures;
        private Instant openedAt;

        synchronized boolean isOpen(Instant now, long openDurationMs) {
            if (openedAt == null) {
                return false;
            }
            if (openedAt.plusMillis(openDurationMs).isBefore(now)) {
                openedAt = null;
                consecutiveFailures = 0;
                return false;
            }
            return true;
        }

        synchronized void recordSuccess() {
            consecutiveFailures = 0;
            openedAt = null;
        }

        synchronized void recordFailure(Instant now, int failureThreshold) {
            consecutiveFailures++;
            if (consecutiveFailures >= failureThreshold) {
                openedAt = now;
            }
        }
    }
}
