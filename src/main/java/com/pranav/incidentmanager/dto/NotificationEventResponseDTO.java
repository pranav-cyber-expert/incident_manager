package com.pranav.incidentmanager.dto;

import java.time.LocalDateTime;

public class NotificationEventResponseDTO {

    private Long id;
    private Long caseId;
    private String eventType;
    private String channel;
    private String status;
    private String recipient;
    private String message;
    private LocalDateTime createdAt;
    private LocalDateTime processedAt;

    public NotificationEventResponseDTO(Long id,
                                        Long caseId,
                                        String eventType,
                                        String channel,
                                        String status,
                                        String recipient,
                                        String message,
                                        LocalDateTime createdAt,
                                        LocalDateTime processedAt) {
        this.id = id;
        this.caseId = caseId;
        this.eventType = eventType;
        this.channel = channel;
        this.status = status;
        this.recipient = recipient;
        this.message = message;
        this.createdAt = createdAt;
        this.processedAt = processedAt;
    }

    public Long getId() {
        return id;
    }

    public Long getCaseId() {
        return caseId;
    }

    public String getEventType() {
        return eventType;
    }

    public String getChannel() {
        return channel;
    }

    public String getStatus() {
        return status;
    }

    public String getRecipient() {
        return recipient;
    }

    public String getMessage() {
        return message;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getProcessedAt() {
        return processedAt;
    }
}
