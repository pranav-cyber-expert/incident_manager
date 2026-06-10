package com.pranav.incidentmanager.service;

import com.pranav.incidentmanager.dto.CaseResponseDTO;
import com.pranav.incidentmanager.dto.DashboardSummaryDTO;
import com.pranav.incidentmanager.entity.Case;
import com.pranav.incidentmanager.entity.CaseSeverity;
import com.pranav.incidentmanager.entity.CaseStatus;
import com.pranav.incidentmanager.entity.SlaStatus;
import com.pranav.incidentmanager.repository.CaseRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class DashboardService {

    private final CaseRepository caseRepository;
    private final OutboxEventService outboxEventService;

    public DashboardService(CaseRepository caseRepository,
                            OutboxEventService outboxEventService) {
        this.caseRepository = caseRepository;
        this.outboxEventService = outboxEventService;
    }

    public DashboardSummaryDTO getSummary() {
        List<CaseStatus> terminalStatuses = List.of(CaseStatus.CLOSED, CaseStatus.CANCELLED);
        return new DashboardSummaryDTO(
                caseRepository.countByStatusNotInAndDeletedAtIsNull(terminalStatuses),
                caseRepository.countByStatusAndDeletedAtIsNull(CaseStatus.CLOSED),
                caseRepository.countBySlaStatusAndDeletedAtIsNull(SlaStatus.AT_RISK),
                caseRepository.countBySlaStatusAndDeletedAtIsNull(SlaStatus.BREACHED),
                caseRepository.countBySlaStatusAndDeletedAtIsNull(SlaStatus.PAUSED),
                caseRepository.countBySeverityAndStatusNotInAndDeletedAtIsNull(CaseSeverity.CRITICAL, terminalStatuses),
                caseRepository.countBySeverityAndStatusNotInAndDeletedAtIsNull(CaseSeverity.HIGH, terminalStatuses),
                caseRepository.countByMajorIncidentTrueAndStatusNotInAndDeletedAtIsNull(terminalStatuses),
                outboxEventService.countPending(),
                outboxEventService.countFailed(),
                outboxEventService.countDeadLetter()
        );
    }

    public List<CaseResponseDTO> getHighSeverityOpenCases() {
        return caseRepository.findBySeverityInAndStatusNotInAndDeletedAtIsNull(
                        List.of(CaseSeverity.CRITICAL, CaseSeverity.HIGH),
                        List.of(CaseStatus.CLOSED, CaseStatus.CANCELLED)
                )
                .stream()
                .map(this::mapCase)
                .toList();
    }

    private CaseResponseDTO mapCase(Case c) {
        return new CaseResponseDTO(
                c.getId(),
                c.getTitle(),
                c.getDescription(),
                c.getSeverity().name(),
                c.getImpact().name(),
                c.getUrgency().name(),
                c.getPriority().name(),
                c.getStatus().name(),
                c.getAssignmentGroupName(),
                c.getSlaTargetMinutes(),
                c.getSlaStatus().name(),
                c.getAckSlaDueAt(),
                c.getAckSlaStatus().name(),
                c.getCreatedAt(),
                c.getAcknowledgedAt(),
                c.getResolvedAt(),
                c.getClosedAt(),
                c.getDeletedAt(),
                c.getDeletedBy(),
                c.getDeletionReason(),
                c.getSlaDueAt(),
                c.getVersion(),
                c.getSlaPausedAt(),
                c.getTotalPausedMinutes(),
                c.getSlaPauseReason(),
                c.getMajorIncident(),
                c.getMajorIncidentDeclaredAt(),
                c.getAssigneeId(),
                c.getAssigneeEmail()
        );
    }
}
