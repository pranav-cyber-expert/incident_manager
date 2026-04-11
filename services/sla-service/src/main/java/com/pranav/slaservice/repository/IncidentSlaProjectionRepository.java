package com.pranav.slaservice.repository;

import com.pranav.slaservice.entity.IncidentSlaProjection;
import com.pranav.slaservice.entity.SlaProjectionStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface IncidentSlaProjectionRepository extends JpaRepository<IncidentSlaProjection, Long> {
    List<IncidentSlaProjection> findAllByComputedStatusOrderByLastEventAtDesc(SlaProjectionStatus status);
}
