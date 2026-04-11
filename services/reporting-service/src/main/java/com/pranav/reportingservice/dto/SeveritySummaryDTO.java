package com.pranav.reportingservice.dto;

public class SeveritySummaryDTO {

    private String severity;
    private long totalIncidents;
    private long openIncidents;
    private long breachedIncidents;

    public SeveritySummaryDTO(String severity,
                              long totalIncidents,
                              long openIncidents,
                              long breachedIncidents) {
        this.severity = severity;
        this.totalIncidents = totalIncidents;
        this.openIncidents = openIncidents;
        this.breachedIncidents = breachedIncidents;
    }

    public String getSeverity() {
        return severity;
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
}
