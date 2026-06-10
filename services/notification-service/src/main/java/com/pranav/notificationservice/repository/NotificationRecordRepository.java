package com.pranav.notificationservice.repository;

import com.pranav.notificationservice.entity.NotificationRecord;
import com.pranav.notificationservice.entity.NotificationDeliveryStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface NotificationRecordRepository extends JpaRepository<NotificationRecord, Long> {
    List<NotificationRecord> findAllByOrderByCreatedAtDesc();
    List<NotificationRecord> findByCaseIdOrderByCreatedAtDesc(Long caseId);
    List<NotificationRecord> findByDeliveryStatusOrderByCreatedAtDesc(NotificationDeliveryStatus status);
    List<NotificationRecord> findByDeliveryStatusInOrderByCreatedAtDesc(List<NotificationDeliveryStatus> statuses);
    List<NotificationRecord> findByDeliveryStatusInAndNextAttemptAtLessThanEqual(List<NotificationDeliveryStatus> statuses,
                                                                                  LocalDateTime nextAttemptAt);
    long countByDeliveryStatus(NotificationDeliveryStatus status);
}
