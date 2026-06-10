package com.pranav.incidentmanager.service;

import com.pranav.incidentmanager.dto.CaseCommentResponseDTO;
import com.pranav.incidentmanager.dto.CaseTimelineEventDTO;
import com.pranav.incidentmanager.dto.NotificationEventResponseDTO;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
public class CaseTimelineService {

    private final CaseAuditService caseAuditService;
    private final CaseCommentService caseCommentService;
    private final NotificationService notificationService;

    public CaseTimelineService(CaseAuditService caseAuditService,
                               CaseCommentService caseCommentService,
                               NotificationService notificationService) {
        this.caseAuditService = caseAuditService;
        this.caseCommentService = caseCommentService;
        this.notificationService = notificationService;
    }

    public List<CaseTimelineEventDTO> getTimeline(Long incidentId) {
        List<CaseTimelineEventDTO> timeline = new ArrayList<>();

        caseAuditService.getAuditHistory(incidentId).forEach(event ->
                timeline.add(new CaseTimelineEventDTO(
                        "AUDIT",
                        event.getAction(),
                        event.getChangedBy(),
                        event.getDetails(),
                        event.getChangedAt()
                ))
        );

        caseCommentService.getComments(incidentId).forEach(comment ->
                timeline.add(new CaseTimelineEventDTO(
                        "COMMENT",
                        comment.getType(),
                        comment.getCreatedBy(),
                        comment.getMessage(),
                        comment.getCreatedAt()
                ))
        );

        notificationService.getCaseNotifications(incidentId).forEach(event ->
                timeline.add(new CaseTimelineEventDTO(
                        "NOTIFICATION",
                        event.getEventType(),
                        event.getRecipient(),
                        event.getMessage(),
                        event.getCreatedAt()
                ))
        );

        return timeline.stream()
                .sorted(Comparator.comparing(CaseTimelineEventDTO::getOccurredAt).reversed())
                .toList();
    }
}
