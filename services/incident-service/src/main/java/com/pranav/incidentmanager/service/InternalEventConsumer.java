package com.pranav.incidentmanager.service;

import com.pranav.incidentmanager.dto.IncidentEventPayloadDTO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class InternalEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(InternalEventConsumer.class);
    private static final String SUPPORTED_SCHEMA_VERSION = "v1";

    @Async
    public void processIncidentEvent(IncidentEventPayloadDTO payload) {
        MDC.put("correlationId", payload.getCorrelationId());
        if (!SUPPORTED_SCHEMA_VERSION.equals(payload.getSchemaVersion())) {
            try {
                throw new IllegalArgumentException("Unsupported incident event schema version: " + payload.getSchemaVersion());
            } finally {
                MDC.remove("correlationId");
            }
        }
        log.info("Processed internal incident event {} for case {}", payload.getEventType(), payload.getCaseId());
        // Placeholder for future projection, notification fanout, and analytics consumers.
        // We keep this hook async now so microservice extraction later has a clear boundary.
        MDC.remove("correlationId");
    }
}
