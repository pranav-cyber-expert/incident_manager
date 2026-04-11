package com.pranav.incidentmanager.repository;

import com.pranav.incidentmanager.entity.CaseSeverity;
import com.pranav.incidentmanager.entity.SlaPolicy;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SlaPolicyRepository extends JpaRepository<SlaPolicy, Long> {
    Optional<SlaPolicy> findBySeverity(CaseSeverity severity);
    Optional<SlaPolicy> findBySeverityAndActiveTrue(CaseSeverity severity);
}
