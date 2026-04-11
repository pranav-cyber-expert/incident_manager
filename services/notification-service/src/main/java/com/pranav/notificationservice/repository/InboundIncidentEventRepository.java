package com.pranav.notificationservice.repository;

import com.pranav.notificationservice.entity.InboundIncidentEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface InboundIncidentEventRepository extends JpaRepository<InboundIncidentEvent, Long> {
    boolean existsByEventKey(String eventKey);
    Optional<InboundIncidentEvent> findTopByCaseIdOrderByOccurredAtDesc(Long caseId);
    Optional<InboundIncidentEvent> findTopByCaseIdAndProducerOrderByOccurredAtDesc(Long caseId, String producer);
}
