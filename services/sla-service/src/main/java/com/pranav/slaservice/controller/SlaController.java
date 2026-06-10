package com.pranav.slaservice.controller;

import com.pranav.slaservice.dto.SlaIncidentResponseDTO;
import com.pranav.slaservice.dto.SlaDeadLetterEventResponseDTO;
import com.pranav.slaservice.dto.SlaPolicyRequestDTO;
import com.pranav.slaservice.dto.SlaSeveritySummaryDTO;
import com.pranav.slaservice.dto.SlaSummaryDTO;
import com.pranav.slaservice.entity.SlaPolicyProjection;
import com.pranav.slaservice.service.IncidentSlaProjectionService;
import com.pranav.slaservice.service.SlaPolicyProjectionService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/sla")
public class SlaController {

    private final IncidentSlaProjectionService incidentSlaProjectionService;
    private final SlaPolicyProjectionService slaPolicyProjectionService;

    public SlaController(IncidentSlaProjectionService incidentSlaProjectionService,
                         SlaPolicyProjectionService slaPolicyProjectionService) {
        this.incidentSlaProjectionService = incidentSlaProjectionService;
        this.slaPolicyProjectionService = slaPolicyProjectionService;
    }

    @GetMapping("/summary")
    public SlaSummaryDTO getSummary() {
        return incidentSlaProjectionService.getSummary();
    }

    @GetMapping("/incidents")
    public List<SlaIncidentResponseDTO> getIncidents(@RequestParam(required = false) String computedStatus,
                                                     @RequestParam(required = false) String severity,
                                                     @RequestParam(required = false) String assignmentGroupName,
                                                     @RequestParam(required = false) String keyword) {
        if ((computedStatus == null || computedStatus.isBlank())
                && (severity == null || severity.isBlank())
                && (assignmentGroupName == null || assignmentGroupName.isBlank())
                && (keyword == null || keyword.isBlank())) {
            return incidentSlaProjectionService.getAllIncidents();
        }
        return incidentSlaProjectionService.searchIncidents(computedStatus, severity, assignmentGroupName, keyword);
    }

    @GetMapping("/incidents/{caseId}")
    public SlaIncidentResponseDTO getIncident(@PathVariable Long caseId) {
        return incidentSlaProjectionService.getIncident(caseId);
    }

    @GetMapping("/incidents/at-risk")
    public List<SlaIncidentResponseDTO> getAtRiskIncidents() {
        return incidentSlaProjectionService.getAtRiskIncidents();
    }

    @GetMapping("/incidents/breached")
    public List<SlaIncidentResponseDTO> getBreachedIncidents() {
        return incidentSlaProjectionService.getBreachedIncidents();
    }

    @GetMapping("/incidents/paused")
    public List<SlaIncidentResponseDTO> getPausedIncidents() {
        return incidentSlaProjectionService.getPausedIncidents();
    }

    @GetMapping("/severity-summary")
    public List<SlaSeveritySummaryDTO> getSeveritySummary() {
        return incidentSlaProjectionService.getSeveritySummary();
    }

    @GetMapping("/policies")
    public List<SlaPolicyProjection> getPolicies() {
        return slaPolicyProjectionService.getAll();
    }

    @PostMapping("/policies")
    public SlaPolicyProjection createOrUpdatePolicy(@RequestBody SlaPolicyRequestDTO dto) {
        return slaPolicyProjectionService.createOrUpdate(dto);
    }

    @GetMapping("/dead-letter")
    public List<SlaDeadLetterEventResponseDTO> getDeadLetterEvents() {
        return incidentSlaProjectionService.getDeadLetterEvents();
    }

    @PostMapping("/dead-letter/{id}/retry")
    public SlaDeadLetterEventResponseDTO retryDeadLetterEvent(@PathVariable Long id) {
        return incidentSlaProjectionService.retryDeadLetterEvent(id);
    }
}
