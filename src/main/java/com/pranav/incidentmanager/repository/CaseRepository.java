package com.pranav.incidentmanager.repository;

import com.pranav.incidentmanager.entity.Case;
import com.pranav.incidentmanager.entity.CaseSeverity;
import com.pranav.incidentmanager.entity.CaseStatus;
import com.pranav.incidentmanager.entity.SlaStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CaseRepository extends JpaRepository<Case, Long>, CaseRepositoryCustom {
    List<Case> findByStatusNot(CaseStatus status);
    long countByStatus(CaseStatus status);
    long countByStatusNot(CaseStatus status);
    long countBySlaStatus(SlaStatus status);
    long countBySeverityAndStatusNot(CaseSeverity severity, CaseStatus status);
    long countByMajorIncidentTrueAndStatusNot(CaseStatus status);
    List<Case> findBySeverityInAndStatusNot(List<CaseSeverity> severities, CaseStatus status);
}
