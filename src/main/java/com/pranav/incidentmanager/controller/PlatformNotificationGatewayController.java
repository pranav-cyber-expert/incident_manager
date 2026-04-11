package com.pranav.incidentmanager.controller;

import com.pranav.incidentmanager.service.PlatformGatewayService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/platform/notifications")
@PreAuthorize("hasAuthority('ADMIN')")
public class PlatformNotificationGatewayController {

    private final PlatformGatewayService platformGatewayService;

    public PlatformNotificationGatewayController(PlatformGatewayService platformGatewayService) {
        this.platformGatewayService = platformGatewayService;
    }

    @GetMapping
    public ResponseEntity<Object> getNotifications(@RequestParam(required = false) String status) {
        return ResponseEntity.ok(platformGatewayService.getNotifications(status));
    }

    @GetMapping("/summary")
    public ResponseEntity<Object> getSummary() {
        return ResponseEntity.ok(platformGatewayService.getNotificationSummary());
    }

    @GetMapping("/cases/{caseId}")
    public ResponseEntity<Object> getCaseNotifications(@PathVariable Long caseId) {
        return ResponseEntity.ok(platformGatewayService.getCaseNotifications(caseId));
    }

    @PostMapping("/{id}/retry")
    public ResponseEntity<Object> retryNotification(@PathVariable Long id) {
        return ResponseEntity.ok(platformGatewayService.retryNotification(id));
    }
}
