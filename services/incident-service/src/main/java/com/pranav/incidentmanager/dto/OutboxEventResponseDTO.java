package com.pranav.incidentmanager.dto;

import java.time.LocalDateTime;

public class OutboxEventResponseDTO {

    private Long id;
    private String aggregateType;
    private Long aggregateId;
    private String eventType;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime publishedAt;
    private LocalDateTime nextAttemptAt;
    private Integer retryCount;
    private String lastError;

    public OutboxEventResponseDTO(Long id,
                                  String aggregateType,
                                  Long aggregateId,
                                  String eventType,
                                  String status,
                                  LocalDateTime createdAt,
                                  LocalDateTime publishedAt,
                                  LocalDateTime nextAttemptAt,
                                  Integer retryCount,
                                  String lastError) {
        this.id = id;
        this.aggregateType = aggregateType;
        this.aggregateId = aggregateId;
        this.eventType = eventType;
        this.status = status;
        this.createdAt = createdAt;
        this.publishedAt = publishedAt;
        this.nextAttemptAt = nextAttemptAt;
        this.retryCount = retryCount;
        this.lastError = lastError;
    }

    public Long getId() { return id; }
    public String getAggregateType() { return aggregateType; }
    public Long getAggregateId() { return aggregateId; }
    public String getEventType() { return eventType; }
    public String getStatus() { return status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getPublishedAt() { return publishedAt; }
    public LocalDateTime getNextAttemptAt() { return nextAttemptAt; }
    public Integer getRetryCount() { return retryCount; }
    public String getLastError() { return lastError; }
}
