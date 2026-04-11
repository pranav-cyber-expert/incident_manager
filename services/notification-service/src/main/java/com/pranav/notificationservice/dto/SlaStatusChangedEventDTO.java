package com.pranav.notificationservice.dto;

import java.time.LocalDateTime;

public class SlaStatusChangedEventDTO {

    private String schemaVersion;
    private String eventId;
    private String producer;
    private String eventType;
    private String aggregateType;
    private Long caseId;
    private String title;
    private String severity;
    private String incidentStatus;
    private String previousSlaStatus;
    private String currentSlaStatus;
    private LocalDateTime slaDueAt;
    private String assignmentGroupName;
    private Long assigneeId;
    private String assigneeEmail;
    private LocalDateTime occurredAt;
    private String correlationId;

    public String getSchemaVersion() { return schemaVersion; }
    public void setSchemaVersion(String schemaVersion) { this.schemaVersion = schemaVersion; }
    public String getEventId() { return eventId; }
    public void setEventId(String eventId) { this.eventId = eventId; }
    public String getProducer() { return producer; }
    public void setProducer(String producer) { this.producer = producer; }
    public String getEventType() { return eventType; }
    public void setEventType(String eventType) { this.eventType = eventType; }
    public String getAggregateType() { return aggregateType; }
    public void setAggregateType(String aggregateType) { this.aggregateType = aggregateType; }
    public Long getCaseId() { return caseId; }
    public void setCaseId(Long caseId) { this.caseId = caseId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getSeverity() { return severity; }
    public void setSeverity(String severity) { this.severity = severity; }
    public String getIncidentStatus() { return incidentStatus; }
    public void setIncidentStatus(String incidentStatus) { this.incidentStatus = incidentStatus; }
    public String getPreviousSlaStatus() { return previousSlaStatus; }
    public void setPreviousSlaStatus(String previousSlaStatus) { this.previousSlaStatus = previousSlaStatus; }
    public String getCurrentSlaStatus() { return currentSlaStatus; }
    public void setCurrentSlaStatus(String currentSlaStatus) { this.currentSlaStatus = currentSlaStatus; }
    public LocalDateTime getSlaDueAt() { return slaDueAt; }
    public void setSlaDueAt(LocalDateTime slaDueAt) { this.slaDueAt = slaDueAt; }
    public String getAssignmentGroupName() { return assignmentGroupName; }
    public void setAssignmentGroupName(String assignmentGroupName) { this.assignmentGroupName = assignmentGroupName; }
    public Long getAssigneeId() { return assigneeId; }
    public void setAssigneeId(Long assigneeId) { this.assigneeId = assigneeId; }
    public String getAssigneeEmail() { return assigneeEmail; }
    public void setAssigneeEmail(String assigneeEmail) { this.assigneeEmail = assigneeEmail; }
    public LocalDateTime getOccurredAt() { return occurredAt; }
    public void setOccurredAt(LocalDateTime occurredAt) { this.occurredAt = occurredAt; }
    public String getCorrelationId() { return correlationId; }
    public void setCorrelationId(String correlationId) { this.correlationId = correlationId; }
}
