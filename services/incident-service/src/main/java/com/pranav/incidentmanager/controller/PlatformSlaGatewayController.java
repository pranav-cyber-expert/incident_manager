package com.pranav.incidentmanager.controller;

import com.pranav.incidentmanager.dto.SlaPolicyRequestDTO;
import com.pranav.incidentmanager.service.PlatformGatewayService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/platform/sla")
@PreAuthorize("hasAuthority('ADMIN') or hasAuthority('MANAGER')")
public class PlatformSlaGatewayController {

    private final PlatformGatewayService platformGatewayService;

    public PlatformSlaGatewayController(PlatformGatewayService platformGatewayService) {
        this.platformGatewayService = platformGatewayService;
    }

    @GetMapping("/summary")
    public ResponseEntity<Object> getSummary() {
        return ResponseEntity.ok(platformGatewayService.getSlaSummary());
    }

    @GetMapping("/incidents")
    public ResponseEntity<Object> getIncidents(@RequestParam(required = false) String computedStatus,
                                               @RequestParam(required = false) String severity,
                                               @RequestParam(required = false) String assignmentGroupName,
                                               @RequestParam(required = false) String keyword) {
        return ResponseEntity.ok(platformGatewayService.getSlaIncidents(
                computedStatus,
                severity,
                assignmentGroupName,
                keyword
        ));
    }

    @GetMapping("/incidents/{caseId}")
    public ResponseEntity<Object> getIncident(@PathVariable Long caseId) {
        return ResponseEntity.ok(platformGatewayService.getSlaIncident(caseId));
    }

    @GetMapping("/incidents/at-risk")
    public ResponseEntity<Object> getAtRiskIncidents() {
        return ResponseEntity.ok(platformGatewayService.getAtRiskSlaIncidents());
    }

    @GetMapping("/incidents/paused")
    public ResponseEntity<Object> getPausedIncidents() {
        return ResponseEntity.ok(platformGatewayService.getPausedSlaIncidents());
    }

    @GetMapping("/incidents/breached")
    public ResponseEntity<Object> getBreachedIncidents() {
        return ResponseEntity.ok(platformGatewayService.getBreachedSlaIncidents());
    }

    @GetMapping("/severity-summary")
    public ResponseEntity<Object> getSeveritySummary() {
        return ResponseEntity.ok(platformGatewayService.getSlaSeveritySummary());
    }

    @GetMapping("/policies")
    public ResponseEntity<Object> getPolicies() {
        return ResponseEntity.ok(platformGatewayService.getSlaPolicies());
    }

    @PostMapping("/policies")
    public ResponseEntity<Object> upsertPolicy(@RequestBody SlaPolicyRequestDTO dto) {
        return ResponseEntity.ok(platformGatewayService.upsertSlaPolicy(dto));
    }
}
