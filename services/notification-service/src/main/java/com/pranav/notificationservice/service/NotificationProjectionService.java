package com.pranav.notificationservice.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pranav.notificationservice.delivery.NotificationDeliveryRouter;
import com.pranav.notificationservice.dto.IncidentEventPayloadDTO;
import com.pranav.notificationservice.dto.NotificationRecordResponseDTO;
import com.pranav.notificationservice.dto.NotificationSummaryDTO;
import com.pranav.notificationservice.dto.SlaStatusChangedEventDTO;
import com.pranav.notificationservice.entity.InboundIncidentEvent;
import com.pranav.notificationservice.entity.NotificationChannel;
import com.pranav.notificationservice.entity.NotificationDeliveryStatus;
import com.pranav.notificationservice.entity.NotificationRecord;
import com.pranav.notificationservice.repository.InboundIncidentEventRepository;
import com.pranav.notificationservice.repository.NotificationRecordRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class NotificationProjectionService {

    private static final Logger log = LoggerFactory.getLogger(NotificationProjectionService.class);
    private static final String SUPPORTED_SCHEMA_VERSION = "v1";
    private static final int MAX_RETRY_COUNT = 5;

    private final InboundIncidentEventRepository inboundIncidentEventRepository;
    private final NotificationRecordRepository notificationRecordRepository;
    private final NotificationDeliveryRouter notificationDeliveryRouter;
    private final ObjectMapper objectMapper;

    public NotificationProjectionService(InboundIncidentEventRepository inboundIncidentEventRepository,
                                         NotificationRecordRepository notificationRecordRepository,
                                         NotificationDeliveryRouter notificationDeliveryRouter,
                                         ObjectMapper objectMapper) {
        this.inboundIncidentEventRepository = inboundIncidentEventRepository;
        this.notificationRecordRepository = notificationRecordRepository;
        this.notificationDeliveryRouter = notificationDeliveryRouter;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public void processRawEvent(String payload) {
        try {
            JsonNode root = objectMapper.readTree(payload);
            if (shouldIgnorePayload(root)) {
                log.info("Skipping non-notification incident event payload with eventType {}", root.path("eventType").asText("UNKNOWN"));
                return;
            }
            IncidentEventPayloadDTO event = objectMapper.readValue(payload, IncidentEventPayloadDTO.class);
            MDC.put("correlationId", event.getCorrelationId());
            validateSchema(event);
            String eventKey = buildEventKey(event);

            if (inboundIncidentEventRepository.existsByEventKey(eventKey)) {
                log.info("Skipping duplicate notification event {} for case {}", event.getEventType(), event.getCaseId());
                return;
            }

            if (isStaleEvent(event)) {
                log.info("Skipping stale notification event {} for case {}", event.getEventType(), event.getCaseId());
                return;
            }

            InboundIncidentEvent inbound = new InboundIncidentEvent();
            inbound.setCaseId(event.getCaseId());
            inbound.setSchemaVersion(event.getSchemaVersion());
            inbound.setProducer(event.getProducer());
            inbound.setEventType(event.getEventType());
            inbound.setEventKey(eventKey);
            inbound.setPayload(payload);
            inbound.setOccurredAt(resolveOccurredAt(event));
            inbound.setReceivedAt(LocalDateTime.now());
            inboundIncidentEventRepository.save(inbound);

            NotificationRecord record = new NotificationRecord();
            record.setCaseId(event.getCaseId());
            record.setSchemaVersion(event.getSchemaVersion());
            record.setProducer(event.getProducer());
            record.setEventType(event.getEventType());
            record.setChannel(resolveChannel(event));
            record.setDeliveryStatus(NotificationDeliveryStatus.PENDING);
            record.setRecipient(resolveRecipient(event));
            record.setMessage(buildMessage(event));
            record.setCreatedAt(LocalDateTime.now());
            record.setRetryCount(0);
            record.setNextAttemptAt(LocalDateTime.now());
            notificationRecordRepository.save(record);
            log.info("Projected notification event {} for case {}", event.getEventType(), event.getCaseId());
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to process incident event payload", ex);
        } finally {
            MDC.remove("correlationId");
        }
    }

    @Transactional
    public void processRawSlaEvent(String payload) {
        try {
            SlaStatusChangedEventDTO event = objectMapper.readValue(payload, SlaStatusChangedEventDTO.class);
            MDC.put("correlationId", event.getCorrelationId());
            validateSchema(event.getSchemaVersion());
            String eventKey = buildEventKey(event);

            if (inboundIncidentEventRepository.existsByEventKey(eventKey)) {
                log.info("Skipping duplicate SLA notification event {} for case {}", event.getEventType(), event.getCaseId());
                return;
            }

            if (isStaleSlaEvent(event)) {
                log.info("Skipping stale SLA notification event {} for case {}", event.getEventType(), event.getCaseId());
                return;
            }

            InboundIncidentEvent inbound = new InboundIncidentEvent();
            inbound.setCaseId(event.getCaseId());
            inbound.setSchemaVersion(event.getSchemaVersion());
            inbound.setProducer(event.getProducer());
            inbound.setEventType(event.getEventType());
            inbound.setEventKey(eventKey);
            inbound.setPayload(payload);
            inbound.setOccurredAt(resolveOccurredAt(event));
            inbound.setReceivedAt(LocalDateTime.now());
            inboundIncidentEventRepository.save(inbound);

            NotificationRecord record = new NotificationRecord();
            record.setCaseId(event.getCaseId());
            record.setSchemaVersion(event.getSchemaVersion());
            record.setProducer(event.getProducer());
            record.setEventType(event.getEventType());
            record.setChannel(resolveChannel(event));
            record.setDeliveryStatus(NotificationDeliveryStatus.PENDING);
            record.setRecipient(resolveRecipient(event));
            record.setMessage(buildMessage(event));
            record.setCreatedAt(LocalDateTime.now());
            record.setRetryCount(0);
            record.setNextAttemptAt(LocalDateTime.now());
            notificationRecordRepository.save(record);
            log.info("Projected SLA notification event {} for case {}", event.getEventType(), event.getCaseId());
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to process SLA event payload", ex);
        } finally {
            MDC.remove("correlationId");
        }
    }

    @Scheduled(fixedDelay = 30000)
    public void processPendingNotifications() {
        List<NotificationRecord> dueRecords = notificationRecordRepository.findByDeliveryStatusInAndNextAttemptAtLessThanEqual(
                List.of(NotificationDeliveryStatus.PENDING, NotificationDeliveryStatus.RETRY),
                LocalDateTime.now()
        );

        for (NotificationRecord record : dueRecords) {
            attemptDelivery(record);
        }
    }

    public List<NotificationRecordResponseDTO> getAllNotifications() {
        return notificationRecordRepository.findAllByOrderByCreatedAtDesc()
                .stream()
                .map(this::mapRecord)
                .toList();
    }

    public List<NotificationRecordResponseDTO> getCaseNotifications(Long caseId) {
        return notificationRecordRepository.findByCaseIdOrderByCreatedAtDesc(caseId)
                .stream()
                .map(this::mapRecord)
                .toList();
    }

    public List<NotificationRecordResponseDTO> getNotificationsByStatus(NotificationDeliveryStatus status) {
        return notificationRecordRepository.findByDeliveryStatusOrderByCreatedAtDesc(status)
                .stream()
                .map(this::mapRecord)
                .toList();
    }

    public List<NotificationRecordResponseDTO> getRetryQueue() {
        return notificationRecordRepository.findByDeliveryStatusInOrderByCreatedAtDesc(
                        List.of(NotificationDeliveryStatus.PENDING, NotificationDeliveryStatus.RETRY))
                .stream()
                .map(this::mapRecord)
                .toList();
    }

    public List<NotificationRecordResponseDTO> getDeadLetterNotifications() {
        return notificationRecordRepository.findByDeliveryStatusOrderByCreatedAtDesc(NotificationDeliveryStatus.DEAD_LETTER)
                .stream()
                .map(this::mapRecord)
                .toList();
    }

    public NotificationSummaryDTO getSummary() {
        return new NotificationSummaryDTO(
                notificationRecordRepository.count(),
                notificationRecordRepository.countByDeliveryStatus(NotificationDeliveryStatus.PENDING),
                notificationRecordRepository.countByDeliveryStatus(NotificationDeliveryStatus.RETRY),
                notificationRecordRepository.countByDeliveryStatus(NotificationDeliveryStatus.SENT),
                notificationRecordRepository.countByDeliveryStatus(NotificationDeliveryStatus.FAILED),
                notificationRecordRepository.countByDeliveryStatus(NotificationDeliveryStatus.DEAD_LETTER)
        );
    }

    public NotificationRecordResponseDTO retryNotification(Long id) {
        NotificationRecord record = notificationRecordRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Notification not found"));

        record.setDeliveryStatus(NotificationDeliveryStatus.PENDING);
        record.setNextAttemptAt(LocalDateTime.now());
        record.setLastError(null);
        notificationRecordRepository.save(record);
        return mapRecord(record);
    }

    private void attemptDelivery(NotificationRecord record) {
        record.setLastAttemptAt(LocalDateTime.now());
        try {
            deliver(record);
            record.setDeliveryStatus(NotificationDeliveryStatus.SENT);
            record.setDeliveredAt(LocalDateTime.now());
            record.setNextAttemptAt(null);
            record.setLastError(null);
        } catch (Exception ex) {
            handleDeliveryFailure(record, ex);
        }
        notificationRecordRepository.save(record);
        log.info("Notification {} for case {} is now {}", record.getId(), record.getCaseId(), record.getDeliveryStatus());
    }

    private void deliver(NotificationRecord record) {
        notificationDeliveryRouter.deliver(record);
    }

    private void handleDeliveryFailure(NotificationRecord record, Exception ex) {
        int nextRetryCount = record.getRetryCount() != null ? record.getRetryCount() + 1 : 1;
        record.setRetryCount(nextRetryCount);
        record.setLastError(ex.getMessage());

        if (nextRetryCount >= MAX_RETRY_COUNT) {
            record.setDeliveryStatus(NotificationDeliveryStatus.DEAD_LETTER);
            record.setNextAttemptAt(null);
            return;
        }

        record.setDeliveryStatus(NotificationDeliveryStatus.RETRY);
        record.setNextAttemptAt(LocalDateTime.now().plusMinutes(resolveBackoffMinutes(nextRetryCount)));
    }

    private long resolveBackoffMinutes(int retryCount) {
        return switch (retryCount) {
            case 1 -> 1;
            case 2 -> 2;
            case 3 -> 5;
            default -> 10;
        };
    }

    private NotificationRecordResponseDTO mapRecord(NotificationRecord record) {
        return new NotificationRecordResponseDTO(
                record.getId(),
                record.getCaseId(),
                record.getEventType(),
                record.getChannel().name(),
                record.getDeliveryStatus().name(),
                record.getRecipient(),
                record.getMessage(),
                record.getRetryCount(),
                record.getCreatedAt(),
                record.getNextAttemptAt(),
                record.getLastAttemptAt(),
                record.getDeliveredAt(),
                record.getLastError()
        );
    }

    private NotificationChannel resolveChannel(IncidentEventPayloadDTO event) {
        if (event.isMajorIncident() || "ESCALATION_TRIGGERED".equals(event.getEventType())) {
            return NotificationChannel.EMAIL;
        }
        return NotificationChannel.IN_APP;
    }

    private NotificationChannel resolveChannel(SlaStatusChangedEventDTO event) {
        if ("SLA_BREACHED".equals(event.getEventType())) {
            return NotificationChannel.EMAIL;
        }
        return NotificationChannel.IN_APP;
    }

    private String resolveRecipient(IncidentEventPayloadDTO event) {
        if ("ESCALATION_TRIGGERED".equals(event.getEventType())) {
            return "INCIDENT_COMMAND";
        }
        if (event.isMajorIncident()) {
            return "MAJOR_INCIDENT_TEAM";
        }
        return switch (event.getSeverity()) {
            case "CRITICAL" -> "INCIDENT_MANAGER";
            case "HIGH" -> "TEAM_MANAGER";
            default -> "TEAM_LEAD";
        };
    }

    private String resolveRecipient(SlaStatusChangedEventDTO event) {
        if ("SLA_BREACHED".equals(event.getEventType())) {
            return "INCIDENT_MANAGER";
        }
        if ("SLA_AT_RISK".equals(event.getEventType())) {
            return switch (event.getSeverity() != null ? event.getSeverity() : "") {
                case "CRITICAL" -> "MAJOR_INCIDENT_TEAM";
                case "HIGH" -> "TEAM_MANAGER";
                default -> "TEAM_LEAD";
            };
        }
        return event.getAssigneeEmail() != null ? event.getAssigneeEmail() : "TEAM_LEAD";
    }

    private String buildMessage(IncidentEventPayloadDTO event) {
        return "Notification projection for case #" + event.getCaseId()
                + " event " + event.getEventType()
                + " severity " + event.getSeverity();
    }

    private String buildMessage(SlaStatusChangedEventDTO event) {
        return "SLA notification for case #" + event.getCaseId()
                + " changed from " + event.getPreviousSlaStatus()
                + " to " + event.getCurrentSlaStatus()
                + " severity " + event.getSeverity();
    }

    private void validateSchema(IncidentEventPayloadDTO event) {
        validateSchema(event.getSchemaVersion());
    }

    private void validateSchema(String schemaVersion) {
        if (!SUPPORTED_SCHEMA_VERSION.equals(schemaVersion)) {
            throw new IllegalArgumentException("Unsupported event schema version: " + schemaVersion);
        }
    }

    private boolean isStaleEvent(IncidentEventPayloadDTO event) {
        Optional<InboundIncidentEvent> latestInbound = inboundIncidentEventRepository.findTopByCaseIdOrderByOccurredAtDesc(event.getCaseId());
        if (latestInbound.isEmpty()) {
            return false;
        }

        LocalDateTime occurredAt = resolveOccurredAt(event);
        LocalDateTime latestOccurredAt = latestInbound.get().getOccurredAt();
        return latestOccurredAt != null && occurredAt.isBefore(latestOccurredAt);
    }

    private LocalDateTime resolveOccurredAt(IncidentEventPayloadDTO event) {
        return event.getOccurredAt() != null ? event.getOccurredAt() : LocalDateTime.now();
    }

    private LocalDateTime resolveOccurredAt(SlaStatusChangedEventDTO event) {
        return event.getOccurredAt() != null ? event.getOccurredAt() : LocalDateTime.now();
    }

    private String buildEventKey(IncidentEventPayloadDTO event) {
        if (event.getEventId() != null && !event.getEventId().isBlank()) {
            return event.getEventId();
        }
        return String.join("|",
                event.getSchemaVersion(),
                event.getProducer(),
                String.valueOf(event.getCaseId()),
                event.getEventType(),
                String.valueOf(resolveOccurredAt(event)),
                event.getCorrelationId() != null ? event.getCorrelationId() : "NA");
    }

    private boolean isStaleSlaEvent(SlaStatusChangedEventDTO event) {
        Optional<InboundIncidentEvent> latestInbound = inboundIncidentEventRepository
                .findTopByCaseIdAndProducerOrderByOccurredAtDesc(event.getCaseId(), event.getProducer());
        if (latestInbound.isEmpty()) {
            return false;
        }

        LocalDateTime occurredAt = resolveOccurredAt(event);
        LocalDateTime latestOccurredAt = latestInbound.get().getOccurredAt();
        return latestOccurredAt != null && occurredAt.isBefore(latestOccurredAt);
    }

    private String buildEventKey(SlaStatusChangedEventDTO event) {
        if (event.getEventId() != null && !event.getEventId().isBlank()) {
            return event.getEventId();
        }
        return String.join("|",
                event.getSchemaVersion(),
                event.getProducer(),
                String.valueOf(event.getCaseId()),
                event.getEventType(),
                String.valueOf(resolveOccurredAt(event)),
                event.getCorrelationId() != null ? event.getCorrelationId() : "NA");
    }

    private boolean shouldIgnorePayload(JsonNode root) {
        String eventType = root.path("eventType").asText("");
        return "ESCALATION_TRIGGERED".equalsIgnoreCase(eventType);
    }
}
