package com.pranav.reportingservice.dto;

public class ReportingSummaryDTO {

    private long totalIncidents;
    private long openIncidents;
    private long breachedIncidents;
    private long atRiskIncidents;
    private long majorIncidents;

    public ReportingSummaryDTO(long totalIncidents, long openIncidents, long breachedIncidents, long atRiskIncidents, long majorIncidents) {
        this.totalIncidents = totalIncidents;
        this.openIncidents = openIncidents;
        this.breachedIncidents = breachedIncidents;
        this.atRiskIncidents = atRiskIncidents;
        this.majorIncidents = majorIncidents;
    }

    public long getTotalIncidents() { return totalIncidents; }
    public long getOpenIncidents() { return openIncidents; }
    public long getBreachedIncidents() { return breachedIncidents; }
    public long getAtRiskIncidents() { return atRiskIncidents; }
    public long getMajorIncidents() { return majorIncidents; }
}
