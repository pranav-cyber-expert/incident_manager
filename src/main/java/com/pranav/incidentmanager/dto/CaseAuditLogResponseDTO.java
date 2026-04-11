package com.pranav.incidentmanager.dto;

import java.time.LocalDateTime;

public class CaseAuditLogResponseDTO {

    private Long id;
    private String action;
    private String changedBy;
    private LocalDateTime changedAt;
    private String details;

    public CaseAuditLogResponseDTO(Long id, String action, String changedBy,
                                   LocalDateTime changedAt, String details) {
        this.id = id;
        this.action = action;
        this.changedBy = changedBy;
        this.changedAt = changedAt;
        this.details = details;
    }

    public Long getId() {
        return id;
    }

    public String getAction() {
        return action;
    }

    public String getChangedBy() {
        return changedBy;
    }

    public LocalDateTime getChangedAt() {
        return changedAt;
    }

    public String getDetails() {
        return details;
    }
}
