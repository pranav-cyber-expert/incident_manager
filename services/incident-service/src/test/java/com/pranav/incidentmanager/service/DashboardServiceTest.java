package com.pranav.incidentmanager.service;

import com.pranav.incidentmanager.dto.DashboardSummaryDTO;
import com.pranav.incidentmanager.entity.CaseSeverity;
import com.pranav.incidentmanager.entity.CaseStatus;
import com.pranav.incidentmanager.entity.SlaStatus;
import com.pranav.incidentmanager.repository.CaseRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DashboardServiceTest {

    @Mock
    private CaseRepository caseRepository;
    @Mock
    private OutboxEventService outboxEventService;

    @Test
    void summaryShouldExcludeClosedCancelledAndArchivedFromActiveCounts() {
        DashboardService dashboardService = new DashboardService(caseRepository, outboxEventService);
        List<CaseStatus> terminalStatuses = List.of(CaseStatus.CLOSED, CaseStatus.CANCELLED);

        when(caseRepository.countByStatusNotInAndDeletedAtIsNull(terminalStatuses)).thenReturn(5L);
        when(caseRepository.countByStatusAndDeletedAtIsNull(CaseStatus.CLOSED)).thenReturn(2L);
        when(caseRepository.countBySlaStatusAndDeletedAtIsNull(SlaStatus.AT_RISK)).thenReturn(1L);
        when(caseRepository.countBySlaStatusAndDeletedAtIsNull(SlaStatus.BREACHED)).thenReturn(1L);
        when(caseRepository.countBySlaStatusAndDeletedAtIsNull(SlaStatus.PAUSED)).thenReturn(0L);
        when(caseRepository.countBySeverityAndStatusNotInAndDeletedAtIsNull(CaseSeverity.CRITICAL, terminalStatuses)).thenReturn(1L);
        when(caseRepository.countBySeverityAndStatusNotInAndDeletedAtIsNull(CaseSeverity.HIGH, terminalStatuses)).thenReturn(2L);
        when(caseRepository.countByMajorIncidentTrueAndStatusNotInAndDeletedAtIsNull(terminalStatuses)).thenReturn(3L);

        DashboardSummaryDTO summary = dashboardService.getSummary();

        assertThat(summary.getTotalOpenCases()).isEqualTo(5L);
        assertThat(summary.getTotalClosedCases()).isEqualTo(2L);
        assertThat(summary.getMajorIncidentOpenCases()).isEqualTo(3L);
        verify(caseRepository).countByStatusNotInAndDeletedAtIsNull(terminalStatuses);
        verify(caseRepository).countBySeverityAndStatusNotInAndDeletedAtIsNull(CaseSeverity.CRITICAL, terminalStatuses);
        verify(caseRepository).countBySeverityAndStatusNotInAndDeletedAtIsNull(CaseSeverity.HIGH, terminalStatuses);
        verify(caseRepository).countByMajorIncidentTrueAndStatusNotInAndDeletedAtIsNull(terminalStatuses);
    }
}
