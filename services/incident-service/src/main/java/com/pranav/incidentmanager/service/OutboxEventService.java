package com.pranav.incidentmanager.service;

import com.pranav.incidentmanager.dto.OutboxEventResponseDTO;
import com.pranav.incidentmanager.entity.OutboxEvent;
import com.pranav.incidentmanager.entity.OutboxAggregateType;
import com.pranav.incidentmanager.entity.OutboxEventStatus;
import com.pranav.incidentmanager.repository.OutboxEventRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class OutboxEventService {

    private static final int MAX_RETRIES = 5;

    private final OutboxEventRepository outboxEventRepository;

    public OutboxEventService(OutboxEventRepository outboxEventRepository) {
        this.outboxEventRepository = outboxEventRepository;
    }

    public void createEvent(OutboxAggregateType aggregateType, Long aggregateId, String eventType, String payload) {
        OutboxEvent event = new OutboxEvent();
        event.setAggregateType(aggregateType);
        event.setAggregateId(aggregateId);
        event.setEventType(eventType);
        event.setPayload(payload);
        event.setStatus(OutboxEventStatus.PENDING);
        event.setCreatedAt(LocalDateTime.now());
        event.setNextAttemptAt(LocalDateTime.now());
        event.setRetryCount(0);
        outboxEventRepository.save(event);
    }

    public List<OutboxEvent> getPendingEvents() {
        return outboxEventRepository.findTop50ByStatusAndNextAttemptAtLessThanEqualOrderByCreatedAtAsc(
                OutboxEventStatus.PENDING,
                LocalDateTime.now()
        );
    }

    public void markPublished(OutboxEvent event) {
        event.setStatus(OutboxEventStatus.PUBLISHED);
        event.setPublishedAt(LocalDateTime.now());
        event.setNextAttemptAt(null);
        event.setLastError(null);
        outboxEventRepository.save(event);
    }

    public void markFailed(OutboxEvent event, Exception ex) {
        int nextRetryCount = (event.getRetryCount() == null ? 0 : event.getRetryCount()) + 1;
        event.setRetryCount(nextRetryCount);
        event.setLastError(ex.getMessage());

        if (nextRetryCount >= MAX_RETRIES) {
            event.setStatus(OutboxEventStatus.DEAD_LETTER);
            event.setNextAttemptAt(null);
        } else {
            event.setStatus(OutboxEventStatus.PENDING);
            event.setNextAttemptAt(LocalDateTime.now().plusMinutes(computeBackoffMinutes(nextRetryCount)));
        }

        outboxEventRepository.save(event);
    }

    public long countPending() {
        return outboxEventRepository.countByStatus(OutboxEventStatus.PENDING);
    }

    public long countFailed() {
        return outboxEventRepository.countByStatus(OutboxEventStatus.FAILED);
    }

    public long countDeadLetter() {
        return outboxEventRepository.countByStatus(OutboxEventStatus.DEAD_LETTER);
    }

    public List<OutboxEventResponseDTO> getAll() {
        return outboxEventRepository.findAll()
                .stream()
                .map(event -> new OutboxEventResponseDTO(
                        event.getId(),
                        event.getAggregateType().name(),
                        event.getAggregateId(),
                        event.getEventType(),
                        event.getStatus().name(),
                        event.getCreatedAt(),
                        event.getPublishedAt(),
                        event.getNextAttemptAt(),
                        event.getRetryCount(),
                        event.getLastError()
                ))
                .toList();
    }

    private long computeBackoffMinutes(int retryCount) {
        return switch (retryCount) {
            case 1 -> 1;
            case 2 -> 2;
            case 3 -> 5;
            case 4 -> 10;
            default -> 15;
        };
    }
}
