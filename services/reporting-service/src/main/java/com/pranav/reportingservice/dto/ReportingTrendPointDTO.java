package com.pranav.reportingservice.dto;

public class ReportingTrendPointDTO {

    private final String date;
    private final long createdIncidents;
    private final long closedIncidents;
    private final long breachedIncidents;

    public ReportingTrendPointDTO(String date,
                                  long createdIncidents,
                                  long closedIncidents,
                                  long breachedIncidents) {
        this.date = date;
        this.createdIncidents = createdIncidents;
        this.closedIncidents = closedIncidents;
        this.breachedIncidents = breachedIncidents;
    }

    public String getDate() { return date; }
    public long getCreatedIncidents() { return createdIncidents; }
    public long getClosedIncidents() { return closedIncidents; }
    public long getBreachedIncidents() { return breachedIncidents; }
}
