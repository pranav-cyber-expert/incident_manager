package com.pranav.slaservice.dto;

import java.time.LocalDateTime;

public class SlaIncidentResponseDTO {

    private Long caseId;
    private String title;
    private String severity;
    private String status;
    private String computedStatus;
    private Integer slaTargetMinutes;
    private Integer warningThresholdPercent;
    private LocalDateTime slaDueAt;
    private LocalDateTime slaPausedAt;
    private Long totalPausedMinutes;
    private String slaPauseReason;
    private String assignmentGroupName;
    private Long assigneeId;
    private String assigneeEmail;
    private LocalDateTime createdAt;
    private LocalDateTime closedAt;
    private LocalDateTime lastEventAt;
    private String lastEventType;
    private Long remainingMinutes;
    private Long overdueMinutes;

    public SlaIncidentResponseDTO(Long caseId,
                                  String title,
                                  String severity,
                                  String status,
                                  String computedStatus,
                                  Integer slaTargetMinutes,
                                  Integer warningThresholdPercent,
                                  LocalDateTime slaDueAt,
                                  LocalDateTime slaPausedAt,
                                  Long totalPausedMinutes,
                                  String slaPauseReason,
                                  String assignmentGroupName,
                                  Long assigneeId,
                                  String assigneeEmail,
                                  LocalDateTime createdAt,
                                  LocalDateTime closedAt,
                                  LocalDateTime lastEventAt,
                                  String lastEventType,
                                  Long remainingMinutes,
                                  Long overdueMinutes) {
        this.caseId = caseId;
        this.title = title;
        this.severity = severity;
        this.status = status;
        this.computedStatus = computedStatus;
        this.slaTargetMinutes = slaTargetMinutes;
        this.warningThresholdPercent = warningThresholdPercent;
        this.slaDueAt = slaDueAt;
        this.slaPausedAt = slaPausedAt;
        this.totalPausedMinutes = totalPausedMinutes;
        this.slaPauseReason = slaPauseReason;
        this.assignmentGroupName = assignmentGroupName;
        this.assigneeId = assigneeId;
        this.assigneeEmail = assigneeEmail;
        this.createdAt = createdAt;
        this.closedAt = closedAt;
        this.lastEventAt = lastEventAt;
        this.lastEventType = lastEventType;
        this.remainingMinutes = remainingMinutes;
        this.overdueMinutes = overdueMinutes;
    }

    public Long getCaseId() { return caseId; }
    public String getTitle() { return title; }
    public String getSeverity() { return severity; }
    public String getStatus() { return status; }
    public String getComputedStatus() { return computedStatus; }
    public Integer getSlaTargetMinutes() { return slaTargetMinutes; }
    public Integer getWarningThresholdPercent() { return warningThresholdPercent; }
    public LocalDateTime getSlaDueAt() { return slaDueAt; }
    public LocalDateTime getSlaPausedAt() { return slaPausedAt; }
    public Long getTotalPausedMinutes() { return totalPausedMinutes; }
    public String getSlaPauseReason() { return slaPauseReason; }
    public String getAssignmentGroupName() { return assignmentGroupName; }
    public Long getAssigneeId() { return assigneeId; }
    public String getAssigneeEmail() { return assigneeEmail; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getClosedAt() { return closedAt; }
    public LocalDateTime getLastEventAt() { return lastEventAt; }
    public String getLastEventType() { return lastEventType; }
    public Long getRemainingMinutes() { return remainingMinutes; }
    public Long getOverdueMinutes() { return overdueMinutes; }
}
