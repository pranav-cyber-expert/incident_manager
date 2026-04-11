package com.pranav.incidentmanager.repository;

import com.pranav.incidentmanager.entity.CaseAuditLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CaseAuditLogRepository extends JpaRepository<CaseAuditLog, Long> {
    List<CaseAuditLog> findByIncidentIdOrderByChangedAtDesc(Long incidentId);
    void deleteByIncidentId(Long incidentId);
}
