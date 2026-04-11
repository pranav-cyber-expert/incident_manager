package com.pranav.incidentmanager.service;

import com.pranav.incidentmanager.entity.*;
import com.pranav.incidentmanager.repository.EscalationExecutionRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class EscalationService {

    private final EscalationRuleService escalationRuleService;
    private final EscalationExecutionRepository escalationExecutionRepository;
    private final NotificationService notificationService;
    private final CaseAuditService caseAuditService;
    private final OutboxEventService outboxEventService;

    public EscalationService(EscalationRuleService escalationRuleService,
                             EscalationExecutionRepository escalationExecutionRepository,
                             NotificationService notificationService,
                             CaseAuditService caseAuditService,
                             OutboxEventService outboxEventService) {
        this.escalationRuleService = escalationRuleService;
        this.escalationExecutionRepository = escalationExecutionRepository;
        this.notificationService = notificationService;
        this.caseAuditService = caseAuditService;
        this.outboxEventService = outboxEventService;
    }

    public void evaluate(Case incident) {
        if (incident.getSlaStatus() == SlaStatus.AT_RISK) {
            applyRules(incident, EscalationTriggerType.SLA_AT_RISK);
        }
        if (incident.getSlaStatus() == SlaStatus.BREACHED) {
            applyRules(incident, EscalationTriggerType.SLA_BREACHED);
        }
        if (Boolean.TRUE.equals(incident.getMajorIncident())) {
            applyRules(incident, EscalationTriggerType.MAJOR_INCIDENT_OPEN);
        }
    }

    private void applyRules(Case incident, EscalationTriggerType triggerType) {
        List<EscalationRule> rules = escalationRuleService.getRules(incident.getSeverity(), triggerType);
        for (EscalationRule rule : rules) {
            if (escalationExecutionRepository.existsByIncidentIdAndRuleId(incident.getId(), rule.getId())) {
                continue;
            }

            notificationService.createEscalationNotification(incident, rule.getRecipient(), triggerType.name());

            EscalationExecution execution = new EscalationExecution();
            execution.setIncident(incident);
            execution.setRule(rule);
            execution.setExecutedAt(LocalDateTime.now());
            escalationExecutionRepository.save(execution);

            caseAuditService.log(
                    incident,
                    "ESCALATION_TRIGGERED",
                    "SYSTEM",
                    "Executed escalation rule " + triggerType + " for recipient " + rule.getRecipient()
            );
            outboxEventService.createEvent(
                    OutboxAggregateType.CASE,
                    incident.getId(),
                    "ESCALATION_TRIGGERED",
                    "{\"eventType\":\"ESCALATION_TRIGGERED\",\"caseId\":" + incident.getId() + ",\"triggerType\":\"" + triggerType + "\",\"recipient\":\"" + rule.getRecipient() + "\"}"
            );
        }
    }
}
