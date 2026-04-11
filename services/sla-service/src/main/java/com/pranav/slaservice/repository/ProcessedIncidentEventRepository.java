package com.pranav.slaservice.repository;

import com.pranav.slaservice.entity.ProcessedIncidentEvent;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProcessedIncidentEventRepository extends JpaRepository<ProcessedIncidentEvent, Long> {
    boolean existsByEventKey(String eventKey);
}
