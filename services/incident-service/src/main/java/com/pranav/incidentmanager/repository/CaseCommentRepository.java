package com.pranav.incidentmanager.repository;

import com.pranav.incidentmanager.entity.CaseComment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CaseCommentRepository extends JpaRepository<CaseComment, Long> {
    List<CaseComment> findByIncidentIdOrderByCreatedAtDesc(Long incidentId);
    void deleteByIncidentId(Long incidentId);
}
