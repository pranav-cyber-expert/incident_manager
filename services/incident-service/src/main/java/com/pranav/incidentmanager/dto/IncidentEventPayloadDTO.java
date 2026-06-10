package com.pranav.incidentmanager.dto;

import java.time.LocalDateTime;

public class IncidentEventPayloadDTO {

    private String schemaVersion;
    private String producer;
    private String eventId;
    private String correlationId;
    private String aggregateType;
    private String eventType;
    private Long caseId;
    private String title;
    private String severity;
    private String impact;
    private String urgency;
    private String priority;
    private String status;
    private String slaStatus;
    private LocalDateTime ackSlaDueAt;
    private String ackSlaStatus;
    private Integer slaTargetMinutes;
    private LocalDateTime slaDueAt;
    private LocalDateTime slaPausedAt;
    private Long totalPausedMinutes;
    private String slaPauseReason;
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
    private String deletionReason;
    private LocalDateTime occurredAt;

    public IncidentEventPayloadDTO() {
    }

    public IncidentEventPayloadDTO(String schemaVersion,
                                   String producer,
                                   String eventId,
                                   String correlationId,
                                   String aggregateType,
                                   String eventType,
                                   Long caseId,
                                   String title,
                                   String severity,
                                   String impact,
                                   String urgency,
                                   String priority,
                                   String status,
                                   String slaStatus,
                                   LocalDateTime ackSlaDueAt,
                                   String ackSlaStatus,
                                   Integer slaTargetMinutes,
                                   LocalDateTime slaDueAt,
                                   LocalDateTime slaPausedAt,
                                   Long totalPausedMinutes,
                                   String slaPauseReason,
                                   boolean majorIncident,
                                   Long assignmentGroupId,
                                   String assignmentGroupName,
                                   Long assigneeId,
                                   String assigneeEmail,
                                   LocalDateTime createdAt,
                                   LocalDateTime acknowledgedAt,
                                   LocalDateTime resolvedAt,
                                   LocalDateTime closedAt,
                                   LocalDateTime deletedAt,
                                   String deletedBy,
                                   String deletionReason,
                                   LocalDateTime occurredAt) {
        this.schemaVersion = schemaVersion;
        this.producer = producer;
        this.eventId = eventId;
        this.correlationId = correlationId;
        this.aggregateType = aggregateType;
        this.eventType = eventType;
        this.caseId = caseId;
        this.title = title;
        this.severity = severity;
        this.impact = impact;
        this.urgency = urgency;
        this.priority = priority;
        this.status = status;
        this.slaStatus = slaStatus;
        this.ackSlaDueAt = ackSlaDueAt;
        this.ackSlaStatus = ackSlaStatus;
        this.slaTargetMinutes = slaTargetMinutes;
        this.slaDueAt = slaDueAt;
        this.slaPausedAt = slaPausedAt;
        this.totalPausedMinutes = totalPausedMinutes;
        this.slaPauseReason = slaPauseReason;
        this.majorIncident = majorIncident;
        this.assignmentGroupId = assignmentGroupId;
        this.assignmentGroupName = assignmentGroupName;
        this.assigneeId = assigneeId;
        this.assigneeEmail = assigneeEmail;
        this.createdAt = createdAt;
        this.acknowledgedAt = acknowledgedAt;
        this.resolvedAt = resolvedAt;
        this.closedAt = closedAt;
        this.deletedAt = deletedAt;
        this.deletedBy = deletedBy;
        this.deletionReason = deletionReason;
        this.occurredAt = occurredAt;
    }

    public String getSchemaVersion() {
        return schemaVersion;
    }

    public void setSchemaVersion(String schemaVersion) {
        this.schemaVersion = schemaVersion;
    }

    public String getProducer() {
        return producer;
    }

    public void setProducer(String producer) {
        this.producer = producer;
    }

    public String getEventId() {
        return eventId;
    }

    public void setEventId(String eventId) {
        this.eventId = eventId;
    }

    public String getCorrelationId() {
        return correlationId;
    }

    public void setCorrelationId(String correlationId) {
        this.correlationId = correlationId;
    }

    public String getAggregateType() {
        return aggregateType;
    }

    public void setAggregateType(String aggregateType) {
        this.aggregateType = aggregateType;
    }

    public String getEventType() {
        return eventType;
    }

    public void setEventType(String eventType) {
        this.eventType = eventType;
    }

    public Long getCaseId() {
        return caseId;
    }

    public void setCaseId(Long caseId) {
        this.caseId = caseId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getSeverity() {
        return severity;
    }

    public void setSeverity(String severity) {
        this.severity = severity;
    }

    public String getImpact() {
        return impact;
    }

    public void setImpact(String impact) {
        this.impact = impact;
    }

    public String getUrgency() {
        return urgency;
    }

    public void setUrgency(String urgency) {
        this.urgency = urgency;
    }

    public String getPriority() {
        return priority;
    }

    public void setPriority(String priority) {
        this.priority = priority;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getSlaStatus() {
        return slaStatus;
    }

    public void setSlaStatus(String slaStatus) {
        this.slaStatus = slaStatus;
    }

    public LocalDateTime getAckSlaDueAt() {
        return ackSlaDueAt;
    }

    public void setAckSlaDueAt(LocalDateTime ackSlaDueAt) {
        this.ackSlaDueAt = ackSlaDueAt;
    }

    public String getAckSlaStatus() {
        return ackSlaStatus;
    }

    public void setAckSlaStatus(String ackSlaStatus) {
        this.ackSlaStatus = ackSlaStatus;
    }

    public Integer getSlaTargetMinutes() {
        return slaTargetMinutes;
    }

    public void setSlaTargetMinutes(Integer slaTargetMinutes) {
        this.slaTargetMinutes = slaTargetMinutes;
    }

    public LocalDateTime getSlaDueAt() {
        return slaDueAt;
    }

    public void setSlaDueAt(LocalDateTime slaDueAt) {
        this.slaDueAt = slaDueAt;
    }

    public LocalDateTime getSlaPausedAt() {
        return slaPausedAt;
    }

    public void setSlaPausedAt(LocalDateTime slaPausedAt) {
        this.slaPausedAt = slaPausedAt;
    }

    public Long getTotalPausedMinutes() {
        return totalPausedMinutes;
    }

    public void setTotalPausedMinutes(Long totalPausedMinutes) {
        this.totalPausedMinutes = totalPausedMinutes;
    }

    public String getSlaPauseReason() {
        return slaPauseReason;
    }

    public void setSlaPauseReason(String slaPauseReason) {
        this.slaPauseReason = slaPauseReason;
    }

    public boolean isMajorIncident() {
        return majorIncident;
    }

    public void setMajorIncident(boolean majorIncident) {
        this.majorIncident = majorIncident;
    }

    public Long getAssignmentGroupId() {
        return assignmentGroupId;
    }

    public void setAssignmentGroupId(Long assignmentGroupId) {
        this.assignmentGroupId = assignmentGroupId;
    }

    public String getAssignmentGroupName() {
        return assignmentGroupName;
    }

    public void setAssignmentGroupName(String assignmentGroupName) {
        this.assignmentGroupName = assignmentGroupName;
    }

    public Long getAssigneeId() {
        return assigneeId;
    }

    public void setAssigneeId(Long assigneeId) {
        this.assigneeId = assigneeId;
    }

    public String getAssigneeEmail() {
        return assigneeEmail;
    }

    public void setAssigneeEmail(String assigneeEmail) {
        this.assigneeEmail = assigneeEmail;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getAcknowledgedAt() {
        return acknowledgedAt;
    }

    public void setAcknowledgedAt(LocalDateTime acknowledgedAt) {
        this.acknowledgedAt = acknowledgedAt;
    }

    public LocalDateTime getResolvedAt() {
        return resolvedAt;
    }

    public void setResolvedAt(LocalDateTime resolvedAt) {
        this.resolvedAt = resolvedAt;
    }

    public LocalDateTime getClosedAt() {
        return closedAt;
    }

    public void setClosedAt(LocalDateTime closedAt) {
        this.closedAt = closedAt;
    }

    public LocalDateTime getDeletedAt() {
        return deletedAt;
    }

    public void setDeletedAt(LocalDateTime deletedAt) {
        this.deletedAt = deletedAt;
    }

    public String getDeletedBy() {
        return deletedBy;
    }

    public void setDeletedBy(String deletedBy) {
        this.deletedBy = deletedBy;
    }

    public String getDeletionReason() {
        return deletionReason;
    }

    public void setDeletionReason(String deletionReason) {
        this.deletionReason = deletionReason;
    }

    public LocalDateTime getOccurredAt() {
        return occurredAt;
    }

    public void setOccurredAt(LocalDateTime occurredAt) {
        this.occurredAt = occurredAt;
    }
}
