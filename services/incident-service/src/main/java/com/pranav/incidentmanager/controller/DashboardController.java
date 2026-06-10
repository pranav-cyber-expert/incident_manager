package com.pranav.incidentmanager.controller;

import com.pranav.incidentmanager.dto.CaseResponseDTO;
import com.pranav.incidentmanager.dto.DashboardSummaryDTO;
import com.pranav.incidentmanager.service.DashboardService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/dashboard")
@PreAuthorize("hasAuthority('ADMIN') or hasAuthority('MANAGER')")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/summary")
    public ResponseEntity<DashboardSummaryDTO> getSummary() {
        return ResponseEntity.ok()
                .header(HttpHeaders.WARNING, "299 - Legacy monolith dashboard endpoint. Prefer /platform/reporting/summary")
                .header("X-IMS-Legacy-Endpoint", "true")
                .body(dashboardService.getSummary());
    }

    @GetMapping("/high-severity")
    public ResponseEntity<List<CaseResponseDTO>> getHighSeverityOpenCases() {
        return ResponseEntity.ok()
                .header(HttpHeaders.WARNING, "299 - Legacy monolith dashboard endpoint. Prefer /platform/reporting/high-severity")
                .header("X-IMS-Legacy-Endpoint", "true")
                .body(dashboardService.getHighSeverityOpenCases());
    }
}
