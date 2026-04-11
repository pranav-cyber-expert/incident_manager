package com.pranav.apigateway.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pranav.apigateway.dto.GatewayErrorResponseDTO;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 20)
public class GatewayRateLimitFilter extends OncePerRequestFilter {

    private final Map<String, RateLimitBucket> buckets = new ConcurrentHashMap<>();
    private final ObjectMapper objectMapper;
    private final boolean enabled;
    private final int requestsPerMinute;

    public GatewayRateLimitFilter(ObjectMapper objectMapper,
                                  @Value("${gateway.rate-limit.enabled:true}") boolean enabled,
                                  @Value("${gateway.rate-limit.requests-per-minute:120}") int requestsPerMinute) {
        this.objectMapper = objectMapper;
        this.enabled = enabled;
        this.requestsPerMinute = Math.max(1, requestsPerMinute);
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !enabled || !request.getRequestURI().startsWith("/gateway/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        long currentMinute = System.currentTimeMillis() / 60_000;
        String key = clientKey(request);
        RateLimitBucket bucket = buckets.compute(key, (ignored, existing) -> {
            if (existing == null || existing.windowMinute != currentMinute) {
                return new RateLimitBucket(currentMinute);
            }
            return existing;
        });

        pruneOldBuckets(currentMinute);

        if (bucket.requests.incrementAndGet() > requestsPerMinute) {
            writeRateLimitedResponse(response);
            return;
        }

        filterChain.doFilter(request, response);
    }

    private String clientKey(HttpServletRequest request) {
        String forwardedFor = request.getHeader("X-Forwarded-For");
        if (forwardedFor != null && !forwardedFor.isBlank()) {
            return forwardedFor.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

    private void pruneOldBuckets(long currentMinute) {
        buckets.entrySet().removeIf(entry -> entry.getValue().windowMinute < currentMinute - 1);
    }

    private void writeRateLimitedResponse(HttpServletResponse response) throws IOException {
        response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setHeader("Retry-After", "60");
        GatewayErrorResponseDTO body = new GatewayErrorResponseDTO(
                "RATE_LIMIT_EXCEEDED",
                "Too many gateway requests. Please retry later.",
                null,
                MDC.get("correlationId"),
                LocalDateTime.now()
        );
        objectMapper.writeValue(response.getWriter(), body);
    }

    private static final class RateLimitBucket {
        private final long windowMinute;
        private final AtomicInteger requests = new AtomicInteger();

        private RateLimitBucket(long windowMinute) {
            this.windowMinute = windowMinute;
        }
    }
}
