package com.pranav.reportingservice.dto;

public class ReportingOperationalMetricsDTO {

    private final long totalIncidents;
    private final long openIncidents;
    private final long closedIncidents;
    private final long breachedIncidents;
    private final long majorIncidents;
    private final long highSeverityOpenIncidents;
    private final Double averageMttaMinutes;
    private final Double averageMttrMinutes;
    private final Double breachRatePercent;
    private final Double majorIncidentRatePercent;

    public ReportingOperationalMetricsDTO(long totalIncidents,
                                          long openIncidents,
                                          long closedIncidents,
                                          long breachedIncidents,
                                          long majorIncidents,
                                          long highSeverityOpenIncidents,
                                          Double averageMttaMinutes,
                                          Double averageMttrMinutes,
                                          Double breachRatePercent,
                                          Double majorIncidentRatePercent) {
        this.totalIncidents = totalIncidents;
        this.openIncidents = openIncidents;
        this.closedIncidents = closedIncidents;
        this.breachedIncidents = breachedIncidents;
        this.majorIncidents = majorIncidents;
        this.highSeverityOpenIncidents = highSeverityOpenIncidents;
        this.averageMttaMinutes = averageMttaMinutes;
        this.averageMttrMinutes = averageMttrMinutes;
        this.breachRatePercent = breachRatePercent;
        this.majorIncidentRatePercent = majorIncidentRatePercent;
    }

    public long getTotalIncidents() { return totalIncidents; }
    public long getOpenIncidents() { return openIncidents; }
    public long getClosedIncidents() { return closedIncidents; }
    public long getBreachedIncidents() { return breachedIncidents; }
    public long getMajorIncidents() { return majorIncidents; }
    public long getHighSeverityOpenIncidents() { return highSeverityOpenIncidents; }
    public Double getAverageMttaMinutes() { return averageMttaMinutes; }
    public Double getAverageMttrMinutes() { return averageMttrMinutes; }
    public Double getBreachRatePercent() { return breachRatePercent; }
    public Double getMajorIncidentRatePercent() { return majorIncidentRatePercent; }
}
