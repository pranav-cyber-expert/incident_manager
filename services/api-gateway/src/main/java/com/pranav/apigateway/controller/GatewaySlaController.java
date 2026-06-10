package com.pranav.apigateway.controller;

import com.pranav.apigateway.service.GatewayProxyService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/gateway/sla")
public class GatewaySlaController {

    private final GatewayProxyService gatewayProxyService;

    public GatewaySlaController(GatewayProxyService gatewayProxyService) {
        this.gatewayProxyService = gatewayProxyService;
    }

    @GetMapping("/summary")
    public ResponseEntity<String> getSummary() {
        return gatewayProxyService.getSlaSummary();
    }

    @GetMapping("/incidents")
    public ResponseEntity<String> getIncidents(@RequestParam(required = false) String computedStatus,
                                               @RequestParam(required = false) String severity,
                                               @RequestParam(required = false) String assignmentGroupName,
                                               @RequestParam(required = false) String keyword) {
        return gatewayProxyService.getSlaIncidents(computedStatus, severity, assignmentGroupName, keyword);
    }

    @GetMapping("/incidents/{caseId}")
    public ResponseEntity<String> getIncident(@PathVariable Long caseId) {
        return gatewayProxyService.getSlaIncident(caseId);
    }

    @GetMapping("/incidents/at-risk")
    public ResponseEntity<String> getAtRiskIncidents() {
        return gatewayProxyService.getAtRiskSlaIncidents();
    }

    @GetMapping("/incidents/paused")
    public ResponseEntity<String> getPausedIncidents() {
        return gatewayProxyService.getPausedSlaIncidents();
    }

    @GetMapping("/incidents/breached")
    public ResponseEntity<String> getBreachedIncidents() {
        return gatewayProxyService.getBreachedSlaIncidents();
    }

    @GetMapping("/severity-summary")
    public ResponseEntity<String> getSeveritySummary() {
        return gatewayProxyService.getSlaSeveritySummary();
    }

    @GetMapping("/policies")
    public ResponseEntity<String> getPolicies() {
        return gatewayProxyService.getSlaPolicies();
    }

    @PostMapping("/policies")
    public ResponseEntity<String> upsertPolicy(@RequestBody Object request) {
        return gatewayProxyService.upsertSlaPolicy(request);
    }

    @GetMapping("/dead-letter")
    public ResponseEntity<String> getDeadLetterEvents() {
        return gatewayProxyService.getSlaDeadLetterEvents();
    }

    @PostMapping("/dead-letter/{id}/retry")
    public ResponseEntity<String> retryDeadLetterEvent(@PathVariable Long id) {
        return gatewayProxyService.retrySlaDeadLetterEvent(id);
    }
}
