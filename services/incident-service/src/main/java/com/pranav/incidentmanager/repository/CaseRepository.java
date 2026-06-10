package com.pranav.incidentmanager.repository;

import com.pranav.incidentmanager.entity.Case;
import com.pranav.incidentmanager.entity.CaseSeverity;
import com.pranav.incidentmanager.entity.CaseStatus;
import com.pranav.incidentmanager.entity.SlaStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface CaseRepository extends JpaRepository<Case, Long>, CaseRepositoryCustom {
    List<Case> findByDeletedAtIsNull();
    Page<Case> findByDeletedAtIsNull(Pageable pageable);
    List<Case> findByStatusNot(CaseStatus status);
    List<Case> findByStatusNotIn(List<CaseStatus> statuses);
    List<Case> findByStatusNotInAndDeletedAtIsNull(List<CaseStatus> statuses);
    long countByStatus(CaseStatus status);
    long countByStatusNot(CaseStatus status);
    long countByStatusNotIn(List<CaseStatus> statuses);
    long countByStatusAndDeletedAtIsNull(CaseStatus status);
    long countByStatusNotInAndDeletedAtIsNull(List<CaseStatus> statuses);
    long countBySlaStatus(SlaStatus status);
    long countBySlaStatusAndDeletedAtIsNull(SlaStatus status);
    long countBySeverityAndStatusNot(CaseSeverity severity, CaseStatus status);
    long countBySeverityAndStatusNotIn(CaseSeverity severity, List<CaseStatus> statuses);
    long countBySeverityAndStatusNotInAndDeletedAtIsNull(CaseSeverity severity, List<CaseStatus> statuses);
    long countByMajorIncidentTrueAndStatusNot(CaseStatus status);
    long countByMajorIncidentTrueAndStatusNotIn(List<CaseStatus> statuses);
    long countByMajorIncidentTrueAndStatusNotInAndDeletedAtIsNull(List<CaseStatus> statuses);
    List<Case> findBySeverityInAndStatusNot(List<CaseSeverity> severities, CaseStatus status);
    List<Case> findBySeverityInAndStatusNotIn(List<CaseSeverity> severities, List<CaseStatus> statuses);
    List<Case> findBySeverityInAndStatusNotInAndDeletedAtIsNull(List<CaseSeverity> severities, List<CaseStatus> statuses);
}
