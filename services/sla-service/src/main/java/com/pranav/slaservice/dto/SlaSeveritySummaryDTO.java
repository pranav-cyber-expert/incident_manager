package com.pranav.slaservice.dto;

public class SlaSeveritySummaryDTO {

    private String severity;
    private long totalIncidents;
    private long atRiskIncidents;
    private long breachedIncidents;
    private long pausedIncidents;

    public SlaSeveritySummaryDTO(String severity,
                                 long totalIncidents,
                                 long atRiskIncidents,
                                 long breachedIncidents,
                                 long pausedIncidents) {
        this.severity = severity;
        this.totalIncidents = totalIncidents;
        this.atRiskIncidents = atRiskIncidents;
        this.breachedIncidents = breachedIncidents;
        this.pausedIncidents = pausedIncidents;
    }

    public String getSeverity() { return severity; }
    public long getTotalIncidents() { return totalIncidents; }
    public long getAtRiskIncidents() { return atRiskIncidents; }
    public long getBreachedIncidents() { return breachedIncidents; }
    public long getPausedIncidents() { return pausedIncidents; }
}
