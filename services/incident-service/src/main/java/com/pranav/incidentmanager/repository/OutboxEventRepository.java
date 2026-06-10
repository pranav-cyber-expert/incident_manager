package com.pranav.incidentmanager.repository;

import com.pranav.incidentmanager.entity.OutboxEvent;
import com.pranav.incidentmanager.entity.OutboxEventStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface OutboxEventRepository extends JpaRepository<OutboxEvent, Long> {
    List<OutboxEvent> findTop50ByStatusAndNextAttemptAtLessThanEqualOrderByCreatedAtAsc(OutboxEventStatus status, LocalDateTime now);
    long countByStatus(OutboxEventStatus status);
}
