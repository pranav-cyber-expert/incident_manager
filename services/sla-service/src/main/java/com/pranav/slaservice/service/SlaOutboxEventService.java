package com.pranav.slaservice.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pranav.slaservice.dto.SlaStatusChangedEventDTO;
import com.pranav.slaservice.entity.IncidentSlaProjection;
import com.pranav.slaservice.entity.SlaOutboxEvent;
import com.pranav.slaservice.entity.SlaOutboxEventStatus;
import com.pranav.slaservice.entity.SlaProjectionStatus;
import com.pranav.slaservice.repository.SlaOutboxEventRepository;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class SlaOutboxEventService {

    private static final int MAX_RETRY_COUNT = 5;

    private final SlaOutboxEventRepository repository;
    private final ObjectMapper objectMapper;

    public SlaOutboxEventService(SlaOutboxEventRepository repository, ObjectMapper objectMapper) {
        this.repository = repository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public void captureStatusChanged(IncidentSlaProjection incident,
                                     SlaProjectionStatus previousStatus,
                                     SlaProjectionStatus currentStatus) {
        if (previousStatus == null || currentStatus == null || previousStatus == currentStatus) {
            return;
        }

        SlaStatusChangedEventDTO payload = new SlaStatusChangedEventDTO();
        payload.setSchemaVersion("v1");
        payload.setEventId(UUID.randomUUID().toString());
        payload.setProducer("sla-service");
        payload.setAggregateType("SLA");
        payload.setEventType("SLA_" + currentStatus.name());
        payload.setCaseId(incident.getCaseId());
        payload.setTitle(incident.getTitle());
        payload.setSeverity(incident.getSeverity());
        payload.setIncidentStatus(incident.getStatus());
        payload.setPreviousSlaStatus(previousStatus.name());
        payload.setCurrentSlaStatus(currentStatus.name());
        payload.setSlaDueAt(incident.getSlaDueAt());
        payload.setAssignmentGroupName(incident.getAssignmentGroupName());
        payload.setAssigneeId(incident.getAssigneeId());
        payload.setAssigneeEmail(incident.getAssigneeEmail());
        payload.setOccurredAt(LocalDateTime.now());
        payload.setCorrelationId(MDC.get("correlationId"));

        SlaOutboxEvent outboxEvent = new SlaOutboxEvent();
        outboxEvent.setCaseId(incident.getCaseId());
        outboxEvent.setEventType(payload.getEventType());
        outboxEvent.setPayload(toJson(payload));
        repository.save(outboxEvent);
    }

    public List<SlaOutboxEvent> findPublishableEvents() {
        return repository.findTop25ByStatusAndNextAttemptAtLessThanEqualOrderByCreatedAt(
                SlaOutboxEventStatus.PENDING,
                LocalDateTime.now()
        );
    }

    @Transactional
    public void markPublished(SlaOutboxEvent event) {
        event.setStatus(SlaOutboxEventStatus.PUBLISHED);
        event.setPublishedAt(LocalDateTime.now());
        event.setLastError(null);
        repository.save(event);
    }

    @Transactional
    public void markFailed(SlaOutboxEvent event, Exception ex) {
        int retryCount = event.getRetryCount() + 1;
        event.setRetryCount(retryCount);
        event.setLastError(ex.getMessage());

        if (retryCount >= MAX_RETRY_COUNT) {
            event.setStatus(SlaOutboxEventStatus.DEAD_LETTER);
        } else {
            event.setStatus(SlaOutboxEventStatus.PENDING);
            event.setNextAttemptAt(LocalDateTime.now().plusMinutes(retryCount * 2L));
        }

        repository.save(event);
    }

    private String toJson(SlaStatusChangedEventDTO payload) {
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to serialize SLA status event", ex);
        }
    }
}
