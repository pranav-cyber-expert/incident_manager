package com.pranav.reportingservice.controller;

import com.pranav.reportingservice.dto.ReportingIncidentSearchCriteriaDTO;
import com.pranav.reportingservice.dto.ReportingOperationalMetricsDTO;
import com.pranav.reportingservice.dto.ReportingSummaryDTO;
import com.pranav.reportingservice.dto.ReportingDeadLetterEventResponseDTO;
import com.pranav.reportingservice.dto.ReportingTrendSeriesDTO;
import com.pranav.reportingservice.dto.SeveritySummaryDTO;
import com.pranav.reportingservice.dto.TeamIncidentSummaryDTO;
import com.pranav.reportingservice.entity.IncidentProjection;
import com.pranav.reportingservice.service.ReportingProjectionService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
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

    @GetMapping("/analytics/trends")
    public ReportingTrendSeriesDTO getTrendSeries(@RequestParam(defaultValue = "7") int days) {
        return reportingProjectionService.getTrendSeries(days);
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

    @GetMapping("/dead-letter")
    public List<ReportingDeadLetterEventResponseDTO> getDeadLetterEvents() {
        return reportingProjectionService.getDeadLetterEvents();
    }

    @PostMapping("/dead-letter/{id}/retry")
    public ReportingDeadLetterEventResponseDTO retryDeadLetterEvent(@PathVariable Long id) {
        return reportingProjectionService.retryDeadLetterEvent(id);
    }
}
