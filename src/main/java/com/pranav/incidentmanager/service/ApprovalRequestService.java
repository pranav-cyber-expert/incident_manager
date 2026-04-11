package com.pranav.incidentmanager.service;

import com.pranav.incidentmanager.dto.ApprovalDecisionDTO;
import com.pranav.incidentmanager.dto.ApprovalRequestCreateDTO;
import com.pranav.incidentmanager.dto.ApprovalRequestResponseDTO;
import com.pranav.incidentmanager.entity.*;
import com.pranav.incidentmanager.exception.ResourceNotFoundException;
import com.pranav.incidentmanager.repository.ApprovalRequestRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ApprovalRequestService {

    private final ApprovalRequestRepository approvalRequestRepository;
    private final CaseAuditService caseAuditService;

    public ApprovalRequestService(ApprovalRequestRepository approvalRequestRepository,
                                  CaseAuditService caseAuditService) {
        this.approvalRequestRepository = approvalRequestRepository;
        this.caseAuditService = caseAuditService;
    }

    public ApprovalRequestResponseDTO create(Case incident, ApprovalRequestCreateDTO dto, String requestedBy) {
        ApprovalRequest request = new ApprovalRequest();
        request.setIncident(incident);
        request.setApprovalType(ApprovalType.valueOf(dto.getApprovalType()));
        request.setStatus(ApprovalStatus.PENDING);
        request.setRequestedBy(requestedBy);
        request.setReason(dto.getReason());
        request.setCreatedAt(LocalDateTime.now());
        ApprovalRequest saved = approvalRequestRepository.save(request);
        caseAuditService.log(incident, "APPROVAL_REQUESTED", requestedBy, saved.getApprovalType() + ": " + saved.getReason());
        return map(saved);
    }

    public List<ApprovalRequestResponseDTO> getByCase(Long incidentId) {
        return approvalRequestRepository.findByIncidentIdOrderByCreatedAtDesc(incidentId).stream().map(this::map).toList();
    }

    public ApprovalRequestResponseDTO approve(Long id, ApprovalDecisionDTO dto, String reviewer) {
        ApprovalRequest request = approvalRequestRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Approval request not found"));
        request.setStatus(ApprovalStatus.APPROVED);
        request.setReviewedBy(reviewer);
        request.setDecisionNote(dto.getDecisionNote());
        request.setReviewedAt(LocalDateTime.now());
        ApprovalRequest saved = approvalRequestRepository.save(request);
        caseAuditService.log(saved.getIncident(), "APPROVAL_APPROVED", reviewer, saved.getApprovalType() + ": " + saved.getDecisionNote());
        return map(saved);
    }

    public ApprovalRequestResponseDTO reject(Long id, ApprovalDecisionDTO dto, String reviewer) {
        ApprovalRequest request = approvalRequestRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Approval request not found"));
        request.setStatus(ApprovalStatus.REJECTED);
        request.setReviewedBy(reviewer);
        request.setDecisionNote(dto.getDecisionNote());
        request.setReviewedAt(LocalDateTime.now());
        ApprovalRequest saved = approvalRequestRepository.save(request);
        caseAuditService.log(saved.getIncident(), "APPROVAL_REJECTED", reviewer, saved.getApprovalType() + ": " + saved.getDecisionNote());
        return map(saved);
    }

    private ApprovalRequestResponseDTO map(ApprovalRequest request) {
        return new ApprovalRequestResponseDTO(
                request.getId(),
                request.getIncident().getId(),
                request.getApprovalType().name(),
                request.getStatus().name(),
                request.getRequestedBy(),
                request.getReviewedBy(),
                request.getReason(),
                request.getDecisionNote(),
                request.getCreatedAt(),
                request.getReviewedAt()
        );
    }
}
