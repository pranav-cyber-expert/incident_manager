package com.pranav.incidentmanager.service;

import com.pranav.incidentmanager.dto.CaseRcaRequestDTO;
import com.pranav.incidentmanager.dto.CaseRcaResponseDTO;
import com.pranav.incidentmanager.entity.Case;
import com.pranav.incidentmanager.entity.CaseRca;
import com.pranav.incidentmanager.entity.RcaStatus;
import com.pranav.incidentmanager.exception.ResourceNotFoundException;
import com.pranav.incidentmanager.repository.CaseRcaRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class CaseRcaService {

    private final CaseRcaRepository caseRcaRepository;
    private final CaseAuditService caseAuditService;

    public CaseRcaService(CaseRcaRepository caseRcaRepository,
                          CaseAuditService caseAuditService) {
        this.caseRcaRepository = caseRcaRepository;
        this.caseAuditService = caseAuditService;
    }

    public CaseRcaResponseDTO getOrCreate(Long incidentId, Case incident) {
        CaseRca rca = caseRcaRepository.findByIncidentId(incidentId)
                .orElseGet(() -> createDefault(incident));
        return map(rca);
    }

    public CaseRcaResponseDTO getExisting(Long incidentId) {
        CaseRca rca = caseRcaRepository.findByIncidentId(incidentId)
                .orElseThrow(() -> new ResourceNotFoundException("RCA not found"));
        return map(rca);
    }

    public CaseRcaResponseDTO upsert(Case incident, CaseRcaRequestDTO dto, String changedBy) {
        CaseRca rca = caseRcaRepository.findByIncidentId(incident.getId())
                .orElseGet(() -> createDefault(incident));

        if (dto.getOwner() != null && !dto.getOwner().isBlank()) {
            rca.setOwner(dto.getOwner());
        }

        if (dto.getInterimSummary() != null && !dto.getInterimSummary().isBlank()) {
            rca.setInterimSummary(dto.getInterimSummary());
            rca.setInterimUpdatedAt(LocalDateTime.now());
            rca.setStatus(RcaStatus.INTERIM_AVAILABLE);
        }

        if (dto.getFinalSummary() != null && !dto.getFinalSummary().isBlank()) {
            rca.setFinalSummary(dto.getFinalSummary());
            rca.setFinalUpdatedAt(LocalDateTime.now());
            rca.setStatus(RcaStatus.FINAL_AVAILABLE);
        }

        CaseRca saved = caseRcaRepository.save(rca);
        caseAuditService.log(
                incident,
                "RCA_UPDATED",
                changedBy,
                "RCA updated with status " + saved.getStatus()
        );
        return map(saved);
    }

    public void deleteByIncidentId(Long incidentId) {
        caseRcaRepository.deleteByIncidentId(incidentId);
    }

    private CaseRca createDefault(Case incident) {
        CaseRca rca = new CaseRca();
        rca.setIncident(incident);
        rca.setStatus(RcaStatus.NOT_STARTED);
        return caseRcaRepository.save(rca);
    }

    private CaseRcaResponseDTO map(CaseRca rca) {
        return new CaseRcaResponseDTO(
                rca.getId(),
                rca.getVersion(),
                rca.getIncident().getId(),
                rca.getStatus().name(),
                rca.getOwner(),
                rca.getInterimSummary(),
                rca.getFinalSummary(),
                rca.getInterimUpdatedAt(),
                rca.getFinalUpdatedAt()
        );
    }
}
