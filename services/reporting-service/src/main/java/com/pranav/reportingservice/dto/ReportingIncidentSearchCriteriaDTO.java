package com.pranav.reportingservice.dto;

public class ReportingIncidentSearchCriteriaDTO {

    private String status;
    private String severity;
    private String slaStatus;
    private String assignmentGroupName;
    private Long assigneeId;
    private Boolean majorIncident;
    private String keyword;

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getSeverity() {
        return severity;
    }

    public void setSeverity(String severity) {
        this.severity = severity;
    }

    public String getSlaStatus() {
        return slaStatus;
    }

    public void setSlaStatus(String slaStatus) {
        this.slaStatus = slaStatus;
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

    public Boolean getMajorIncident() {
        return majorIncident;
    }

    public void setMajorIncident(Boolean majorIncident) {
        this.majorIncident = majorIncident;
    }

    public String getKeyword() {
        return keyword;
    }

    public void setKeyword(String keyword) {
        this.keyword = keyword;
    }
}
