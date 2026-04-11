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
        return new DashboardSummaryDTO(
                caseRepository.countByStatusNot(CaseStatus.CLOSED),
                caseRepository.countByStatus(CaseStatus.CLOSED),
                caseRepository.countBySlaStatus(SlaStatus.AT_RISK),
                caseRepository.countBySlaStatus(SlaStatus.BREACHED),
                caseRepository.countBySlaStatus(SlaStatus.PAUSED),
                caseRepository.countBySeverityAndStatusNot(CaseSeverity.CRITICAL, CaseStatus.CLOSED),
                caseRepository.countBySeverityAndStatusNot(CaseSeverity.HIGH, CaseStatus.CLOSED),
                caseRepository.countByMajorIncidentTrueAndStatusNot(CaseStatus.CLOSED),
                outboxEventService.countPending(),
                outboxEventService.countFailed(),
                outboxEventService.countDeadLetter()
        );
    }

    public List<CaseResponseDTO> getHighSeverityOpenCases() {
        return caseRepository.findBySeverityInAndStatusNot(List.of(CaseSeverity.CRITICAL, CaseSeverity.HIGH), CaseStatus.CLOSED)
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
