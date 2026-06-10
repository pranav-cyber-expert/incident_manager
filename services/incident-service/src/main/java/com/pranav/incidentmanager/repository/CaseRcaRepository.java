package com.pranav.incidentmanager.repository;

import com.pranav.incidentmanager.entity.CaseRca;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CaseRcaRepository extends JpaRepository<CaseRca, Long> {
    Optional<CaseRca> findByIncidentId(Long incidentId);
    void deleteByIncidentId(Long incidentId);
}
