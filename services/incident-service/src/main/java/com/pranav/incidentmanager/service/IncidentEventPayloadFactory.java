package com.pranav.incidentmanager.service;

import com.pranav.incidentmanager.dto.IncidentEventPayloadDTO;
import com.pranav.incidentmanager.entity.Case;
import com.pranav.incidentmanager.entity.OutboxAggregateType;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.UUID;

@Component
public class IncidentEventPayloadFactory {

    private static final String SCHEMA_VERSION = "v1";
    private static final String PRODUCER = "incident-service";

    public IncidentEventPayloadDTO build(String eventType, Case incident) {
        return new IncidentEventPayloadDTO(
                SCHEMA_VERSION,
                PRODUCER,
                UUID.randomUUID().toString(),
                resolveCorrelationId(),
                OutboxAggregateType.CASE.name(),
                eventType,
                incident.getId(),
                incident.getTitle(),
                incident.getSeverity().name(),
                incident.getImpact().name(),
                incident.getUrgency().name(),
                incident.getPriority().name(),
                incident.getStatus().name(),
                incident.getSlaStatus().name(),
                incident.getAckSlaDueAt(),
                incident.getAckSlaStatus() != null ? incident.getAckSlaStatus().name() : null,
                incident.getSlaTargetMinutes(),
                incident.getSlaDueAt(),
                incident.getSlaPausedAt(),
                incident.getTotalPausedMinutes(),
                incident.getSlaPauseReason(),
                Boolean.TRUE.equals(incident.getMajorIncident()),
                incident.getAssignmentGroupId(),
                incident.getAssignmentGroupName(),
                incident.getAssigneeId(),
                incident.getAssigneeEmail(),
                incident.getCreatedAt(),
                incident.getAcknowledgedAt(),
                incident.getResolvedAt(),
                incident.getClosedAt(),
                incident.getDeletedAt(),
                incident.getDeletedBy(),
                incident.getDeletionReason(),
                LocalDateTime.now()
        );
    }

    private String resolveCorrelationId() {
        String correlationId = MDC.get("correlationId");
        return correlationId != null && !correlationId.isBlank() ? correlationId : UUID.randomUUID().toString();
    }
}
