package com.pranav.reportingservice.dto;

public class TeamIncidentSummaryDTO {

    private String assignmentGroupName;
    private long totalIncidents;
    private long openIncidents;
    private long breachedIncidents;
    private long majorIncidents;

    public TeamIncidentSummaryDTO(String assignmentGroupName,
                                  long totalIncidents,
                                  long openIncidents,
                                  long breachedIncidents,
                                  long majorIncidents) {
        this.assignmentGroupName = assignmentGroupName;
        this.totalIncidents = totalIncidents;
        this.openIncidents = openIncidents;
        this.breachedIncidents = breachedIncidents;
        this.majorIncidents = majorIncidents;
    }

    public String getAssignmentGroupName() {
        return assignmentGroupName;
    }

    public long getTotalIncidents() {
        return totalIncidents;
    }

    public long getOpenIncidents() {
        return openIncidents;
    }

    public long getBreachedIncidents() {
        return breachedIncidents;
    }

    public long getMajorIncidents() {
        return majorIncidents;
    }
}
