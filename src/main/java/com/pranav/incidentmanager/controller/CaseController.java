package com.pranav.incidentmanager.controller;

import com.pranav.incidentmanager.dto.CaseRequestDTO;
import com.pranav.incidentmanager.dto.CaseResponseDTO;
import com.pranav.incidentmanager.dto.CaseAuditLogResponseDTO;
import com.pranav.incidentmanager.dto.CaseAssignmentRequestDTO;
import com.pranav.incidentmanager.dto.CaseCommentRequestDTO;
import com.pranav.incidentmanager.dto.CaseCommentResponseDTO;
import com.pranav.incidentmanager.dto.CasePauseRequestDTO;
import com.pranav.incidentmanager.dto.CaseRcaRequestDTO;
import com.pranav.incidentmanager.dto.CaseRcaResponseDTO;
import com.pranav.incidentmanager.dto.CaseSearchCriteriaDTO;
import com.pranav.incidentmanager.dto.CaseTimelineEventDTO;
import com.pranav.incidentmanager.dto.MajorIncidentRequestDTO;
import com.pranav.incidentmanager.dto.NotificationEventResponseDTO;
import com.pranav.incidentmanager.entity.Case;
import com.pranav.incidentmanager.entity.CaseStatus;
import com.pranav.incidentmanager.service.CaseAuditService;
import com.pranav.incidentmanager.service.CaseCommentService;
import com.pranav.incidentmanager.service.CaseRcaService;
import com.pranav.incidentmanager.service.CaseService;
import com.pranav.incidentmanager.service.CaseTimelineService;
import com.pranav.incidentmanager.service.NotificationService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/cases")
public class CaseController {

    private final CaseService caseService;
    private final CaseAuditService caseAuditService;
    private final CaseCommentService caseCommentService;
    private final NotificationService notificationService;
    private final CaseRcaService caseRcaService;
    private final CaseTimelineService caseTimelineService;

    public CaseController(CaseService caseService,
                          CaseAuditService caseAuditService,
                          CaseCommentService caseCommentService,
                          NotificationService notificationService,
                          CaseRcaService caseRcaService,
                          CaseTimelineService caseTimelineService) {
        this.caseService = caseService;
        this.caseAuditService = caseAuditService;
        this.caseCommentService = caseCommentService;
        this.notificationService = notificationService;
        this.caseRcaService = caseRcaService;
        this.caseTimelineService = caseTimelineService;
    }

    @PostMapping
    @PreAuthorize("hasAuthority('SERVICE_DESK')")
    public CaseResponseDTO createCase(@RequestBody CaseRequestDTO dto) {

        Case savedCase = caseService.createCase(dto);

        return mapToDTO(savedCase);
    }

    @GetMapping
    public Page<CaseResponseDTO> getAllCases(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size,
            @RequestParam(defaultValue = "id") String sortBy) {

        Pageable pageable = PageRequest.of(page, size, Sort.by(sortBy));

        return caseService.getAllCases(pageable)
                .map(this::mapToDTO);
    }

    @GetMapping("/search")
    public Page<CaseResponseDTO> searchCases(
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String severity,
            @RequestParam(required = false) String slaStatus,
            @RequestParam(required = false) Long teamId,
            @RequestParam(required = false) Long assigneeId,
            @RequestParam(required = false) Boolean majorIncident,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        CaseSearchCriteriaDTO criteria = new CaseSearchCriteriaDTO();
        criteria.setStatus(status);
        criteria.setSeverity(severity);
        criteria.setSlaStatus(slaStatus);
        criteria.setTeamId(teamId);
        criteria.setAssigneeId(assigneeId);
        criteria.setMajorIncident(majorIncident);
        criteria.setKeyword(keyword);

        Pageable pageable = PageRequest.of(page, size, Sort.by("id").descending());
        return caseService.searchCases(criteria, pageable).map(this::mapToDTO);
    }

    @GetMapping("/{id}")
    public CaseResponseDTO getCaseById(@PathVariable Long id) {

        Case c = caseService.getCaseById(id);
        return mapToDTO(c);
    }

    @GetMapping("/{id}/audit")
    public java.util.List<CaseAuditLogResponseDTO> getCaseAuditHistory(@PathVariable Long id) {
        caseService.getCaseById(id);
        return caseAuditService.getAuditHistory(id);
    }

    @GetMapping("/{id}/comments")
    public java.util.List<CaseCommentResponseDTO> getCaseComments(@PathVariable Long id) {
        caseService.getCaseById(id);
        return caseCommentService.getComments(id);
    }

    @GetMapping("/{id}/notifications")
    public java.util.List<NotificationEventResponseDTO> getCaseNotifications(@PathVariable Long id) {
        caseService.getCaseById(id);
        return notificationService.getCaseNotifications(id);
    }

    @GetMapping("/{id}/rca")
    public CaseRcaResponseDTO getCaseRca(@PathVariable Long id) {
        Case incident = caseService.getCaseById(id);
        return caseRcaService.getOrCreate(id, incident);
    }

    @GetMapping("/{id}/timeline")
    public java.util.List<CaseTimelineEventDTO> getCaseTimeline(@PathVariable Long id) {
        caseService.getCaseById(id);
        return caseTimelineService.getTimeline(id);
    }

    @PutMapping("/{id}")
    public CaseResponseDTO updateCase(@PathVariable Long id,
                                      @RequestBody CaseRequestDTO dto,
                                      Authentication authentication) {

        String role = authentication.getAuthorities()
                .iterator()
                .next()
                .getAuthority();

        Case updated = caseService.updateCase(id, dto, role);
        return mapToDTO(updated);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<String> deleteCase(@PathVariable Long id) {

        caseService.deleteCase(id);
        return ResponseEntity.ok("Case deleted successfully");
    }

    @PutMapping("/{id}/status")
    public CaseResponseDTO updateStatus(@PathVariable Long id,
                                        @RequestParam CaseStatus status,
                                        Authentication authentication) {

        String role = authentication.getAuthorities()
                .iterator()
                .next()
                .getAuthority();

        Case updated = caseService.updateStatus(id, status, role);

        return mapToDTO(updated);
    }

    @PutMapping("/{id}/reassign")
    public CaseResponseDTO reassignCase(@PathVariable Long id,
                                        @RequestParam Long teamId,
                                        Authentication authentication) {

        String role = authentication.getAuthorities()
                .iterator()
                .next()
                .getAuthority();

        Case updated = caseService.reassignCase(id, teamId, role);

        return mapToDTO(updated);
    }

    @PutMapping("/{id}/assign")
    public CaseResponseDTO assignCase(@PathVariable Long id,
                                      @RequestBody CaseAssignmentRequestDTO dto,
                                      Authentication authentication) {
        Case updated = caseService.assignCase(id, dto, authentication.getName());
        return mapToDTO(updated);
    }

    @PutMapping("/{id}/unassign")
    public CaseResponseDTO unassignCase(@PathVariable Long id,
                                        Authentication authentication) {
        Case updated = caseService.unassignCase(id, authentication.getName());
        return mapToDTO(updated);
    }

    @PostMapping("/{id}/comments")
    public CaseCommentResponseDTO addCaseComment(@PathVariable Long id,
                                                 @RequestBody CaseCommentRequestDTO dto,
                                                 Authentication authentication) {
        Case incident = caseService.getCaseById(id);
        return caseCommentService.addComment(incident, dto, authentication.getName());
    }

    @PutMapping("/{id}/sla/pause")
    public CaseResponseDTO pauseSla(@PathVariable Long id,
                                    @RequestBody CasePauseRequestDTO dto,
                                    Authentication authentication) {
        String role = authentication.getAuthorities()
                .iterator()
                .next()
                .getAuthority();

        Case updated = caseService.pauseSla(id, dto.getReason(), role);
        return mapToDTO(updated);
    }

    @PutMapping("/{id}/sla/resume")
    public CaseResponseDTO resumeSla(@PathVariable Long id,
                                     Authentication authentication) {
        String role = authentication.getAuthorities()
                .iterator()
                .next()
                .getAuthority();

        Case updated = caseService.resumeSla(id, role);
        return mapToDTO(updated);
    }

    @PutMapping("/{id}/rca")
    public CaseRcaResponseDTO updateCaseRca(@PathVariable Long id,
                                            @RequestBody CaseRcaRequestDTO dto,
                                            Authentication authentication) {
        Case incident = caseService.getCaseById(id);
        String changedBy = authentication.getName();
        return caseRcaService.upsert(incident, dto, changedBy);
    }

    @PutMapping("/{id}/major-incident/declare")
    public CaseResponseDTO declareMajorIncident(@PathVariable Long id,
                                                @RequestBody MajorIncidentRequestDTO dto,
                                                Authentication authentication) {
        Case updated = caseService.declareMajorIncident(id, dto.getReason(), authentication.getName());
        return mapToDTO(updated);
    }

    @PutMapping("/{id}/major-incident/resolve")
    public CaseResponseDTO resolveMajorIncident(@PathVariable Long id,
                                                @RequestBody MajorIncidentRequestDTO dto,
                                                Authentication authentication) {
        Case updated = caseService.resolveMajorIncident(id, dto.getReason(), authentication.getName());
        return mapToDTO(updated);
    }

    private CaseResponseDTO mapToDTO(Case c) {

        return new CaseResponseDTO(
                c.getId(),
                c.getTitle(),
                c.getDescription(),
                c.getSeverity().name(),
                c.getStatus().name(),
                c.getAssignmentGroup().getName(),
                c.getSlaTargetMinutes(),
                c.getSlaStatus().name(),
                c.getCreatedAt(),
                c.getAcknowledgedAt(),
                c.getResolvedAt(),
                c.getClosedAt(),
                c.getSlaDueAt(),
                c.getVersion(),
                c.getSlaPausedAt(),
                c.getTotalPausedMinutes(),
                c.getSlaPauseReason(),
                c.getMajorIncident(),
                c.getMajorIncidentDeclaredAt(),
                c.getAssignee() != null ? c.getAssignee().getId() : null,
                c.getAssignee() != null ? c.getAssignee().getEmail() : null
        );
    }
}
