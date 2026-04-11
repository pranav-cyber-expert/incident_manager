package com.pranav.incidentmanager.service;

import com.pranav.incidentmanager.dto.NotificationEventResponseDTO;
import com.pranav.incidentmanager.entity.*;
import com.pranav.incidentmanager.repository.NotificationEventRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class NotificationService {

    private final NotificationEventRepository notificationEventRepository;
    private final CaseAuditService caseAuditService;

    public NotificationService(NotificationEventRepository notificationEventRepository,
                               CaseAuditService caseAuditService) {
        this.notificationEventRepository = notificationEventRepository;
        this.caseAuditService = caseAuditService;
    }

    public void handleSlaTransition(Case incident, SlaStatus previousStatus, SlaStatus newStatus) {
        if (newStatus == SlaStatus.AT_RISK) {
            createIfAbsent(incident, NotificationEventType.SLA_AT_RISK, previousStatus, newStatus);
        } else if (newStatus == SlaStatus.BREACHED) {
            createIfAbsent(incident, NotificationEventType.SLA_BREACHED, previousStatus, newStatus);
        }
    }

    public List<NotificationEventResponseDTO> getCaseNotifications(Long incidentId) {
        return notificationEventRepository.findByIncidentIdOrderByCreatedAtDesc(incidentId)
                .stream()
                .map(event -> new NotificationEventResponseDTO(
                        event.getId(),
                        event.getIncident().getId(),
                        event.getEventType().name(),
                        event.getChannel().name(),
                        event.getStatus().name(),
                        event.getRecipient(),
                        event.getMessage(),
                        event.getCreatedAt(),
                        event.getProcessedAt()
                ))
                .toList();
    }

    public List<NotificationEventResponseDTO> getAllNotifications() {
        return notificationEventRepository.findAll()
                .stream()
                .map(event -> new NotificationEventResponseDTO(
                        event.getId(),
                        event.getIncident().getId(),
                        event.getEventType().name(),
                        event.getChannel().name(),
                        event.getStatus().name(),
                        event.getRecipient(),
                        event.getMessage(),
                        event.getCreatedAt(),
                        event.getProcessedAt()
                ))
                .toList();
    }

    public void deleteNotifications(Long incidentId) {
        notificationEventRepository.deleteByIncidentId(incidentId);
    }

    public void createEscalationNotification(Case incident, String recipient, String triggerType) {
        NotificationEvent event = new NotificationEvent();
        event.setIncident(incident);
        event.setEventType(NotificationEventType.SLA_BREACHED);
        event.setChannel(NotificationChannel.IN_APP);
        event.setStatus(NotificationStatus.SENT);
        event.setRecipient(recipient);
        event.setMessage("Escalation triggered for case #" + incident.getId() + " via " + triggerType + ".");
        event.setCreatedAt(LocalDateTime.now());
        event.setProcessedAt(LocalDateTime.now());
        notificationEventRepository.save(event);
    }

    private void createIfAbsent(Case incident,
                                NotificationEventType eventType,
                                SlaStatus previousStatus,
                                SlaStatus newStatus) {
        if (notificationEventRepository.existsByIncidentIdAndEventType(incident.getId(), eventType)) {
            return;
        }

        NotificationEvent event = new NotificationEvent();
        event.setIncident(incident);
        event.setEventType(eventType);
        event.setChannel(NotificationChannel.IN_APP);
        event.setStatus(NotificationStatus.PENDING);
        event.setRecipient(resolveRecipient(incident, eventType));
        event.setMessage(buildMessage(incident, eventType));
        event.setCreatedAt(LocalDateTime.now());
        event.setProcessedAt(LocalDateTime.now());
        event.setStatus(NotificationStatus.SENT);

        NotificationEvent savedEvent = notificationEventRepository.save(event);
        caseAuditService.log(
                incident,
                "NOTIFICATION_CREATED",
                "SYSTEM",
                "Created " + savedEvent.getEventType()
                        + " notification for " + savedEvent.getRecipient()
                        + " after SLA transition from " + previousStatus + " to " + newStatus
        );
    }

    private String resolveRecipient(Case incident, NotificationEventType eventType) {
        if (eventType == NotificationEventType.SLA_BREACHED) {
            return "INCIDENT_MANAGER";
        }

        return switch (incident.getSeverity()) {
            case CRITICAL -> "MAJOR_INCIDENT_TEAM";
            case HIGH -> "TEAM_MANAGER";
            case MEDIUM, LOW -> "TEAM_LEAD";
        };
    }

    private String buildMessage(Case incident, NotificationEventType eventType) {
        String base = "Case #" + incident.getId()
                + " (" + incident.getTitle() + ") for team "
                + incident.getAssignmentGroup().getName();

        if (eventType == NotificationEventType.SLA_BREACHED) {
            return base + " has breached its SLA. Immediate escalation is required.";
        }

        return base + " is at risk of SLA breach. Review and intervene before due time "
                + incident.getSlaDueAt() + ".";
    }
}
