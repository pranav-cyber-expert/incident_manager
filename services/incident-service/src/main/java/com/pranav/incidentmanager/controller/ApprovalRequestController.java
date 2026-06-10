package com.pranav.incidentmanager.controller;

import com.pranav.incidentmanager.dto.ApprovalDecisionDTO;
import com.pranav.incidentmanager.dto.ApprovalRequestCreateDTO;
import com.pranav.incidentmanager.dto.ApprovalRequestResponseDTO;
import com.pranav.incidentmanager.entity.Case;
import com.pranav.incidentmanager.service.ApprovalRequestService;
import com.pranav.incidentmanager.service.CaseService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/approvals")
public class ApprovalRequestController {

    private final ApprovalRequestService approvalRequestService;
    private final CaseService caseService;

    public ApprovalRequestController(ApprovalRequestService approvalRequestService,
                                     CaseService caseService) {
        this.approvalRequestService = approvalRequestService;
        this.caseService = caseService;
    }

    @GetMapping("/cases/{caseId}")
    public List<ApprovalRequestResponseDTO> getByCase(@PathVariable Long caseId) {
        caseService.getCaseById(caseId);
        return approvalRequestService.getByCase(caseId);
    }

    @PostMapping("/cases/{caseId}")
    public ApprovalRequestResponseDTO create(@PathVariable Long caseId,
                                             @RequestBody ApprovalRequestCreateDTO dto,
                                             Authentication authentication) {
        Case incident = caseService.getCaseById(caseId);
        return approvalRequestService.create(incident, dto, authentication.getName());
    }

    @PutMapping("/{id}/approve")
    @PreAuthorize("hasAuthority('MANAGER') or hasAuthority('ADMIN')")
    public ApprovalRequestResponseDTO approve(@PathVariable Long id,
                                              @RequestBody ApprovalDecisionDTO dto,
                                              Authentication authentication) {
        return approvalRequestService.approve(id, dto, authentication.getName());
    }

    @PutMapping("/{id}/reject")
    @PreAuthorize("hasAuthority('MANAGER') or hasAuthority('ADMIN')")
    public ApprovalRequestResponseDTO reject(@PathVariable Long id,
                                             @RequestBody ApprovalDecisionDTO dto,
                                             Authentication authentication) {
        return approvalRequestService.reject(id, dto, authentication.getName());
    }
}
