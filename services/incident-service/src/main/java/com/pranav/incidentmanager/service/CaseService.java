package com.pranav.incidentmanager.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pranav.incidentmanager.dto.CaseAssignmentRequestDTO;
import com.pranav.incidentmanager.dto.CaseRequestDTO;
import com.pranav.incidentmanager.dto.CaseSearchCriteriaDTO;
import com.pranav.incidentmanager.dto.IdentityTeamReferenceDTO;
import com.pranav.incidentmanager.dto.IdentityUserReferenceDTO;
import com.pranav.incidentmanager.entity.Case;
import com.pranav.incidentmanager.entity.CaseSeverity;
import com.pranav.incidentmanager.entity.CaseStatus;
import com.pranav.incidentmanager.entity.Impact;
import com.pranav.incidentmanager.entity.OutboxAggregateType;
import com.pranav.incidentmanager.entity.Priority;
import com.pranav.incidentmanager.entity.SlaStatus;
import com.pranav.incidentmanager.entity.Urgency;
import com.pranav.incidentmanager.exception.BusinessRuleViolationException;
import com.pranav.incidentmanager.exception.ConflictException;
import com.pranav.incidentmanager.exception.ResourceNotFoundException;
import com.pranav.incidentmanager.repository.CaseRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

@Service
public class CaseService {

    private final CaseRepository caseRepository;
    private final IdentityReferenceService identityReferenceService;
    private final SlaService slaService;
    private final CaseAuditService caseAuditService;
    private final NotificationService notificationService;
    private final CaseRcaService caseRcaService;
    private final CaseCommentService caseCommentService;
    private final OutboxEventService outboxEventService;
    private final IncidentEventPayloadFactory incidentEventPayloadFactory;
    private final ObjectMapper objectMapper;
    private final IncidentMetricsService incidentMetricsService;
    private final PriorityCalculationService priorityCalculationService;

    public CaseService(CaseRepository caseRepository,
                       IdentityReferenceService identityReferenceService,
                       SlaService slaService,
                       CaseAuditService caseAuditService,
                       NotificationService notificationService,
                       CaseRcaService caseRcaService,
                       CaseCommentService caseCommentService,
                       OutboxEventService outboxEventService,
                       IncidentEventPayloadFactory incidentEventPayloadFactory,
                       ObjectMapper objectMapper,
                       IncidentMetricsService incidentMetricsService,
                       PriorityCalculationService priorityCalculationService) {
        this.caseRepository = caseRepository;
        this.identityReferenceService = identityReferenceService;
        this.slaService = slaService;
        this.caseAuditService = caseAuditService;
        this.notificationService = notificationService;
        this.caseRcaService = caseRcaService;
        this.caseCommentService = caseCommentService;
        this.outboxEventService = outboxEventService;
        this.incidentEventPayloadFactory = incidentEventPayloadFactory;
        this.objectMapper = objectMapper;
        this.incidentMetricsService = incidentMetricsService;
        this.priorityCalculationService = priorityCalculationService;
    }

    public Case createCase(CaseRequestDTO dto) {
        long startNanos = System.nanoTime();
        IdentityTeamReferenceDTO team = identityReferenceService.getTeamById(dto.getAssignmentGroupId());

        Case caseObj = new Case();
        caseObj.setTitle(dto.getTitle());
        caseObj.setDescription(dto.getDescription());
        caseObj.setSeverity(CaseSeverity.valueOf(dto.getSeverity()));
        Impact impact = parseImpact(dto.getImpact());
        Urgency urgency = parseUrgency(dto.getUrgency());
        caseObj.setImpact(impact);
        caseObj.setUrgency(urgency);
        caseObj.setPriority(priorityCalculationService.calculate(impact, urgency));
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
        caseObj.setAckSlaDueAt(slaService.calculateAckDueAt(caseObj.getCreatedAt(), caseObj.getSeverity()));
        caseObj.setAckSlaStatus(SlaStatus.ON_TRACK);
        caseObj.setAssignmentGroupId(team.getId());
        caseObj.setAssignmentGroupName(team.getName());

        Case savedCase = caseRepository.save(caseObj);
        caseAuditService.log(
                savedCase,
                "CASE_CREATED",
                "SYSTEM",
                "Created case with severity " + savedCase.getSeverity()
                        + ", impact " + savedCase.getImpact()
                        + ", urgency " + savedCase.getUrgency()
                        + ", priority " + savedCase.getPriority()
                        + ", assignment group " + savedCase.getAssignmentGroupName()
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
        List<Case> incidents = caseRepository.findByDeletedAtIsNull();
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
        Page<Case> incidents = caseRepository.findByDeletedAtIsNull(pageable);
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

        if (incident.getDeletedAt() != null) {
            return incident;
        }

        if (ensureSlaFieldsInitialized(incident)) {
            return caseRepository.save(incident);
        }

        return incident;
    }

    public Case updateCase(Long id, CaseRequestDTO dto, String userRole) {
        Case existingCase = caseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Case not found"));

        ensureNotArchived(existingCase);
        ensureNotTerminal(existingCase.getStatus(), "Case cannot be modified");

        IdentityTeamReferenceDTO team = identityReferenceService.getTeamById(dto.getAssignmentGroupId());

        existingCase.setTitle(dto.getTitle());
        existingCase.setDescription(dto.getDescription());
        CaseSeverity previousSeverity = existingCase.getSeverity();
        Impact previousImpact = existingCase.getImpact();
        Urgency previousUrgency = existingCase.getUrgency();
        Priority previousPriority = existingCase.getPriority();
        String previousTeamName = existingCase.getAssignmentGroupName();
        CaseSeverity requestedSeverity = CaseSeverity.valueOf(dto.getSeverity());
        Impact requestedImpact = parseImpact(dto.getImpact());
        Urgency requestedUrgency = parseUrgency(dto.getUrgency());

        validateSeverityChange(previousSeverity, requestedSeverity, dto.getSeverityChangeReason(), userRole);

        existingCase.setSeverity(requestedSeverity);
        existingCase.setImpact(requestedImpact);
        existingCase.setUrgency(requestedUrgency);
        existingCase.setPriority(priorityCalculationService.calculate(requestedImpact, requestedUrgency));
        existingCase.setAssignmentGroupId(team.getId());
        existingCase.setAssignmentGroupName(team.getName());
        recalculateSla(existingCase);
        updateHighSeverityTracking(existingCase, previousSeverity);

        Case savedCase = caseRepository.save(existingCase);
        caseAuditService.log(
                savedCase,
                "CASE_UPDATED",
                userRole,
                "Updated severity from " + previousSeverity + " to " + savedCase.getSeverity()
                        + ", impact from " + previousImpact + " to " + savedCase.getImpact()
                        + ", urgency from " + previousUrgency + " to " + savedCase.getUrgency()
                        + ", priority from " + previousPriority + " to " + savedCase.getPriority()
                        + ", assignment group from " + previousTeamName + " to " + savedCase.getAssignmentGroupName()
        );
        publishCaseEvent("CASE_UPDATED", savedCase);
        return savedCase;
    }

    public Case archiveCase(Long id, String reason, String actorRole, String actor) {
        Case existingCase = caseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Case not found"));

        ensureNotArchived(existingCase);
        requireAnyRole(actorRole, "MANAGER", "ADMIN");
        requireReason(reason, "Archive reason is required");

        existingCase.setDeletedAt(LocalDateTime.now());
        existingCase.setDeletedBy(actor);
        existingCase.setDeletionReason(reason);

        Case savedCase = caseRepository.save(existingCase);
        caseAuditService.log(savedCase, "CASE_ARCHIVED", actor, "Archived case. Reason: " + reason);
        publishCaseEvent("CASE_ARCHIVED", savedCase);
        return savedCase;
    }

    public Case deleteCase(Long id, String reason, String actorRole, String actor) {
        return archiveCase(id, reason, actorRole, actor);
    }

    public Case updateStatus(Long caseId, CaseStatus newStatus, String reason, String userRole) {
        Case c = caseRepository.findById(caseId)
                .orElseThrow(() -> new ResourceNotFoundException("Case not found"));

        ensureNotArchived(c);
        ensureSlaFieldsInitialized(c);
        CaseStatus currentStatus = c.getStatus();

        validateStatusTransition(currentStatus, newStatus, userRole, reason);
        LifecycleEvent lifecycleEvent = lifecycleEventFor(currentStatus, newStatus);
        applyStatusSideEffects(c, newStatus);
        c.setStatus(newStatus);
        c.setSlaStatus(slaService.calculateStatus(c, LocalDateTime.now()));
        c.setAckSlaStatus(slaService.calculateAckStatus(c, LocalDateTime.now()));
        Case savedCase = caseRepository.save(c);
        caseAuditService.log(savedCase, lifecycleEvent.auditAction(), userRole, lifecycleEvent.auditMessage(currentStatus, newStatus, reason));
        publishCaseEvent(lifecycleEvent.eventType(), savedCase);
        return savedCase;
    }

    public Case pauseSla(Long caseId, String reason, String userRole) {
        Case incident = caseRepository.findById(caseId)
                .orElseThrow(() -> new ResourceNotFoundException("Case not found"));

        ensureNotArchived(incident);
        ensureNotTerminal(incident.getStatus(), "Terminal case SLA cannot be paused");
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

        ensureNotArchived(incident);
        ensureNotTerminal(incident.getStatus(), "Terminal case SLA cannot be resumed");
        if (incident.getSlaPausedAt() == null) {
            throw new ConflictException("SLA is not paused for this case");
        }

        LocalDateTime pausedAt = incident.getSlaPausedAt();
        long pausedMinutes = Duration.between(pausedAt, LocalDateTime.now()).toMinutes();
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

    public Case reassignCase(Long caseId, Long newTeamId, String userRole) {
        Case c = caseRepository.findById(caseId)
                .orElseThrow(() -> new ResourceNotFoundException("Case not found"));

        ensureNotArchived(c);
        ensureNotTerminal(c.getStatus(), "Case cannot be reassigned");

        if (!"MANAGER".equals(userRole)) {
            throw new BusinessRuleViolationException("Only MANAGER can reassign case");
        }

        IdentityTeamReferenceDTO newTeam = identityReferenceService.getTeamById(newTeamId);

        String previousTeamName = c.getAssignmentGroupName();
        c.setAssignmentGroupId(newTeam.getId());
        c.setAssignmentGroupName(newTeam.getName());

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

        ensureNotArchived(incident);
        ensureNotTerminal(incident.getStatus(), "Case cannot be assigned");

        IdentityUserReferenceDTO assignee = identityReferenceService.getUserById(dto.getAssigneeId());

        String previousAssignee = incident.getAssigneeEmail() != null ? incident.getAssigneeEmail() : "UNASSIGNED";
        incident.setAssigneeId(assignee.getId());
        incident.setAssigneeEmail(assignee.getEmail());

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

        ensureNotArchived(incident);
        ensureNotTerminal(incident.getStatus(), "Case cannot be unassigned");

        String previousAssignee = incident.getAssigneeEmail() != null ? incident.getAssigneeEmail() : "UNASSIGNED";
        incident.setAssigneeId(null);
        incident.setAssigneeEmail(null);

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
        List<Case> openCases = caseRepository.findByStatusNotInAndDeletedAtIsNull(terminalStatusList());
        LocalDateTime now = LocalDateTime.now();

        for (Case incident : openCases) {
            SlaStatus previousStatus = incident.getSlaStatus();
            SlaStatus previousAckStatus = incident.getAckSlaStatus();
            ensureSlaFieldsInitialized(incident);
            if (previousStatus == null) {
                previousStatus = incident.getSlaStatus();
            }
            if (previousAckStatus == null) {
                previousAckStatus = incident.getAckSlaStatus();
            }
            SlaStatus newStatus = slaService.calculateStatus(incident, now);
            SlaStatus newAckStatus = slaService.calculateAckStatus(incident, now);
            incident.setSlaStatus(newStatus);
            incident.setAckSlaStatus(newAckStatus);
            if (previousStatus != newStatus) {
                notificationService.handleSlaTransition(incident, previousStatus, newStatus);
                publishCaseEvent("SLA_STATUS_CHANGED", incident);
            }
            if (previousAckStatus != newAckStatus) {
                publishCaseEvent("ACK_SLA_STATUS_CHANGED", incident);
            }
        }

        caseRepository.saveAll(openCases);
        return openCases;
    }

    public Case declareMajorIncident(Long caseId, String reason, String actor) {
        Case incident = caseRepository.findById(caseId)
                .orElseThrow(() -> new ResourceNotFoundException("Case not found"));

        ensureNotArchived(incident);
        ensureNotTerminal(incident.getStatus(), "Major incident state cannot be changed");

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

        ensureNotArchived(incident);
        ensureNotTerminal(incident.getStatus(), "Major incident state cannot be changed");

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

    public void ensureCaseCanBeMutated(Case incident, String message) {
        ensureNotArchived(incident);
        ensureNotTerminal(incident.getStatus(), message);
    }

    private void recalculateSla(Case incident) {
        LocalDateTime baseline = incident.getCreatedAt() != null ? incident.getCreatedAt() : LocalDateTime.now();
        long pausedMinutes = incident.getTotalPausedMinutes() != null ? incident.getTotalPausedMinutes() : 0L;
        incident.setSlaTargetMinutes(slaService.resolveTargetMinutes(incident.getSeverity()));
        incident.setSlaDueAt(slaService.calculateDueAt(baseline, incident.getSeverity()).plusMinutes(pausedMinutes));
        incident.setSlaStatus(slaService.calculateStatus(incident, LocalDateTime.now()));
        if (incident.getAcknowledgedAt() == null) {
            incident.setAckSlaDueAt(slaService.calculateAckDueAt(baseline, incident.getSeverity()));
            incident.setAckSlaStatus(slaService.calculateAckStatus(incident, LocalDateTime.now()));
        }
    }

    private void validateStatusTransition(CaseStatus currentStatus,
                                          CaseStatus newStatus,
                                          String userRole,
                                          String reason) {
        if (newStatus == null) {
            throw new BusinessRuleViolationException("Status is required");
        }
        ensureNotTerminal(currentStatus, "Terminal case cannot be modified");

        switch (newStatus) {
            case ACKNOWLEDGED -> {
                requireCurrentStatus(currentStatus, CaseStatus.OPEN, newStatus);
                requireAnyRole(userRole, "ENGINEER", "MANAGER", "ADMIN");
            }
            case IN_PROGRESS -> {
                if (CaseStatus.ACKNOWLEDGED.equals(currentStatus)) {
                    requireAnyRole(userRole, "ENGINEER", "MANAGER", "ADMIN");
                } else if (CaseStatus.RESOLVED.equals(currentStatus)) {
                    requireAnyRole(userRole, "ENGINEER", "MANAGER", "ADMIN");
                    requireReason(reason, "Reopen reason is required");
                } else {
                    throw new BusinessRuleViolationException("Invalid status transition from " + currentStatus + " to " + newStatus);
                }
            }
            case RESOLVED -> {
                requireCurrentStatus(currentStatus, CaseStatus.IN_PROGRESS, newStatus);
                requireAnyRole(userRole, "ENGINEER", "MANAGER", "ADMIN");
                requireReason(reason, "Resolution reason is required");
            }
            case CLOSED -> {
                requireCurrentStatus(currentStatus, CaseStatus.RESOLVED, newStatus);
                requireAnyRole(userRole, "MANAGER", "ADMIN", "SERVICE_DESK");
                requireReason(reason, "Closure reason is required");
            }
            case CANCELLED -> {
                if (!Set.of(CaseStatus.OPEN, CaseStatus.ACKNOWLEDGED, CaseStatus.IN_PROGRESS).contains(currentStatus)) {
                    throw new BusinessRuleViolationException("Invalid status transition from " + currentStatus + " to " + newStatus);
                }
                requireAnyRole(userRole, "MANAGER", "ADMIN");
                requireReason(reason, "Cancellation reason is required");
            }
            case OPEN -> throw new BusinessRuleViolationException("Invalid status transition from " + currentStatus + " to " + newStatus);
        }
    }

    private LifecycleEvent lifecycleEventFor(CaseStatus currentStatus, CaseStatus newStatus) {
        if (CaseStatus.ACKNOWLEDGED.equals(newStatus)) {
            return new LifecycleEvent("CASE_ACKNOWLEDGED", "CASE_ACKNOWLEDGED", "Ownership accepted");
        }
        if (CaseStatus.IN_PROGRESS.equals(newStatus) && CaseStatus.ACKNOWLEDGED.equals(currentStatus)) {
            return new LifecycleEvent("CASE_WORK_STARTED", "CASE_WORK_STARTED", "Active work started");
        }
        if (CaseStatus.RESOLVED.equals(newStatus)) {
            return new LifecycleEvent("CASE_RESOLVED", "CASE_RESOLVED", "Case resolved");
        }
        if (CaseStatus.CLOSED.equals(newStatus)) {
            return new LifecycleEvent("CASE_CLOSED", "CASE_CLOSED", "Case closed");
        }
        if (CaseStatus.IN_PROGRESS.equals(newStatus) && CaseStatus.RESOLVED.equals(currentStatus)) {
            return new LifecycleEvent("CASE_REOPENED", "CASE_REOPENED", "Case reopened");
        }
        if (CaseStatus.CANCELLED.equals(newStatus)) {
            return new LifecycleEvent("CASE_CANCELLED", "CASE_CANCELLED", "Case cancelled");
        }
        throw new BusinessRuleViolationException("Invalid status transition from " + currentStatus + " to " + newStatus);
    }

    private void applyStatusSideEffects(Case incident, CaseStatus newStatus) {
        LocalDateTime now = LocalDateTime.now();
        if (CaseStatus.ACKNOWLEDGED.equals(newStatus) && incident.getAcknowledgedAt() == null) {
            incident.setAcknowledgedAt(now);
            incident.setAckSlaStatus(slaService.calculateAckStatus(incident, now));
        }
        if (CaseStatus.RESOLVED.equals(newStatus)) {
            incident.setResolvedAt(now);
        }
        if (CaseStatus.CLOSED.equals(newStatus)) {
            incident.setClosedAt(now);
        }
        if (CaseStatus.IN_PROGRESS.equals(newStatus) && CaseStatus.RESOLVED.equals(incident.getStatus())) {
            incident.setResolvedAt(null);
        }
        if (CaseStatus.CANCELLED.equals(newStatus)) {
            incident.setClosedAt(now);
        }
    }

    private void requireCurrentStatus(CaseStatus currentStatus, CaseStatus requiredStatus, CaseStatus targetStatus) {
        if (!requiredStatus.equals(currentStatus)) {
            throw new BusinessRuleViolationException("Invalid status transition from " + currentStatus + " to " + targetStatus);
        }
    }

    private void requireAnyRole(String actualRole, String... allowedRoles) {
        for (String allowedRole : allowedRoles) {
            if (allowedRole.equals(actualRole)) {
                return;
            }
        }
        throw new BusinessRuleViolationException("Role " + actualRole + " is not allowed for this status transition");
    }

    private void requireReason(String reason, String message) {
        if (reason == null || reason.isBlank()) {
            throw new BusinessRuleViolationException(message);
        }
    }

    private void ensureNotTerminal(CaseStatus status, String message) {
        if (terminalStatuses().contains(status)) {
            throw new BusinessRuleViolationException(message);
        }
    }

    private void ensureNotArchived(Case incident) {
        if (incident.getDeletedAt() != null) {
            throw new BusinessRuleViolationException("Archived case cannot be modified");
        }
    }

    private Set<CaseStatus> terminalStatuses() {
        return Set.of(CaseStatus.CLOSED, CaseStatus.CANCELLED);
    }

    private List<CaseStatus> terminalStatusList() {
        return List.of(CaseStatus.CLOSED, CaseStatus.CANCELLED);
    }

    private record LifecycleEvent(String auditAction, String eventType, String summary) {
        String auditMessage(CaseStatus from, CaseStatus to, String reason) {
            String message = summary + ": status changed from " + from + " to " + to;
            return reason == null || reason.isBlank() ? message : message + ". Reason: " + reason;
        }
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

        if (incident.getImpact() == null) {
            incident.setImpact(Impact.MEDIUM);
            changed = true;
        }

        if (incident.getUrgency() == null) {
            incident.setUrgency(Urgency.MEDIUM);
            changed = true;
        }

        Priority calculatedPriority = priorityCalculationService.calculate(incident.getImpact(), incident.getUrgency());
        if (incident.getPriority() != calculatedPriority) {
            incident.setPriority(calculatedPriority);
            changed = true;
        }

        if (incident.getSlaDueAt() == null) {
            incident.setSlaDueAt(slaService.calculateDueAt(incident.getCreatedAt(), incident.getSeverity()));
            changed = true;
        }

        if (incident.getAckSlaDueAt() == null) {
            incident.setAckSlaDueAt(slaService.calculateAckDueAt(incident.getCreatedAt(), incident.getSeverity()));
            changed = true;
        }

        SlaStatus calculatedAckStatus = slaService.calculateAckStatus(incident, LocalDateTime.now());
        if (incident.getAckSlaStatus() != calculatedAckStatus) {
            incident.setAckSlaStatus(calculatedAckStatus);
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

    private Impact parseImpact(String impact) {
        if (impact == null || impact.isBlank()) {
            throw new BusinessRuleViolationException("Impact is required");
        }
        try {
            return Impact.valueOf(impact.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new BusinessRuleViolationException("Invalid impact: " + impact);
        }
    }

    private Urgency parseUrgency(String urgency) {
        if (urgency == null || urgency.isBlank()) {
            throw new BusinessRuleViolationException("Urgency is required");
        }
        try {
            return Urgency.valueOf(urgency.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new BusinessRuleViolationException("Invalid urgency: " + urgency);
        }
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

    private String serializePayload(String eventType, Case incident) {
        try {
            return objectMapper.writeValueAsString(incidentEventPayloadFactory.build(eventType, incident));
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to serialize incident event payload", ex);
        }
    }
}
