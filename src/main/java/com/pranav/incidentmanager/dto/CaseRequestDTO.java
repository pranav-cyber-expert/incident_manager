package com.pranav.incidentmanager.dto;

public class CaseRequestDTO {

    private String title;
    private String description;
    private String severity;
    private Long assignmentGroupId;
    private String severityChangeReason;

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getSeverity() { return severity; }
    public void setSeverity(String severity) { this.severity = severity; }

    public Long getAssignmentGroupId() { return assignmentGroupId; }
    public void setAssignmentGroupId(Long assignmentGroupId) {
        this.assignmentGroupId = assignmentGroupId;
    }

    public String getSeverityChangeReason() {
        return severityChangeReason;
    }

    public void setSeverityChangeReason(String severityChangeReason) {
        this.severityChangeReason = severityChangeReason;
    }
}
