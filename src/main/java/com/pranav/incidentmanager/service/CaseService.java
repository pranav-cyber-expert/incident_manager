package com.pranav.incidentmanager.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pranav.incidentmanager.dto.CaseAssignmentRequestDTO;
import com.pranav.incidentmanager.dto.CaseRequestDTO;
import com.pranav.incidentmanager.dto.CaseSearchCriteriaDTO;
import com.pranav.incidentmanager.entity.*;
import com.pranav.incidentmanager.exception.BusinessRuleViolationException;
import com.pranav.incidentmanager.exception.ConflictException;
import com.pranav.incidentmanager.exception.ResourceNotFoundException;
import com.pranav.incidentmanager.repository.CaseRepository;
import com.pranav.incidentmanager.repository.TeamRepository;
import com.pranav.incidentmanager.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class CaseService {

    private final CaseRepository caseRepository;
    private final TeamRepository teamRepository;
    private final UserRepository userRepository;
    private final SlaService slaService;
    private final CaseAuditService caseAuditService;
    private final NotificationService notificationService;
    private final CaseRcaService caseRcaService;
    private final CaseCommentService caseCommentService;
    private final OutboxEventService outboxEventService;
    private final IncidentEventPayloadFactory incidentEventPayloadFactory;
    private final ObjectMapper objectMapper;
    private final IncidentMetricsService incidentMetricsService;

    public CaseService(CaseRepository caseRepository,
                       TeamRepository teamRepository,
                       UserRepository userRepository,
                       SlaService slaService,
                       CaseAuditService caseAuditService,
                       NotificationService notificationService,
                       CaseRcaService caseRcaService,
                       CaseCommentService caseCommentService,
                       OutboxEventService outboxEventService,
                       IncidentEventPayloadFactory incidentEventPayloadFactory,
                       ObjectMapper objectMapper,
                       IncidentMetricsService incidentMetricsService) {
        this.caseRepository = caseRepository;
        this.teamRepository = teamRepository;
        this.userRepository = userRepository;
        this.slaService = slaService;
        this.caseAuditService = caseAuditService;
        this.notificationService = notificationService;
        this.caseRcaService = caseRcaService;
        this.caseCommentService = caseCommentService;
        this.outboxEventService = outboxEventService;
        this.incidentEventPayloadFactory = incidentEventPayloadFactory;
        this.objectMapper = objectMapper;
        this.incidentMetricsService = incidentMetricsService;
    }

    public Case createCase(CaseRequestDTO dto) {
        long startNanos = System.nanoTime();

        Team team = teamRepository.findById(dto.getAssignmentGroupId())
                .orElseThrow(() -> new ResourceNotFoundException("Team not found"));

        Case caseObj = new Case();
        caseObj.setTitle(dto.getTitle());
        caseObj.setDescription(dto.getDescription());

        caseObj.setSeverity(
                CaseSeverity.valueOf(dto.getSeverity())
        );

        caseObj.setStatus(CaseStatus.OPEN);
        caseObj.setCreatedAt(LocalDateTime.now());
        caseObj.setTotalPausedMinutes(0L);
        caseObj.setMajorIncident(isHighSeverity(caseObj.getSeverity()));
        if (Boolean.TRUE.equals(caseObj.getMajorIncident())) {
            caseObj.setMajorIncidentDeclaredAt(LocalDateTime.now());
        }
        caseObj.setSlaTargetMinutes(slaService.resolveTargetMinutes(caseObj.getSeverity()));
        caseObj.setSlaDueAt(slaService.calculateDueAt(caseObj.getCreatedAt(), caseObj.getSeverity()));
        caseObj.setSlaStatus(SlaStatus.ON_TRACK);
        caseObj.setAssignmentGroup(team);

        Case savedCase = caseRepository.save(caseObj);
        caseAuditService.log(
                savedCase,
                "CASE_CREATED",
                "SYSTEM",
                "Created case with severity " + savedCase.getSeverity()
                        + ", assignment group " + savedCase.getAssignmentGroup().getName()
                        + ", SLA due at " + savedCase.getSlaDueAt()
        );
        publishCaseEvent("CASE_CREATED", savedCase);
        incidentMetricsService.recordCaseCreated(
                savedCase.getSeverity(),
                Boolean.TRUE.equals(savedCase.getMajorIncident()),
                System.nanoTime() - startNanos
        );
        return savedCase;
    }

    public List<Case> getAllCases() {
        List<Case> incidents = caseRepository.findAll();
        boolean changed = false;

        for (Case incident : incidents) {
            changed = ensureSlaFieldsInitialized(incident) || changed;
        }

        if (changed) {
            caseRepository.saveAll(incidents);
        }

        return incidents;
    }

    public Page<Case> getAllCases(Pageable pageable) {
        Page<Case> incidents = caseRepository.findAll(pageable);
        boolean changed = false;

        for (Case incident : incidents.getContent()) {
            changed = ensureSlaFieldsInitialized(incident) || changed;
        }

        if (changed) {
            caseRepository.saveAll(incidents.getContent());
        }

        return incidents;
    }

    public Page<Case> searchCases(CaseSearchCriteriaDTO criteria, Pageable pageable) {
        return caseRepository.search(criteria, pageable);
    }

    public Case getCaseById(Long id) {
        Case incident = caseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Case not found"));

        if (ensureSlaFieldsInitialized(incident)) {
            return caseRepository.save(incident);
        }

        return incident;
    }

    public Case updateCase(Long id, CaseRequestDTO dto, String userRole) {

        Case existingCase = caseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Case not found"));

        if (CaseStatus.CLOSED.equals(existingCase.getStatus())) {
            throw new BusinessRuleViolationException("Closed case cannot be modified");
        }

        Team team = teamRepository.findById(dto.getAssignmentGroupId())
                .orElseThrow(() -> new ResourceNotFoundException("Team not found"));

        existingCase.setTitle(dto.getTitle());
        existingCase.setDescription(dto.getDescription());
        CaseSeverity previousSeverity = existingCase.getSeverity();
        String previousTeamName = existingCase.getAssignmentGroup().getName();
        CaseSeverity requestedSeverity = CaseSeverity.valueOf(dto.getSeverity());

        validateSeverityChange(previousSeverity, requestedSeverity, dto.getSeverityChangeReason(), userRole);

        existingCase.setSeverity(requestedSeverity);

        existingCase.setAssignmentGroup(team);
        recalculateSla(existingCase);
        updateHighSeverityTracking(existingCase, previousSeverity);

        Case savedCase = caseRepository.save(existingCase);
        caseAuditService.log(
                savedCase,
                "CASE_UPDATED",
                userRole,
                "Updated severity from " + previousSeverity + " to " + savedCase.getSeverity()
                        + ", assignment group from " + previousTeamName + " to " + savedCase.getAssignmentGroup().getName()
        );
        publishCaseEvent("CASE_UPDATED", savedCase);
        return savedCase;
    }

    public void deleteCase(Long id) {

        Case existingCase = caseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Case not found"));

        notificationService.deleteNotifications(existingCase.getId());
        caseRcaService.deleteByIncidentId(existingCase.getId());
        caseCommentService.deleteByIncidentId(existingCase.getId());
        caseAuditService.deleteAuditHistory(existingCase.getId());
        publishCaseDeletionEvent(existingCase);
        caseRepository.delete(existingCase);
    }

    public Case updateStatus(Long caseId,
                             CaseStatus newStatus,
                             String userRole) {

        Case c = caseRepository.findById(caseId)
                .orElseThrow(() -> new ResourceNotFoundException("Case not found"));

        CaseStatus currentStatus = c.getStatus();

        if (CaseStatus.CLOSED.equals(currentStatus)) {
            throw new BusinessRuleViolationException("Closed case cannot be modified");
        }

        if (CaseStatus.CLOSED.equals(newStatus)) {

            if (!"MANAGER".equals(userRole)) {
                throw new BusinessRuleViolationException("Only MANAGER can close case");
            }

            if (!CaseStatus.IN_PROGRESS.equals(currentStatus)) {
                throw new BusinessRuleViolationException("Case must be IN_PROGRESS before closing");
            }

        } else if (CaseStatus.IN_PROGRESS.equals(newStatus)) {

            if (!"ENGINEER".equals(userRole)) {
                throw new BusinessRuleViolationException("Only ENGINEER can move to IN_PROGRESS");
            }

            if (!CaseStatus.OPEN.equals(currentStatus)) {
                throw new BusinessRuleViolationException("Case must be OPEN before moving to IN_PROGRESS");
            }

            if (c.getAcknowledgedAt() == null) {
                c.setAcknowledgedAt(LocalDateTime.now());
            }

        } else {
            throw new BusinessRuleViolationException("Invalid status transition");
        }

        c.setStatus(newStatus);
        if (CaseStatus.CLOSED.equals(newStatus)) {
            LocalDateTime now = LocalDateTime.now();
            c.setResolvedAt(now);
            c.setClosedAt(now);
        }
        c.setSlaStatus(slaService.calculateStatus(c, LocalDateTime.now()));
        Case savedCase = caseRepository.save(c);
        caseAuditService.log(
                savedCase,
                "STATUS_CHANGED",
                userRole,
                "Status changed from " + currentStatus + " to " + newStatus
        );
        publishCaseEvent("CASE_STATUS_CHANGED", savedCase);
        return savedCase;
    }

    public Case pauseSla(Long caseId, String reason, String userRole) {
        Case incident = caseRepository.findById(caseId)
                .orElseThrow(() -> new ResourceNotFoundException("Case not found"));

        if (incident.getStatus() == CaseStatus.CLOSED) {
            throw new BusinessRuleViolationException("Closed case SLA cannot be paused");
        }
        if (incident.getSlaPausedAt() != null) {
            throw new ConflictException("SLA is already paused for this case");
        }
        if (reason == null || reason.isBlank()) {
            throw new BusinessRuleViolationException("Pause reason is required");
        }

        incident.setSlaPausedAt(LocalDateTime.now());
        incident.setSlaPauseReason(reason);
        incident.setSlaStatus(SlaStatus.PAUSED);
        Case savedCase = caseRepository.save(incident);
        caseAuditService.log(savedCase, "SLA_PAUSED", userRole, "Paused SLA with reason: " + reason);
        publishCaseEvent("SLA_PAUSED", savedCase);
        return savedCase;
    }

    public Case resumeSla(Long caseId, String userRole) {
        Case incident = caseRepository.findById(caseId)
                .orElseThrow(() -> new ResourceNotFoundException("Case not found"));

        if (incident.getSlaPausedAt() == null) {
            throw new ConflictException("SLA is not paused for this case");
        }

        LocalDateTime pausedAt = incident.getSlaPausedAt();
        long pausedMinutes = java.time.Duration.between(pausedAt, LocalDateTime.now()).toMinutes();
        long existingPausedMinutes = incident.getTotalPausedMinutes() != null ? incident.getTotalPausedMinutes() : 0L;
        incident.setTotalPausedMinutes(existingPausedMinutes + pausedMinutes);
        incident.setSlaDueAt(incident.getSlaDueAt().plusMinutes(pausedMinutes));
        incident.setSlaPausedAt(null);
        incident.setSlaPauseReason(null);
        incident.setSlaStatus(slaService.calculateStatus(incident, LocalDateTime.now()));

        Case savedCase = caseRepository.save(incident);
        caseAuditService.log(savedCase, "SLA_RESUMED", userRole, "Resumed SLA after " + pausedMinutes + " paused minutes");
        publishCaseEvent("SLA_RESUMED", savedCase);
        return savedCase;
    }

    public Case reassignCase(Long caseId,
                             Long newTeamId,
                             String userRole) {

        Case c = caseRepository.findById(caseId)
                .orElseThrow(() -> new ResourceNotFoundException("Case not found"));

        if (CaseStatus.CLOSED.equals(c.getStatus())) {
            throw new BusinessRuleViolationException("Closed case cannot be reassigned");
        }

        if (!"MANAGER".equals(userRole)) {
            throw new BusinessRuleViolationException("Only MANAGER can reassign case");
        }

        Team newTeam = teamRepository.findById(newTeamId)
                .orElseThrow(() -> new ResourceNotFoundException("Team not found"));

        String previousTeamName = c.getAssignmentGroup().getName();
        c.setAssignmentGroup(newTeam);

        Case savedCase = caseRepository.save(c);
        caseAuditService.log(
                savedCase,
                "CASE_REASSIGNED",
                userRole,
                "Assignment group changed from " + previousTeamName + " to " + newTeam.getName()
        );
        publishCaseEvent("CASE_REASSIGNED", savedCase);
        return savedCase;
    }

    public Case assignCase(Long caseId, CaseAssignmentRequestDTO dto, String actor) {
        Case incident = caseRepository.findById(caseId)
                .orElseThrow(() -> new ResourceNotFoundException("Case not found"));

        User assignee = userRepository.findById(dto.getAssigneeId())
                .orElseThrow(() -> new ResourceNotFoundException("Assignee not found"));

        String previousAssignee = incident.getAssignee() != null ? incident.getAssignee().getEmail() : "UNASSIGNED";
        incident.setAssignee(assignee);
        Case savedCase = caseRepository.save(incident);
        caseAuditService.log(
                savedCase,
                "CASE_ASSIGNED",
                actor,
                "Case assignee changed from " + previousAssignee + " to " + assignee.getEmail()
        );
        publishCaseEvent("CASE_ASSIGNED", savedCase);
        return savedCase;
    }

    public Case unassignCase(Long caseId, String actor) {
        Case incident = caseRepository.findById(caseId)
                .orElseThrow(() -> new ResourceNotFoundException("Case not found"));

        String previousAssignee = incident.getAssignee() != null ? incident.getAssignee().getEmail() : "UNASSIGNED";
        incident.setAssignee(null);
        Case savedCase = caseRepository.save(incident);
        caseAuditService.log(
                savedCase,
                "CASE_UNASSIGNED",
                actor,
                "Case assignee changed from " + previousAssignee + " to UNASSIGNED"
        );
        publishCaseEvent("CASE_UNASSIGNED", savedCase);
        return savedCase;
    }

    public List<Case> refreshSlaStatuses() {
        List<Case> openCases = caseRepository.findByStatusNot(CaseStatus.CLOSED);
        LocalDateTime now = LocalDateTime.now();

        for (Case incident : openCases) {
            ensureSlaFieldsInitialized(incident);
            SlaStatus previousStatus = incident.getSlaStatus();
            SlaStatus newStatus = slaService.calculateStatus(incident, now);
            incident.setSlaStatus(newStatus);
            if (previousStatus != newStatus) {
                notificationService.handleSlaTransition(incident, previousStatus, newStatus);
                publishCaseEvent("SLA_STATUS_CHANGED", incident);
            }
        }

        caseRepository.saveAll(openCases);
        return openCases;
    }

    public Case declareMajorIncident(Long caseId, String reason, String actor) {
        Case incident = caseRepository.findById(caseId)
                .orElseThrow(() -> new ResourceNotFoundException("Case not found"));

        if (Boolean.TRUE.equals(incident.getMajorIncident())) {
            throw new ConflictException("Case is already marked as a major incident");
        }
        if (reason == null || reason.isBlank()) {
            throw new BusinessRuleViolationException("Major incident declaration reason is required");
        }

        incident.setMajorIncident(true);
        incident.setMajorIncidentDeclaredAt(LocalDateTime.now());
        if (incident.getSeverity() == CaseSeverity.MEDIUM || incident.getSeverity() == CaseSeverity.LOW) {
            incident.setSeverity(CaseSeverity.HIGH);
            recalculateSla(incident);
        }

        Case savedCase = caseRepository.save(incident);
        caseAuditService.log(savedCase, "MAJOR_INCIDENT_DECLARED", actor, reason);
        publishCaseEvent("MAJOR_INCIDENT_DECLARED", savedCase);
        return savedCase;
    }

    public Case resolveMajorIncident(Long caseId, String reason, String actor) {
        Case incident = caseRepository.findById(caseId)
                .orElseThrow(() -> new ResourceNotFoundException("Case not found"));

        if (!Boolean.TRUE.equals(incident.getMajorIncident())) {
            throw new ConflictException("Case is not currently a major incident");
        }
        if (reason == null || reason.isBlank()) {
            throw new BusinessRuleViolationException("Major incident resolution reason is required");
        }

        incident.setMajorIncident(false);
        incident.setMajorIncidentDeclaredAt(null);

        Case savedCase = caseRepository.save(incident);
        caseAuditService.log(savedCase, "MAJOR_INCIDENT_RESOLVED", actor, reason);
        publishCaseEvent("MAJOR_INCIDENT_RESOLVED", savedCase);
        return savedCase;
    }

    private void recalculateSla(Case incident) {
        LocalDateTime baseline = incident.getCreatedAt() != null
                ? incident.getCreatedAt()
                : LocalDateTime.now();
        long pausedMinutes = incident.getTotalPausedMinutes() != null ? incident.getTotalPausedMinutes() : 0L;
        incident.setSlaTargetMinutes(slaService.resolveTargetMinutes(incident.getSeverity()));
        incident.setSlaDueAt(slaService.calculateDueAt(baseline, incident.getSeverity()).plusMinutes(pausedMinutes));
        incident.setSlaStatus(slaService.calculateStatus(incident, LocalDateTime.now()));
    }

    private boolean ensureSlaFieldsInitialized(Case incident) {
        boolean changed = false;

        if (incident.getCreatedAt() == null) {
            incident.setCreatedAt(LocalDateTime.now());
            changed = true;
        }

        if (incident.getTotalPausedMinutes() == null) {
            incident.setTotalPausedMinutes(0L);
            changed = true;
        }

        if (incident.getMajorIncident() == null) {
            incident.setMajorIncident(isHighSeverity(incident.getSeverity()));
            if (Boolean.TRUE.equals(incident.getMajorIncident()) && incident.getMajorIncidentDeclaredAt() == null) {
                incident.setMajorIncidentDeclaredAt(LocalDateTime.now());
            }
            changed = true;
        }

        if (incident.getSlaTargetMinutes() == null) {
            incident.setSlaTargetMinutes(slaService.resolveTargetMinutes(incident.getSeverity()));
            changed = true;
        }

        if (incident.getSlaDueAt() == null) {
            incident.setSlaDueAt(slaService.calculateDueAt(incident.getCreatedAt(), incident.getSeverity()));
            changed = true;
        }

        SlaStatus calculatedStatus = slaService.calculateStatus(incident, LocalDateTime.now());
        if (incident.getSlaStatus() != calculatedStatus) {
            incident.setSlaStatus(calculatedStatus);
            changed = true;
        }

        return changed;
    }

    private void validateSeverityChange(CaseSeverity currentSeverity,
                                        CaseSeverity newSeverity,
                                        String severityChangeReason,
                                        String userRole) {
        if (currentSeverity == newSeverity) {
            return;
        }

        boolean isDowngrade = newSeverity.ordinal() < currentSeverity.ordinal();
        if (isDowngrade) {
            if (!"MANAGER".equals(userRole) && !"ADMIN".equals(userRole)) {
                throw new BusinessRuleViolationException("Only MANAGER or ADMIN can downgrade severity");
            }
            if (severityChangeReason == null || severityChangeReason.isBlank()) {
                throw new BusinessRuleViolationException("Severity downgrade reason is required");
            }
        }
    }

    private boolean isHighSeverity(CaseSeverity severity) {
        return severity == CaseSeverity.CRITICAL || severity == CaseSeverity.HIGH;
    }

    private void updateHighSeverityTracking(Case incident, CaseSeverity previousSeverity) {
        boolean wasMajorIncident = isHighSeverity(previousSeverity);
        boolean isMajorIncident = isHighSeverity(incident.getSeverity());

        incident.setMajorIncident(isMajorIncident);
        if (!wasMajorIncident && isMajorIncident) {
            incident.setMajorIncidentDeclaredAt(LocalDateTime.now());
        }
        if (wasMajorIncident && !isMajorIncident) {
            incident.setMajorIncidentDeclaredAt(null);
        }
    }

    private void publishCaseEvent(String eventType, Case incident) {
        outboxEventService.createEvent(
                OutboxAggregateType.CASE,
                incident.getId(),
                eventType,
                serializePayload(eventType, incident)
        );
    }

    private void publishCaseDeletionEvent(Case incident) {
        outboxEventService.createEvent(
                OutboxAggregateType.CASE,
                incident.getId(),
                "CASE_DELETED",
                serializePayload("CASE_DELETED", incident)
        );
    }

    private String serializePayload(String eventType, Case incident) {
        try {
            return objectMapper.writeValueAsString(incidentEventPayloadFactory.build(eventType, incident));
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to serialize incident event payload", ex);
        }
    }
}
