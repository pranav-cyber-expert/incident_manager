package com.pranav.reportingservice.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "incident_projections")
public class IncidentProjection {

    @Id
    private Long caseId;

    private String title;

    private String severity;

    private String status;

    private String slaStatus;

    private boolean majorIncident;

    private Long assignmentGroupId;

    private String assignmentGroupName;

    private Long assigneeId;

    private String assigneeEmail;

    private LocalDateTime createdAt;

    private LocalDateTime acknowledgedAt;

    private LocalDateTime resolvedAt;

    private LocalDateTime closedAt;

    private LocalDateTime deletedAt;

    private String deletedBy;

    @Column(length = 2000)
    private String deletionReason;

    private String lastSchemaVersion;

    private String lastProducer;

    private String lastEventType;

    private LocalDateTime lastEventAt;

    public Long getCaseId() { return caseId; }
    public void setCaseId(Long caseId) { this.caseId = caseId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getSeverity() { return severity; }
    public void setSeverity(String severity) { this.severity = severity; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getSlaStatus() { return slaStatus; }
    public void setSlaStatus(String slaStatus) { this.slaStatus = slaStatus; }
    public boolean isMajorIncident() { return majorIncident; }
    public void setMajorIncident(boolean majorIncident) { this.majorIncident = majorIncident; }
    public Long getAssignmentGroupId() { return assignmentGroupId; }
    public void setAssignmentGroupId(Long assignmentGroupId) { this.assignmentGroupId = assignmentGroupId; }
    public String getAssignmentGroupName() { return assignmentGroupName; }
    public void setAssignmentGroupName(String assignmentGroupName) { this.assignmentGroupName = assignmentGroupName; }
    public Long getAssigneeId() { return assigneeId; }
    public void setAssigneeId(Long assigneeId) { this.assigneeId = assigneeId; }
    public String getAssigneeEmail() { return assigneeEmail; }
    public void setAssigneeEmail(String assigneeEmail) { this.assigneeEmail = assigneeEmail; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getAcknowledgedAt() { return acknowledgedAt; }
    public void setAcknowledgedAt(LocalDateTime acknowledgedAt) { this.acknowledgedAt = acknowledgedAt; }
    public LocalDateTime getResolvedAt() { return resolvedAt; }
    public void setResolvedAt(LocalDateTime resolvedAt) { this.resolvedAt = resolvedAt; }
    public LocalDateTime getClosedAt() { return closedAt; }
    public void setClosedAt(LocalDateTime closedAt) { this.closedAt = closedAt; }
    public LocalDateTime getDeletedAt() { return deletedAt; }
    public void setDeletedAt(LocalDateTime deletedAt) { this.deletedAt = deletedAt; }
    public String getDeletedBy() { return deletedBy; }
    public void setDeletedBy(String deletedBy) { this.deletedBy = deletedBy; }
    public String getDeletionReason() { return deletionReason; }
    public void setDeletionReason(String deletionReason) { this.deletionReason = deletionReason; }
    public String getLastSchemaVersion() { return lastSchemaVersion; }
    public void setLastSchemaVersion(String lastSchemaVersion) { this.lastSchemaVersion = lastSchemaVersion; }
    public String getLastProducer() { return lastProducer; }
    public void setLastProducer(String lastProducer) { this.lastProducer = lastProducer; }
    public String getLastEventType() { return lastEventType; }
    public void setLastEventType(String lastEventType) { this.lastEventType = lastEventType; }
    public LocalDateTime getLastEventAt() { return lastEventAt; }
    public void setLastEventAt(LocalDateTime lastEventAt) { this.lastEventAt = lastEventAt; }
}
