package com.pranav.apigateway.controller;

import com.pranav.apigateway.service.GatewayProxyService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/gateway/reporting")
public class GatewayReportingController {

    private final GatewayProxyService gatewayProxyService;

    public GatewayReportingController(GatewayProxyService gatewayProxyService) {
        this.gatewayProxyService = gatewayProxyService;
    }

    @GetMapping("/summary")
    public ResponseEntity<String> getSummary() {
        return gatewayProxyService.getReportingSummary();
    }

    @GetMapping("/analytics/operational")
    public ResponseEntity<String> getOperationalMetrics() {
        return gatewayProxyService.getReportingOperationalMetrics();
    }

    @GetMapping("/analytics/trends")
    public ResponseEntity<String> getTrendSeries(@RequestParam(defaultValue = "7") Integer days) {
        return gatewayProxyService.getReportingTrendSeries(days);
    }

    @GetMapping("/high-severity")
    public ResponseEntity<String> getHighSeverity() {
        return gatewayProxyService.getReportingHighSeverity();
    }

    @GetMapping("/incidents")
    public ResponseEntity<String> searchIncidents(@RequestParam(required = false) String status,
                                                  @RequestParam(required = false) String severity,
                                                  @RequestParam(required = false) String slaStatus,
                                                  @RequestParam(required = false) String assignmentGroupName,
                                                  @RequestParam(required = false) Long assigneeId,
                                                  @RequestParam(required = false) Boolean majorIncident,
                                                  @RequestParam(required = false) String keyword) {
        return gatewayProxyService.searchReportingIncidents(
                status,
                severity,
                slaStatus,
                assignmentGroupName,
                assigneeId,
                majorIncident,
                keyword
        );
    }

    @GetMapping("/teams/summary")
    public ResponseEntity<String> getTeamSummary() {
        return gatewayProxyService.getReportingTeamSummary();
    }

    @GetMapping("/severity/summary")
    public ResponseEntity<String> getSeveritySummary() {
        return gatewayProxyService.getReportingSeveritySummary();
    }

    @GetMapping("/dead-letter")
    public ResponseEntity<String> getDeadLetterEvents() {
        return gatewayProxyService.getReportingDeadLetterEvents();
    }

    @PostMapping("/dead-letter/{id}/retry")
    public ResponseEntity<String> retryDeadLetterEvent(@PathVariable Long id) {
        return gatewayProxyService.retryReportingDeadLetterEvent(id);
    }
}
