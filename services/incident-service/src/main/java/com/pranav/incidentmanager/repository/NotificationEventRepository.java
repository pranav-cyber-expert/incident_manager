package com.pranav.incidentmanager.repository;

import com.pranav.incidentmanager.entity.NotificationEvent;
import com.pranav.incidentmanager.entity.NotificationEventType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificationEventRepository extends JpaRepository<NotificationEvent, Long> {
    boolean existsByIncidentIdAndEventType(Long incidentId, NotificationEventType eventType);
    List<NotificationEvent> findByIncidentIdOrderByCreatedAtDesc(Long incidentId);
    void deleteByIncidentId(Long incidentId);
}
