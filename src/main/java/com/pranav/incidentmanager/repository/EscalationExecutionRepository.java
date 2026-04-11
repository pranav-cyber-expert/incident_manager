package com.pranav.incidentmanager.repository;

import com.pranav.incidentmanager.entity.EscalationExecution;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EscalationExecutionRepository extends JpaRepository<EscalationExecution, Long> {
    boolean existsByIncidentIdAndRuleId(Long incidentId, Long ruleId);
}
