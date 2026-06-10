package com.pranav.incidentmanager.service;

import com.pranav.incidentmanager.dto.CaseCommentRequestDTO;
import com.pranav.incidentmanager.dto.CaseCommentResponseDTO;
import com.pranav.incidentmanager.entity.Case;
import com.pranav.incidentmanager.entity.CaseComment;
import com.pranav.incidentmanager.entity.CaseCommentType;
import com.pranav.incidentmanager.repository.CaseCommentRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class CaseCommentService {

    private final CaseCommentRepository caseCommentRepository;
    private final CaseAuditService caseAuditService;

    public CaseCommentService(CaseCommentRepository caseCommentRepository,
                              CaseAuditService caseAuditService) {
        this.caseCommentRepository = caseCommentRepository;
        this.caseAuditService = caseAuditService;
    }

    public CaseCommentResponseDTO addComment(Case incident, CaseCommentRequestDTO dto, String actor) {
        CaseComment comment = new CaseComment();
        comment.setIncident(incident);
        comment.setType(CaseCommentType.valueOf(dto.getType()));
        comment.setMessage(dto.getMessage());
        comment.setCreatedBy(actor);
        comment.setCreatedAt(LocalDateTime.now());
        CaseComment saved = caseCommentRepository.save(comment);
        caseAuditService.log(incident, "CASE_NOTE_ADDED", actor, saved.getType() + ": " + saved.getMessage());
        return map(saved);
    }

    public List<CaseCommentResponseDTO> getComments(Long incidentId) {
        return caseCommentRepository.findByIncidentIdOrderByCreatedAtDesc(incidentId)
                .stream()
                .map(this::map)
                .toList();
    }

    public void deleteByIncidentId(Long incidentId) {
        caseCommentRepository.deleteByIncidentId(incidentId);
    }

    private CaseCommentResponseDTO map(CaseComment comment) {
        return new CaseCommentResponseDTO(
                comment.getId(),
                comment.getIncident().getId(),
                comment.getType().name(),
                comment.getMessage(),
                comment.getCreatedBy(),
                comment.getCreatedAt()
        );
    }
}
