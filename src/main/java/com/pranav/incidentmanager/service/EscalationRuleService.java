package com.pranav.incidentmanager.service;

import com.pranav.incidentmanager.dto.EscalationRuleRequestDTO;
import com.pranav.incidentmanager.entity.CaseSeverity;
import com.pranav.incidentmanager.entity.EscalationRule;
import com.pranav.incidentmanager.entity.EscalationTriggerType;
import com.pranav.incidentmanager.repository.EscalationRuleRepository;
import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class EscalationRuleService {

    private final EscalationRuleRepository escalationRuleRepository;

    public EscalationRuleService(EscalationRuleRepository escalationRuleRepository) {
        this.escalationRuleRepository = escalationRuleRepository;
    }

    @PostConstruct
    public void seedDefaults() {
        ensureDefault(CaseSeverity.CRITICAL, EscalationTriggerType.SLA_AT_RISK, "MAJOR_INCIDENT_TEAM", "Critical case at risk");
        ensureDefault(CaseSeverity.CRITICAL, EscalationTriggerType.SLA_BREACHED, "INCIDENT_MANAGER", "Critical case breached");
        ensureDefault(CaseSeverity.HIGH, EscalationTriggerType.SLA_BREACHED, "TEAM_MANAGER", "High case breached");
        ensureDefault(CaseSeverity.HIGH, EscalationTriggerType.MAJOR_INCIDENT_OPEN, "INCIDENT_COMMAND", "High severity major incident opened");
    }

    public List<EscalationRule> getAll() {
        return escalationRuleRepository.findAll();
    }

    public EscalationRule createOrUpdate(EscalationRuleRequestDTO dto) {
        EscalationRule rule = new EscalationRule();
        rule.setSeverity(CaseSeverity.valueOf(dto.getSeverity()));
        rule.setTriggerType(EscalationTriggerType.valueOf(dto.getTriggerType()));
        rule.setRecipient(dto.getRecipient());
        rule.setActive(dto.isActive());
        rule.setDescription(dto.getDescription());
        return escalationRuleRepository.save(rule);
    }

    public List<EscalationRule> getRules(CaseSeverity severity, EscalationTriggerType triggerType) {
        return escalationRuleRepository.findBySeverityAndTriggerTypeAndActiveTrue(severity, triggerType);
    }

    private void ensureDefault(CaseSeverity severity, EscalationTriggerType triggerType, String recipient, String description) {
        if (!escalationRuleRepository.findBySeverityAndTriggerTypeAndActiveTrue(severity, triggerType).isEmpty()) {
            return;
        }
        EscalationRule rule = new EscalationRule();
        rule.setSeverity(severity);
        rule.setTriggerType(triggerType);
        rule.setRecipient(recipient);
        rule.setActive(true);
        rule.setDescription(description);
        escalationRuleRepository.save(rule);
    }
}
