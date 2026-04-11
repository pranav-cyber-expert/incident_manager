package com.pranav.incidentmanager.dto;

public class DashboardSummaryDTO {

    private long totalOpenCases;
    private long totalClosedCases;
    private long atRiskCases;
    private long breachedCases;
    private long pausedCases;
    private long criticalOpenCases;
    private long highOpenCases;
    private long majorIncidentOpenCases;
    private long pendingOutboxEvents;
    private long failedOutboxEvents;
    private long deadLetterOutboxEvents;

    public DashboardSummaryDTO(long totalOpenCases,
                               long totalClosedCases,
                               long atRiskCases,
                               long breachedCases,
                               long pausedCases,
                               long criticalOpenCases,
                               long highOpenCases,
                               long majorIncidentOpenCases,
                               long pendingOutboxEvents,
                               long failedOutboxEvents,
                               long deadLetterOutboxEvents) {
        this.totalOpenCases = totalOpenCases;
        this.totalClosedCases = totalClosedCases;
        this.atRiskCases = atRiskCases;
        this.breachedCases = breachedCases;
        this.pausedCases = pausedCases;
        this.criticalOpenCases = criticalOpenCases;
        this.highOpenCases = highOpenCases;
        this.majorIncidentOpenCases = majorIncidentOpenCases;
        this.pendingOutboxEvents = pendingOutboxEvents;
        this.failedOutboxEvents = failedOutboxEvents;
        this.deadLetterOutboxEvents = deadLetterOutboxEvents;
    }

    public long getTotalOpenCases() { return totalOpenCases; }
    public long getTotalClosedCases() { return totalClosedCases; }
    public long getAtRiskCases() { return atRiskCases; }
    public long getBreachedCases() { return breachedCases; }
    public long getPausedCases() { return pausedCases; }
    public long getCriticalOpenCases() { return criticalOpenCases; }
    public long getHighOpenCases() { return highOpenCases; }
    public long getMajorIncidentOpenCases() { return majorIncidentOpenCases; }
    public long getPendingOutboxEvents() { return pendingOutboxEvents; }
    public long getFailedOutboxEvents() { return failedOutboxEvents; }
    public long getDeadLetterOutboxEvents() { return deadLetterOutboxEvents; }
}
