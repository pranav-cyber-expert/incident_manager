package com.pranav.slaservice.dto;

public class SlaSummaryDTO {

    private long totalTrackedIncidents;
    private long onTrackIncidents;
    private long atRiskIncidents;
    private long breachedIncidents;
    private long pausedIncidents;
    private long metIncidents;

    public SlaSummaryDTO(long totalTrackedIncidents,
                         long onTrackIncidents,
                         long atRiskIncidents,
                         long breachedIncidents,
                         long pausedIncidents,
                         long metIncidents) {
        this.totalTrackedIncidents = totalTrackedIncidents;
        this.onTrackIncidents = onTrackIncidents;
        this.atRiskIncidents = atRiskIncidents;
        this.breachedIncidents = breachedIncidents;
        this.pausedIncidents = pausedIncidents;
        this.metIncidents = metIncidents;
    }

    public long getTotalTrackedIncidents() { return totalTrackedIncidents; }
    public long getOnTrackIncidents() { return onTrackIncidents; }
    public long getAtRiskIncidents() { return atRiskIncidents; }
    public long getBreachedIncidents() { return breachedIncidents; }
    public long getPausedIncidents() { return pausedIncidents; }
    public long getMetIncidents() { return metIncidents; }
}
