package com.pranav.incidentmanager.dto;

public class ApprovalRequestCreateDTO {

    private String approvalType;
    private String reason;

    public String getApprovalType() { return approvalType; }
    public void setApprovalType(String approvalType) { this.approvalType = approvalType; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
}
