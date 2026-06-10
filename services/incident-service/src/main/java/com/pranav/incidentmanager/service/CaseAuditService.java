package com.pranav.incidentmanager.service;

import com.pranav.incidentmanager.dto.CaseAuditLogResponseDTO;
import com.pranav.incidentmanager.entity.Case;
import com.pranav.incidentmanager.entity.CaseAuditLog;
import com.pranav.incidentmanager.repository.CaseAuditLogRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class CaseAuditService {

    private final CaseAuditLogRepository caseAuditLogRepository;

    public CaseAuditService(CaseAuditLogRepository caseAuditLogRepository) {
        this.caseAuditLogRepository = caseAuditLogRepository;
    }

    public void log(Case incident, String action, String changedBy, String details) {
        CaseAuditLog auditLog = new CaseAuditLog();
        auditLog.setIncident(incident);
        auditLog.setAction(action);
        auditLog.setChangedBy(changedBy);
        auditLog.setChangedAt(LocalDateTime.now());
        auditLog.setDetails(details);
        caseAuditLogRepository.save(auditLog);
    }

    public List<CaseAuditLogResponseDTO> getAuditHistory(Long incidentId) {
        return caseAuditLogRepository.findByIncidentIdOrderByChangedAtDesc(incidentId)
                .stream()
                .map(log -> new CaseAuditLogResponseDTO(
                        log.getId(),
                        log.getAction(),
                        log.getChangedBy(),
                        log.getChangedAt(),
                        log.getDetails()
                ))
                .toList();
    }

    void deleteAuditHistoryForTestOnly(Long incidentId) {
        caseAuditLogRepository.deleteByIncidentId(incidentId);
    }
}
