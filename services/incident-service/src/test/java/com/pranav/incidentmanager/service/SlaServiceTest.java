package com.pranav.incidentmanager.service;

import com.pranav.incidentmanager.entity.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SlaServiceTest {

    @Mock
    private SlaPolicyService slaPolicyService;

    @InjectMocks
    private SlaService slaService;

    @Test
    void calculateStatusShouldReturnPausedWhenSlaIsPaused() {
        Case incident = baseIncident();
        incident.setSlaPausedAt(LocalDateTime.now().minusMinutes(5));

        assertThat(slaService.calculateStatus(incident, LocalDateTime.now())).isEqualTo(SlaStatus.PAUSED);
    }

    @Test
    void calculateStatusShouldReturnAtRiskWhenThresholdReached() {
        Case incident = baseIncident();
        incident.setCreatedAt(LocalDateTime.now().minusMinutes(80));
        incident.setSlaTargetMinutes(100);
        incident.setSlaDueAt(LocalDateTime.now().plusMinutes(20));

        SlaPolicy policy = new SlaPolicy();
        policy.setTargetMinutes(100);
        policy.setAcknowledgementTargetMinutes(30);
        policy.setWarningThresholdPercent(75);
        when(slaPolicyService.getBySeverity(CaseSeverity.HIGH)).thenReturn(policy);

        assertThat(slaService.calculateStatus(incident, LocalDateTime.now())).isEqualTo(SlaStatus.AT_RISK);
    }

    @Test
    void calculateAckDueAtShouldUseCriticalFifteenMinuteTarget() {
        SlaPolicy policy = new SlaPolicy();
        policy.setTargetMinutes(60);
        policy.setAcknowledgementTargetMinutes(15);
        policy.setWarningThresholdPercent(75);
        LocalDateTime createdAt = LocalDateTime.of(2026, 5, 14, 10, 0);

        when(slaPolicyService.getBySeverity(CaseSeverity.CRITICAL)).thenReturn(policy);

        assertThat(slaService.calculateAckDueAt(createdAt, CaseSeverity.CRITICAL))
                .isEqualTo(createdAt.plusMinutes(15));
    }

    @Test
    void calculateAckStatusShouldBreachUnacknowledgedIncidentAfterDueTime() {
        Case incident = baseIncident();
        incident.setAckSlaDueAt(LocalDateTime.now().minusMinutes(1));
        incident.setAcknowledgedAt(null);

        assertThat(slaService.calculateAckStatus(incident, LocalDateTime.now())).isEqualTo(SlaStatus.BREACHED);
    }

    @Test
    void calculateAckStatusShouldBeMetWhenAcknowledgedBeforeDueTime() {
        Case incident = baseIncident();
        LocalDateTime dueAt = LocalDateTime.now().plusMinutes(20);
        incident.setAckSlaDueAt(dueAt);
        incident.setAcknowledgedAt(dueAt.minusMinutes(1));

        assertThat(slaService.calculateAckStatus(incident, LocalDateTime.now())).isEqualTo(SlaStatus.MET);
    }

    @Test
    void calculateAckStatusShouldBeBreachedWhenAcknowledgedAfterDueTime() {
        Case incident = baseIncident();
        LocalDateTime dueAt = LocalDateTime.now().minusMinutes(20);
        incident.setAckSlaDueAt(dueAt);
        incident.setAcknowledgedAt(dueAt.plusMinutes(1));

        assertThat(slaService.calculateAckStatus(incident, LocalDateTime.now())).isEqualTo(SlaStatus.BREACHED);
    }

    @Test
    void calculateAckStatusShouldNotChangeTerminalCaseStatus() {
        Case incident = baseIncident();
        incident.setStatus(CaseStatus.CLOSED);
        incident.setAckSlaDueAt(LocalDateTime.now().minusDays(1));
        incident.setAckSlaStatus(SlaStatus.MET);

        assertThat(slaService.calculateAckStatus(incident, LocalDateTime.now())).isEqualTo(SlaStatus.MET);
    }

    @Test
    void calculateStatusShouldReturnBreachedWhenDueTimePassed() {
        Case incident = baseIncident();
        incident.setSlaDueAt(LocalDateTime.now().minusMinutes(1));

        assertThat(slaService.calculateStatus(incident, LocalDateTime.now())).isEqualTo(SlaStatus.BREACHED);
    }

    @Test
    void calculateStatusShouldReturnMetWhenClosedBeforeDueAt() {
        Case incident = baseIncident();
        incident.setStatus(CaseStatus.RESOLVED);
        incident.setResolvedAt(LocalDateTime.now().minusMinutes(5));
        incident.setSlaDueAt(LocalDateTime.now().plusMinutes(5));

        assertThat(slaService.calculateStatus(incident, LocalDateTime.now())).isEqualTo(SlaStatus.MET);
    }

    @Test
    void calculateStatusShouldReturnBreachedWhenClosedAfterDueAt() {
        Case incident = baseIncident();
        incident.setStatus(CaseStatus.CLOSED);
        incident.setResolvedAt(LocalDateTime.now().plusMinutes(2));
        incident.setSlaDueAt(LocalDateTime.now().minusMinutes(1));

        assertThat(slaService.calculateStatus(incident, LocalDateTime.now())).isEqualTo(SlaStatus.BREACHED);
    }

    private Case baseIncident() {
        Case incident = new Case();
        incident.setSeverity(CaseSeverity.HIGH);
        incident.setStatus(CaseStatus.OPEN);
        incident.setCreatedAt(LocalDateTime.now().minusMinutes(10));
        incident.setSlaTargetMinutes(240);
        incident.setSlaDueAt(LocalDateTime.now().plusMinutes(230));
        incident.setAckSlaDueAt(LocalDateTime.now().plusMinutes(20));
        incident.setAckSlaStatus(SlaStatus.ON_TRACK);
        return incident;
    }
}
