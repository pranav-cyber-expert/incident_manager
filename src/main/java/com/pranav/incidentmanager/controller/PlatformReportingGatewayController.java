package com.pranav.incidentmanager.controller;

import com.pranav.incidentmanager.service.PlatformGatewayService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/platform/reporting")
@PreAuthorize("hasAuthority('ADMIN') or hasAuthority('MANAGER')")
public class PlatformReportingGatewayController {

    private final PlatformGatewayService platformGatewayService;

    public PlatformReportingGatewayController(PlatformGatewayService platformGatewayService) {
        this.platformGatewayService = platformGatewayService;
    }

    @GetMapping("/summary")
    public ResponseEntity<Object> getSummary() {
        return ResponseEntity.ok(platformGatewayService.getReportingSummary());
    }

    @GetMapping("/analytics/operational")
    public ResponseEntity<Object> getOperationalMetrics() {
        return ResponseEntity.ok(platformGatewayService.getReportingOperationalMetrics());
    }

    @GetMapping("/high-severity")
    public ResponseEntity<Object> getHighSeverity() {
        return ResponseEntity.ok(platformGatewayService.getReportingHighSeverity());
    }

    @GetMapping("/incidents")
    public ResponseEntity<Object> searchIncidents(@RequestParam(required = false) String status,
                                                  @RequestParam(required = false) String severity,
                                                  @RequestParam(required = false) String slaStatus,
                                                  @RequestParam(required = false) String assignmentGroupName,
                                                  @RequestParam(required = false) Long assigneeId,
                                                  @RequestParam(required = false) Boolean majorIncident,
                                                  @RequestParam(required = false) String keyword) {
        return ResponseEntity.ok(platformGatewayService.searchReportingIncidents(
                status,
                severity,
                slaStatus,
                assignmentGroupName,
                assigneeId,
                majorIncident,
                keyword
        ));
    }

    @GetMapping("/teams/summary")
    public ResponseEntity<Object> getTeamSummary() {
        return ResponseEntity.ok(platformGatewayService.getReportingTeamSummary());
    }

    @GetMapping("/severity/summary")
    public ResponseEntity<Object> getSeveritySummary() {
        return ResponseEntity.ok(platformGatewayService.getReportingSeveritySummary());
    }
}
