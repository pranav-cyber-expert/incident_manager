package com.pranav.apigateway.controller;

import com.pranav.apigateway.service.GatewayProxyService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/gateway/notifications")
public class GatewayNotificationController {

    private final GatewayProxyService gatewayProxyService;

    public GatewayNotificationController(GatewayProxyService gatewayProxyService) {
        this.gatewayProxyService = gatewayProxyService;
    }

    @GetMapping
    public ResponseEntity<String> getNotifications(@RequestParam(required = false) String status) {
        return gatewayProxyService.getNotifications(status);
    }

    @GetMapping("/summary")
    public ResponseEntity<String> getSummary() {
        return gatewayProxyService.getNotificationSummary();
    }

    @GetMapping("/cases/{caseId}")
    public ResponseEntity<String> getCaseNotifications(@PathVariable Long caseId) {
        return gatewayProxyService.getCaseNotifications(caseId);
    }

    @PostMapping("/{id}/retry")
    public ResponseEntity<String> retryNotification(@PathVariable Long id) {
        return gatewayProxyService.retryNotification(id);
    }
}
