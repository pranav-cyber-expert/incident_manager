package com.pranav.slaservice.repository;

import com.pranav.slaservice.entity.SlaOutboxEvent;
import com.pranav.slaservice.entity.SlaOutboxEventStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface SlaOutboxEventRepository extends JpaRepository<SlaOutboxEvent, Long> {
    List<SlaOutboxEvent> findTop25ByStatusAndNextAttemptAtLessThanEqualOrderByCreatedAt(
            SlaOutboxEventStatus status,
            LocalDateTime nextAttemptAt
    );
}
