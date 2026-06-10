package com.pranav.incidentmanager.service;

import com.pranav.incidentmanager.entity.Case;
import com.pranav.incidentmanager.entity.CaseSeverity;
import com.pranav.incidentmanager.entity.CaseStatus;
import com.pranav.incidentmanager.entity.SlaStatus;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;

@Service
public class SlaService {

    private final SlaPolicyService slaPolicyService;

    public SlaService(SlaPolicyService slaPolicyService) {
        this.slaPolicyService = slaPolicyService;
    }

    public int resolveTargetMinutes(CaseSeverity severity) {
        return slaPolicyService.getBySeverity(severity).getTargetMinutes();
    }

    public int resolveWarningThresholdPercent(CaseSeverity severity) {
        return slaPolicyService.getBySeverity(severity).getWarningThresholdPercent();
    }

    public int resolveAcknowledgementTargetMinutes(CaseSeverity severity) {
        return slaPolicyService.getBySeverity(severity).getAcknowledgementTargetMinutes();
    }

    public LocalDateTime calculateDueAt(LocalDateTime startTime, CaseSeverity severity) {
        return startTime.plusMinutes(resolveTargetMinutes(severity));
    }

    public LocalDateTime calculateAckDueAt(LocalDateTime startTime, CaseSeverity severity) {
        return startTime.plusMinutes(resolveAcknowledgementTargetMinutes(severity));
    }

    public SlaStatus calculateAckStatus(Case incident, LocalDateTime now) {
        if (incident.getStatus() == CaseStatus.CANCELLED || incident.getStatus() == CaseStatus.CLOSED) {
            return incident.getAckSlaStatus() != null ? incident.getAckSlaStatus() : SlaStatus.ON_TRACK;
        }

        if (incident.getAcknowledgedAt() != null) {
            return incident.getAcknowledgedAt().isAfter(incident.getAckSlaDueAt())
                    ? SlaStatus.BREACHED
                    : SlaStatus.MET;
        }

        return now.isAfter(incident.getAckSlaDueAt()) ? SlaStatus.BREACHED : SlaStatus.ON_TRACK;
    }

    public SlaStatus calculateStatus(Case incident, LocalDateTime now) {
        if (incident.getSlaPausedAt() != null) {
            return SlaStatus.PAUSED;
        }

        if (incident.getStatus() == CaseStatus.RESOLVED || incident.getStatus() == CaseStatus.CLOSED) {
            LocalDateTime resolutionTime = incident.getResolvedAt() != null
                    ? incident.getResolvedAt()
                    : now;
            return resolutionTime.isAfter(incident.getSlaDueAt()) ? SlaStatus.BREACHED : SlaStatus.MET;
        }

        if (incident.getStatus() == CaseStatus.CANCELLED) {
            return incident.getSlaStatus() != null ? incident.getSlaStatus() : SlaStatus.ON_TRACK;
        }

        if (!now.isBefore(incident.getSlaDueAt())) {
            return SlaStatus.BREACHED;
        }

        long totalMinutes = incident.getSlaTargetMinutes() != null
                ? incident.getSlaTargetMinutes()
                : resolveTargetMinutes(incident.getSeverity());
        long elapsedMinutes = Duration.between(incident.getCreatedAt(), now).toMinutes();
        double elapsedRatio = totalMinutes == 0 ? 1 : (double) elapsedMinutes / totalMinutes;
        double atRiskThreshold = resolveWarningThresholdPercent(incident.getSeverity()) / 100.0;

        return elapsedRatio >= atRiskThreshold ? SlaStatus.AT_RISK : SlaStatus.ON_TRACK;
    }
}
