package com.pranav.incidentmanager.dto;

import java.time.LocalDateTime;

public class CaseCommentResponseDTO {

    private Long id;
    private Long caseId;
    private String type;
    private String message;
    private String createdBy;
    private LocalDateTime createdAt;

    public CaseCommentResponseDTO(Long id, Long caseId, String type, String message, String createdBy, LocalDateTime createdAt) {
        this.id = id;
        this.caseId = caseId;
        this.type = type;
        this.message = message;
        this.createdBy = createdBy;
        this.createdAt = createdAt;
    }

    public Long getId() { return id; }
    public Long getCaseId() { return caseId; }
    public String getType() { return type; }
    public String getMessage() { return message; }
    public String getCreatedBy() { return createdBy; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
