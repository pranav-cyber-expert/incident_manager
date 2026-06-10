package com.pranav.slaservice.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "incident_sla_projections")
public class IncidentSlaProjection {

    @Id
    private Long caseId;

    private String title;

    @Column(nullable = false)
    private String severity;

    @Column(nullable = false)
    private String status;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SlaProjectionStatus computedStatus;

    private Integer slaTargetMinutes;
    private LocalDateTime slaDueAt;
    private LocalDateTime slaPausedAt;
    private Long totalPausedMinutes;
    private String slaPauseReason;
    private String assignmentGroupName;
    private Long assigneeId;
    private String assigneeEmail;
    private LocalDateTime createdAt;
    private LocalDateTime closedAt;
    private LocalDateTime deletedAt;
    private String deletedBy;
    @Column(length = 2000)
    private String deletionReason;
    private LocalDateTime lastEventAt;
    private String lastEventType;

    public Long getCaseId() { return caseId; }
    public void setCaseId(Long caseId) { this.caseId = caseId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getSeverity() { return severity; }
    public void setSeverity(String severity) { this.severity = severity; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public SlaProjectionStatus getComputedStatus() { return computedStatus; }
    public void setComputedStatus(SlaProjectionStatus computedStatus) { this.computedStatus = computedStatus; }
    public Integer getSlaTargetMinutes() { return slaTargetMinutes; }
    public void setSlaTargetMinutes(Integer slaTargetMinutes) { this.slaTargetMinutes = slaTargetMinutes; }
    public LocalDateTime getSlaDueAt() { return slaDueAt; }
    public void setSlaDueAt(LocalDateTime slaDueAt) { this.slaDueAt = slaDueAt; }
    public LocalDateTime getSlaPausedAt() { return slaPausedAt; }
    public void setSlaPausedAt(LocalDateTime slaPausedAt) { this.slaPausedAt = slaPausedAt; }
    public Long getTotalPausedMinutes() { return totalPausedMinutes; }
    public void setTotalPausedMinutes(Long totalPausedMinutes) { this.totalPausedMinutes = totalPausedMinutes; }
    public String getSlaPauseReason() { return slaPauseReason; }
    public void setSlaPauseReason(String slaPauseReason) { this.slaPauseReason = slaPauseReason; }
    public String getAssignmentGroupName() { return assignmentGroupName; }
    public void setAssignmentGroupName(String assignmentGroupName) { this.assignmentGroupName = assignmentGroupName; }
    public Long getAssigneeId() { return assigneeId; }
    public void setAssigneeId(Long assigneeId) { this.assigneeId = assigneeId; }
    public String getAssigneeEmail() { return assigneeEmail; }
    public void setAssigneeEmail(String assigneeEmail) { this.assigneeEmail = assigneeEmail; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getClosedAt() { return closedAt; }
    public void setClosedAt(LocalDateTime closedAt) { this.closedAt = closedAt; }
    public LocalDateTime getDeletedAt() { return deletedAt; }
    public void setDeletedAt(LocalDateTime deletedAt) { this.deletedAt = deletedAt; }
    public String getDeletedBy() { return deletedBy; }
    public void setDeletedBy(String deletedBy) { this.deletedBy = deletedBy; }
    public String getDeletionReason() { return deletionReason; }
    public void setDeletionReason(String deletionReason) { this.deletionReason = deletionReason; }
    public LocalDateTime getLastEventAt() { return lastEventAt; }
    public void setLastEventAt(LocalDateTime lastEventAt) { this.lastEventAt = lastEventAt; }
    public String getLastEventType() { return lastEventType; }
    public void setLastEventType(String lastEventType) { this.lastEventType = lastEventType; }
}
