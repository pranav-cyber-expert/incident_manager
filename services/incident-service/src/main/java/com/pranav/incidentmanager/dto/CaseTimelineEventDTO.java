package com.pranav.incidentmanager.dto;

import java.time.LocalDateTime;

public class CaseTimelineEventDTO {

    private String source;
    private String eventType;
    private String actor;
    private String summary;
    private LocalDateTime occurredAt;

    public CaseTimelineEventDTO(String source, String eventType, String actor, String summary, LocalDateTime occurredAt) {
        this.source = source;
        this.eventType = eventType;
        this.actor = actor;
        this.summary = summary;
        this.occurredAt = occurredAt;
    }

    public String getSource() { return source; }
    public String getEventType() { return eventType; }
    public String getActor() { return actor; }
    public String getSummary() { return summary; }
    public LocalDateTime getOccurredAt() { return occurredAt; }
}
