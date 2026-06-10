package com.pranav.incidentmanager.dto;

import java.time.LocalDateTime;

public class ApprovalRequestResponseDTO {

    private Long id;
    private Long caseId;
    private String approvalType;
    private String status;
    private String requestedBy;
    private String reviewedBy;
    private String reason;
    private String decisionNote;
    private LocalDateTime createdAt;
    private LocalDateTime reviewedAt;

    public ApprovalRequestResponseDTO(Long id, Long caseId, String approvalType, String status, String requestedBy,
                                      String reviewedBy, String reason, String decisionNote,
                                      LocalDateTime createdAt, LocalDateTime reviewedAt) {
        this.id = id;
        this.caseId = caseId;
        this.approvalType = approvalType;
        this.status = status;
        this.requestedBy = requestedBy;
        this.reviewedBy = reviewedBy;
        this.reason = reason;
        this.decisionNote = decisionNote;
        this.createdAt = createdAt;
        this.reviewedAt = reviewedAt;
    }

    public Long getId() { return id; }
    public Long getCaseId() { return caseId; }
    public String getApprovalType() { return approvalType; }
    public String getStatus() { return status; }
    public String getRequestedBy() { return requestedBy; }
    public String getReviewedBy() { return reviewedBy; }
    public String getReason() { return reason; }
    public String getDecisionNote() { return decisionNote; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getReviewedAt() { return reviewedAt; }
}
