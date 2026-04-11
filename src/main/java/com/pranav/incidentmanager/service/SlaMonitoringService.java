package com.pranav.incidentmanager.service;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
public class SlaMonitoringService {

    private final CaseService caseService;
    private final EscalationService escalationService;

    public SlaMonitoringService(CaseService caseService,
                                EscalationService escalationService) {
        this.caseService = caseService;
        this.escalationService = escalationService;
    }

    @Scheduled(fixedDelay = 60000)
    public void refreshOpenCaseSlaStates() {
        caseService.refreshSlaStatuses().forEach(escalationService::evaluate);
    }
}
