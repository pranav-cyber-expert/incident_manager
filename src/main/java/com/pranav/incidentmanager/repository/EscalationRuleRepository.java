package com.pranav.incidentmanager.repository;

import com.pranav.incidentmanager.entity.CaseSeverity;
import com.pranav.incidentmanager.entity.EscalationRule;
import com.pranav.incidentmanager.entity.EscalationTriggerType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface EscalationRuleRepository extends JpaRepository<EscalationRule, Long> {
    List<EscalationRule> findBySeverityAndTriggerTypeAndActiveTrue(CaseSeverity severity, EscalationTriggerType triggerType);
}
