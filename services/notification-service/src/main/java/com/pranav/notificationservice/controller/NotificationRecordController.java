package com.pranav.notificationservice.controller;

import com.pranav.notificationservice.dto.NotificationRecordResponseDTO;
import com.pranav.notificationservice.dto.NotificationSummaryDTO;
import com.pranav.notificationservice.entity.NotificationDeliveryStatus;
import com.pranav.notificationservice.service.NotificationProjectionService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/notifications")
public class NotificationRecordController {

    private final NotificationProjectionService notificationProjectionService;

    public NotificationRecordController(NotificationProjectionService notificationProjectionService) {
        this.notificationProjectionService = notificationProjectionService;
    }

    @GetMapping
    public List<NotificationRecordResponseDTO> getAll(@RequestParam(required = false) String status) {
        if (status != null && !status.isBlank()) {
            return notificationProjectionService.getNotificationsByStatus(NotificationDeliveryStatus.valueOf(status.toUpperCase()));
        }
        return notificationProjectionService.getAllNotifications();
    }

    @GetMapping("/summary")
    public NotificationSummaryDTO getSummary() {
        return notificationProjectionService.getSummary();
    }

    @GetMapping("/retry-queue")
    public List<NotificationRecordResponseDTO> getRetryQueue() {
        return notificationProjectionService.getRetryQueue();
    }

    @GetMapping("/dead-letter")
    public List<NotificationRecordResponseDTO> getDeadLetterNotifications() {
        return notificationProjectionService.getDeadLetterNotifications();
    }

    @GetMapping("/cases/{caseId}")
    public List<NotificationRecordResponseDTO> getCaseNotifications(@PathVariable Long caseId) {
        return notificationProjectionService.getCaseNotifications(caseId);
    }

    @PostMapping("/{id}/retry")
    public NotificationRecordResponseDTO retryNotification(@PathVariable Long id) {
        return notificationProjectionService.retryNotification(id);
    }
}
