package com.pranav.notificationservice.dto;

import java.time.LocalDateTime;

public class NotificationRecordResponseDTO {

    private Long id;
    private Long caseId;
    private String eventType;
    private String channel;
    private String deliveryStatus;
    private String recipient;
    private String message;
    private Integer retryCount;
    private LocalDateTime createdAt;
    private LocalDateTime nextAttemptAt;
    private LocalDateTime lastAttemptAt;
    private LocalDateTime deliveredAt;
    private String lastError;

    public NotificationRecordResponseDTO(Long id,
                                         Long caseId,
                                         String eventType,
                                         String channel,
                                         String deliveryStatus,
                                         String recipient,
                                         String message,
                                         Integer retryCount,
                                         LocalDateTime createdAt,
                                         LocalDateTime nextAttemptAt,
                                         LocalDateTime lastAttemptAt,
                                         LocalDateTime deliveredAt,
                                         String lastError) {
        this.id = id;
        this.caseId = caseId;
        this.eventType = eventType;
        this.channel = channel;
        this.deliveryStatus = deliveryStatus;
        this.recipient = recipient;
        this.message = message;
        this.retryCount = retryCount;
        this.createdAt = createdAt;
        this.nextAttemptAt = nextAttemptAt;
        this.lastAttemptAt = lastAttemptAt;
        this.deliveredAt = deliveredAt;
        this.lastError = lastError;
    }

    public Long getId() { return id; }
    public Long getCaseId() { return caseId; }
    public String getEventType() { return eventType; }
    public String getChannel() { return channel; }
    public String getDeliveryStatus() { return deliveryStatus; }
    public String getRecipient() { return recipient; }
    public String getMessage() { return message; }
    public Integer getRetryCount() { return retryCount; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getNextAttemptAt() { return nextAttemptAt; }
    public LocalDateTime getLastAttemptAt() { return lastAttemptAt; }
    public LocalDateTime getDeliveredAt() { return deliveredAt; }
    public String getLastError() { return lastError; }
}
