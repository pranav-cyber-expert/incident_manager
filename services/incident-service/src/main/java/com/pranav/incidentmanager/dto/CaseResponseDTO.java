package com.pranav.incidentmanager.dto;

import java.time.LocalDateTime;

public class CaseResponseDTO {

    private Long id;
    private String title;
    private String description;
    private String severity;
    private String impact;
    private String urgency;
    private String priority;
    private String status;
    private String assignmentGroupName;
    private Integer slaTargetMinutes;
    private String slaStatus;
    private LocalDateTime ackSlaDueAt;
    private String ackSlaStatus;
    private LocalDateTime createdAt;
    private LocalDateTime acknowledgedAt;
    private LocalDateTime resolvedAt;
    private LocalDateTime closedAt;
    private LocalDateTime deletedAt;
    private String deletedBy;
    private String deletionReason;
    private LocalDateTime slaDueAt;
    private Long version;
    private LocalDateTime slaPausedAt;
    private Long totalPausedMinutes;
    private String slaPauseReason;
    private Boolean majorIncident;
    private LocalDateTime majorIncidentDeclaredAt;
    private Long assigneeId;
    private String assigneeEmail;

    public CaseResponseDTO(Long id, String title,
                           String description,
                           String severity,
                           String impact,
                           String urgency,
                           String priority,
                           String status,
                           String assignmentGroupName,
                           Integer slaTargetMinutes,
                           String slaStatus,
                           LocalDateTime ackSlaDueAt,
                           String ackSlaStatus,
                           LocalDateTime createdAt,
                           LocalDateTime acknowledgedAt,
                           LocalDateTime resolvedAt,
                           LocalDateTime closedAt,
                           LocalDateTime deletedAt,
                           String deletedBy,
                           String deletionReason,
                           LocalDateTime slaDueAt,
                           Long version,
                           LocalDateTime slaPausedAt,
                           Long totalPausedMinutes,
                           String slaPauseReason,
                           Boolean majorIncident,
                           LocalDateTime majorIncidentDeclaredAt,
                           Long assigneeId,
                           String assigneeEmail) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.severity = severity;
        this.impact = impact;
        this.urgency = urgency;
        this.priority = priority;
        this.status = status;
        this.assignmentGroupName = assignmentGroupName;
        this.slaTargetMinutes = slaTargetMinutes;
        this.slaStatus = slaStatus;
        this.ackSlaDueAt = ackSlaDueAt;
        this.ackSlaStatus = ackSlaStatus;
        this.createdAt = createdAt;
        this.acknowledgedAt = acknowledgedAt;
        this.resolvedAt = resolvedAt;
        this.closedAt = closedAt;
        this.deletedAt = deletedAt;
        this.deletedBy = deletedBy;
        this.deletionReason = deletionReason;
        this.slaDueAt = slaDueAt;
        this.version = version;
        this.slaPausedAt = slaPausedAt;
        this.totalPausedMinutes = totalPausedMinutes;
        this.slaPauseReason = slaPauseReason;
        this.majorIncident = majorIncident;
        this.majorIncidentDeclaredAt = majorIncidentDeclaredAt;
        this.assigneeId = assigneeId;
        this.assigneeEmail = assigneeEmail;
    }

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getSeverity() { return severity; }
    public String getImpact() { return impact; }
    public String getUrgency() { return urgency; }
    public String getPriority() { return priority; }
    public String getStatus() { return status; }
    public String getAssignmentGroupName() { return assignmentGroupName; }
    public Integer getSlaTargetMinutes() { return slaTargetMinutes; }
    public String getSlaStatus() { return slaStatus; }
    public LocalDateTime getAckSlaDueAt() { return ackSlaDueAt; }
    public String getAckSlaStatus() { return ackSlaStatus; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getAcknowledgedAt() { return acknowledgedAt; }
    public LocalDateTime getResolvedAt() { return resolvedAt; }
    public LocalDateTime getClosedAt() { return closedAt; }
    public LocalDateTime getDeletedAt() { return deletedAt; }
    public String getDeletedBy() { return deletedBy; }
    public String getDeletionReason() { return deletionReason; }
    public LocalDateTime getSlaDueAt() { return slaDueAt; }
    public Long getVersion() { return version; }
    public LocalDateTime getSlaPausedAt() { return slaPausedAt; }
    public Long getTotalPausedMinutes() { return totalPausedMinutes; }
    public String getSlaPauseReason() { return slaPauseReason; }
    public Boolean getMajorIncident() { return majorIncident; }
    public LocalDateTime getMajorIncidentDeclaredAt() { return majorIncidentDeclaredAt; }
    public Long getAssigneeId() { return assigneeId; }
    public String getAssigneeEmail() { return assigneeEmail; }
}
