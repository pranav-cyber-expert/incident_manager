package com.pranav.incidentmanager.controller;

import com.pranav.incidentmanager.dto.NotificationEventResponseDTO;
import com.pranav.incidentmanager.service.NotificationService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/notifications")
@PreAuthorize("hasAuthority('ADMIN')")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public ResponseEntity<List<NotificationEventResponseDTO>> getAllNotifications() {
        return ResponseEntity.ok()
                .header(HttpHeaders.WARNING, "299 - Legacy monolith notification endpoint. Prefer /platform/notifications")
                .header("X-IMS-Legacy-Endpoint", "true")
                .body(notificationService.getAllNotifications());
    }
}
