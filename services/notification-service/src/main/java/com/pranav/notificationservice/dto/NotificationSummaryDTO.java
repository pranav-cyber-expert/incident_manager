package com.pranav.notificationservice.dto;

public class NotificationSummaryDTO {

    private long totalNotifications;
    private long pendingNotifications;
    private long retryNotifications;
    private long sentNotifications;
    private long failedNotifications;
    private long deadLetterNotifications;

    public NotificationSummaryDTO(long totalNotifications,
                                  long pendingNotifications,
                                  long retryNotifications,
                                  long sentNotifications,
                                  long failedNotifications,
                                  long deadLetterNotifications) {
        this.totalNotifications = totalNotifications;
        this.pendingNotifications = pendingNotifications;
        this.retryNotifications = retryNotifications;
        this.sentNotifications = sentNotifications;
        this.failedNotifications = failedNotifications;
        this.deadLetterNotifications = deadLetterNotifications;
    }

    public long getTotalNotifications() { return totalNotifications; }
    public long getPendingNotifications() { return pendingNotifications; }
    public long getRetryNotifications() { return retryNotifications; }
    public long getSentNotifications() { return sentNotifications; }
    public long getFailedNotifications() { return failedNotifications; }
    public long getDeadLetterNotifications() { return deadLetterNotifications; }
}
