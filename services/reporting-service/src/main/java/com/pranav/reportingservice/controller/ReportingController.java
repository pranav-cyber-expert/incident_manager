package com.pranav.reportingservice.controller;

import com.pranav.reportingservice.dto.ReportingIncidentSearchCriteriaDTO;
import com.pranav.reportingservice.dto.ReportingOperationalMetricsDTO;
import com.pranav.reportingservice.dto.ReportingSummaryDTO;
import com.pranav.reportingservice.dto.SeveritySummaryDTO;
import com.pranav.reportingservice.dto.TeamIncidentSummaryDTO;
import com.pranav.reportingservice.entity.IncidentProjection;
import com.pranav.reportingservice.service.ReportingProjectionService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/reporting")
public class ReportingController {

    private final ReportingProjectionService reportingProjectionService;

    public ReportingController(ReportingProjectionService reportingProjectionService) {
        this.reportingProjectionService = reportingProjectionService;
    }

    @GetMapping("/summary")
    public ReportingSummaryDTO getSummary() {
        return reportingProjectionService.getSummary();
    }

    @GetMapping("/analytics/operational")
    public ReportingOperationalMetricsDTO getOperationalMetrics() {
        return reportingProjectionService.getOperationalMetrics();
    }

    @GetMapping("/high-severity")
    public List<IncidentProjection> getHighSeverity() {
        return reportingProjectionService.getHighSeverityOpenCases();
    }

    @GetMapping("/incidents")
    public List<IncidentProjection> searchIncidents(@RequestParam(required = false) String status,
                                                    @RequestParam(required = false) String severity,
                                                    @RequestParam(required = false) String slaStatus,
                                                    @RequestParam(required = false) String assignmentGroupName,
                                                    @RequestParam(required = false) Long assigneeId,
                                                    @RequestParam(required = false) Boolean majorIncident,
                                                    @RequestParam(required = false) String keyword) {
        ReportingIncidentSearchCriteriaDTO criteria = new ReportingIncidentSearchCriteriaDTO();
        criteria.setStatus(status);
        criteria.setSeverity(severity);
        criteria.setSlaStatus(slaStatus);
        criteria.setAssignmentGroupName(assignmentGroupName);
        criteria.setAssigneeId(assigneeId);
        criteria.setMajorIncident(majorIncident);
        criteria.setKeyword(keyword);
        return reportingProjectionService.searchIncidents(criteria);
    }

    @GetMapping("/teams/summary")
    public List<TeamIncidentSummaryDTO> getTeamSummaries() {
        return reportingProjectionService.getTeamSummaries();
    }

    @GetMapping("/severity/summary")
    public List<SeveritySummaryDTO> getSeveritySummaries() {
        return reportingProjectionService.getSeveritySummaries();
    }
}
