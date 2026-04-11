package com.pranav.reportingservice.repository;

import com.pranav.reportingservice.entity.ProcessedIncidentEvent;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProcessedIncidentEventRepository extends JpaRepository<ProcessedIncidentEvent, Long> {
    boolean existsByEventKey(String eventKey);
}
