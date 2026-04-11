package com.pranav.incidentmanager.dto;

import java.time.LocalDateTime;

public class CaseRcaResponseDTO {

    private Long id;
    private Long version;
    private Long caseId;
    private String status;
    private String owner;
    private String interimSummary;
    private String finalSummary;
    private LocalDateTime interimUpdatedAt;
    private LocalDateTime finalUpdatedAt;

    public CaseRcaResponseDTO(Long id,
                              Long version,
                              Long caseId,
                              String status,
                              String owner,
                              String interimSummary,
                              String finalSummary,
                              LocalDateTime interimUpdatedAt,
                              LocalDateTime finalUpdatedAt) {
        this.id = id;
        this.version = version;
        this.caseId = caseId;
        this.status = status;
        this.owner = owner;
        this.interimSummary = interimSummary;
        this.finalSummary = finalSummary;
        this.interimUpdatedAt = interimUpdatedAt;
        this.finalUpdatedAt = finalUpdatedAt;
    }

    public Long getId() {
        return id;
    }

    public Long getVersion() {
        return version;
    }

    public Long getCaseId() {
        return caseId;
    }

    public String getStatus() {
        return status;
    }

    public String getOwner() {
        return owner;
    }

    public String getInterimSummary() {
        return interimSummary;
    }

    public String getFinalSummary() {
        return finalSummary;
    }

    public LocalDateTime getInterimUpdatedAt() {
        return interimUpdatedAt;
    }

    public LocalDateTime getFinalUpdatedAt() {
        return finalUpdatedAt;
    }
}
