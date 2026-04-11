package com.pranav.notificationservice.entity;

public enum NotificationDeliveryStatus {
    PENDING,
    RETRY,
    SENT,
    FAILED,
    DEAD_LETTER
}
