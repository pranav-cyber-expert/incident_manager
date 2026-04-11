package com.pranav.reportingservice.repository;

import com.pranav.reportingservice.entity.IncidentProjection;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface IncidentProjectionRepository extends JpaRepository<IncidentProjection, Long> {
    long countByStatusNot(String status);
    long countBySlaStatus(String slaStatus);
    long countByMajorIncidentTrue();
    List<IncidentProjection> findAllBySeverityInAndStatusNotOrderByLastEventAtDesc(List<String> severities, String status);
}
