package com.pranav.slaservice.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.pranav.slaservice.dto.IncidentEventPayloadDTO;
import com.pranav.slaservice.dto.SlaDeadLetterEventResponseDTO;
import com.pranav.slaservice.dto.SlaIncidentResponseDTO;
import com.pranav.slaservice.dto.SlaSeveritySummaryDTO;
import com.pranav.slaservice.dto.SlaSummaryDTO;
import com.pranav.slaservice.entity.IncidentSlaProjection;
import com.pranav.slaservice.entity.ProcessedIncidentEvent;
import com.pranav.slaservice.entity.SlaDeadLetterEvent;
import com.pranav.slaservice.entity.SlaPolicyProjection;
import com.pranav.slaservice.entity.SlaProjectionStatus;
import com.pranav.slaservice.repository.IncidentSlaProjectionRepository;
import com.pranav.slaservice.repository.ProcessedIncidentEventRepository;
import com.pranav.slaservice.repository.SlaDeadLetterEventRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class IncidentSlaProjectionService {

    private static final Logger log = LoggerFactory.getLogger(IncidentSlaProjectionService.class);
    private static final String SUPPORTED_SCHEMA_VERSION = "v1";

    private final IncidentSlaProjectionRepository repository;
    private final ProcessedIncidentEventRepository processedIncidentEventRepository;
    private final SlaDeadLetterEventRepository slaDeadLetterEventRepository;
    private final SlaPolicyProjectionService slaPolicyProjectionService;
    private final SlaOutboxEventService slaOutboxEventService;
    private final ObjectMapper objectMapper;

    public IncidentSlaProjectionService(IncidentSlaProjectionRepository repository,
                                        ProcessedIncidentEventRepository processedIncidentEventRepository,
                                        SlaDeadLetterEventRepository slaDeadLetterEventRepository,
                                        SlaPolicyProjectionService slaPolicyProjectionService,
                                        SlaOutboxEventService slaOutboxEventService,
                                        ObjectMapper objectMapper) {
        this.repository = repository;
        this.processedIncidentEventRepository = processedIncidentEventRepository;
        this.slaDeadLetterEventRepository = slaDeadLetterEventRepository;
        this.slaPolicyProjectionService = slaPolicyProjectionService;
        this.slaOutboxEventService = slaOutboxEventService;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public void processRawEvent(String payload) {
        processRawEvent(payload, true);
    }

    @Transactional
    public SlaDeadLetterEventResponseDTO retryDeadLetterEvent(Long id) {
        SlaDeadLetterEvent deadLetterEvent = slaDeadLetterEventRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("SLA dead letter event not found"));

        deadLetterEvent.setRetryCount(deadLetterEvent.getRetryCount() + 1);
        deadLetterEvent.setLastRetriedAt(LocalDateTime.now());
        slaDeadLetterEventRepository.save(deadLetterEvent);

        boolean resolved = processRawEvent(deadLetterEvent.getPayload(), false);
        if (resolved) {
            deadLetterEvent.setResolved(true);
            deadLetterEvent.setErrorMessage("Resolved by manual retry");
            slaDeadLetterEventRepository.save(deadLetterEvent);
        }

        return mapDeadLetter(deadLetterEvent);
    }

    public List<SlaDeadLetterEventResponseDTO> getDeadLetterEvents() {
        return slaDeadLetterEventRepository.findAllByOrderByFailedAtDesc().stream()
                .map(this::mapDeadLetter)
                .toList();
    }

    private boolean processRawEvent(String payload, boolean createDeadLetterOnFailure) {
        try {
            JsonNode root = objectMapper.readTree(payload);
            if (shouldIgnorePayload(root)) {
                log.info("Skipping non-SLA incident event payload with eventType {}", root.path("eventType").asText("UNKNOWN"));
                return true;
            }
            IncidentEventPayloadDTO event = objectMapper.readValue(payload, IncidentEventPayloadDTO.class);
            MDC.put("correlationId", event.getCorrelationId());
            validateSchema(event);
            String eventKey = buildEventKey(event);

            if (processedIncidentEventRepository.existsByEventKey(eventKey)) {
                log.info("Skipping duplicate SLA event {} for case {}", event.getEventType(), event.getCaseId());
                return true;
            }

            IncidentSlaProjection projection = repository.findById(event.getCaseId())
                    .orElseGet(IncidentSlaProjection::new);
            if (isStaleEvent(projection, event)) {
                log.info("Skipping stale SLA event {} for case {}", event.getEventType(), event.getCaseId());
                persistProcessedEvent(event, eventKey);
                return true;
            }
            SlaProjectionStatus previousStatus = projection.getComputedStatus();
            projection.setCaseId(event.getCaseId());
            projection.setTitle(event.getTitle());
            projection.setSeverity(event.getSeverity());
            projection.setStatus(event.getStatus());
            projection.setSlaTargetMinutes(resolveTargetMinutes(event));
            projection.setSlaDueAt(resolveDueAt(event));
            projection.setSlaPausedAt(event.getSlaPausedAt());
            projection.setTotalPausedMinutes(event.getTotalPausedMinutes());
            projection.setSlaPauseReason(event.getSlaPauseReason());
            projection.setAssignmentGroupName(event.getAssignmentGroupName());
            projection.setAssigneeId(event.getAssigneeId());
            projection.setAssigneeEmail(event.getAssigneeEmail());
            projection.setCreatedAt(event.getCreatedAt());
            projection.setClosedAt(event.getClosedAt());
            projection.setDeletedAt(event.getDeletedAt());
            projection.setDeletedBy(event.getDeletedBy());
            projection.setDeletionReason(event.getDeletionReason());
            projection.setLastEventType(event.getEventType());
            projection.setLastEventAt(event.getOccurredAt());
            SlaProjectionStatus currentStatus = calculateStatus(projection, LocalDateTime.now());
            projection.setComputedStatus(currentStatus);
            repository.save(projection);
            persistProcessedEvent(event, eventKey);
            slaOutboxEventService.captureStatusChanged(projection, previousStatus, currentStatus);
            log.info("Updated SLA projection for case {} from event {}", event.getCaseId(), event.getEventType());
            return true;
        } catch (Exception ex) {
            log.error("Failed to process incident SLA payload", ex);
            if (createDeadLetterOnFailure) {
                persistDeadLetter(payload, ex);
            }
            return false;
        } finally {
            MDC.remove("correlationId");
        }
    }

    @Scheduled(fixedDelay = 60000)
    public void refreshComputedStatuses() {
        List<IncidentSlaProjection> incidents = activeIncidents();
        LocalDateTime now = LocalDateTime.now();
        for (IncidentSlaProjection incident : incidents) {
            SlaProjectionStatus previousStatus = incident.getComputedStatus();
            SlaProjectionStatus currentStatus = calculateStatus(incident, now);
            incident.setComputedStatus(currentStatus);
            slaOutboxEventService.captureStatusChanged(incident, previousStatus, currentStatus);
        }
        repository.saveAll(incidents);
    }

    public SlaSummaryDTO getSummary() {
        List<IncidentSlaProjection> incidents = activeIncidents();
        return new SlaSummaryDTO(
                incidents.size(),
                incidents.stream().filter(incident -> incident.getComputedStatus() == SlaProjectionStatus.ON_TRACK).count(),
                incidents.stream().filter(incident -> incident.getComputedStatus() == SlaProjectionStatus.AT_RISK).count(),
                incidents.stream().filter(incident -> incident.getComputedStatus() == SlaProjectionStatus.BREACHED).count(),
                incidents.stream().filter(incident -> incident.getComputedStatus() == SlaProjectionStatus.PAUSED).count(),
                incidents.stream().filter(incident -> incident.getComputedStatus() == SlaProjectionStatus.MET).count()
        );
    }

    public List<SlaIncidentResponseDTO> getAllIncidents() {
        return activeIncidents().stream()
                .sorted(Comparator.comparing(IncidentSlaProjection::getLastEventAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .map(this::mapIncident)
                .toList();
    }

    public List<SlaIncidentResponseDTO> searchIncidents(String computedStatus,
                                                        String severity,
                                                        String assignmentGroupName,
                                                        String keyword) {
        String normalizedKeyword = keyword != null ? keyword.trim().toLowerCase(Locale.ROOT) : null;
        return activeIncidents().stream()
                .filter(incident -> computedStatus == null || computedStatus.isBlank()
                        || incident.getComputedStatus().name().equalsIgnoreCase(computedStatus))
                .filter(incident -> severity == null || severity.isBlank()
                        || incident.getSeverity().equalsIgnoreCase(severity))
                .filter(incident -> assignmentGroupName == null || assignmentGroupName.isBlank()
                        || assignmentGroupName.equalsIgnoreCase(incident.getAssignmentGroupName()))
                .filter(incident -> normalizedKeyword == null || normalizedKeyword.isBlank()
                        || containsIgnoreCase(incident.getTitle(), normalizedKeyword)
                        || containsIgnoreCase(incident.getAssignmentGroupName(), normalizedKeyword)
                        || containsIgnoreCase(incident.getAssigneeEmail(), normalizedKeyword))
                .sorted(Comparator.comparing(IncidentSlaProjection::getLastEventAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .map(this::mapIncident)
                .toList();
    }

    public List<SlaIncidentResponseDTO> getAtRiskIncidents() {
        return activeIncidents().stream()
                .filter(incident -> incident.getComputedStatus() == SlaProjectionStatus.AT_RISK)
                .sorted(Comparator.comparing(IncidentSlaProjection::getLastEventAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .map(this::mapIncident)
                .toList();
    }

    public List<SlaIncidentResponseDTO> getBreachedIncidents() {
        return activeIncidents().stream()
                .filter(incident -> incident.getComputedStatus() == SlaProjectionStatus.BREACHED)
                .sorted(Comparator.comparing(IncidentSlaProjection::getLastEventAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .map(this::mapIncident)
                .toList();
    }

    public List<SlaIncidentResponseDTO> getPausedIncidents() {
        return activeIncidents().stream()
                .filter(incident -> incident.getComputedStatus() == SlaProjectionStatus.PAUSED)
                .sorted(Comparator.comparing(IncidentSlaProjection::getLastEventAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .map(this::mapIncident)
                .toList();
    }

    public SlaIncidentResponseDTO getIncident(Long caseId) {
        return repository.findById(caseId)
                .map(this::mapIncident)
                .orElseThrow(() -> new IllegalArgumentException("Incident SLA projection not found"));
    }

    public List<SlaSeveritySummaryDTO> getSeveritySummary() {
        Map<String, List<IncidentSlaProjection>> grouped = activeIncidents().stream()
                .filter(incident -> incident.getSeverity() != null)
                .collect(Collectors.groupingBy(IncidentSlaProjection::getSeverity));

        return grouped.entrySet().stream()
                .map(entry -> {
                    List<IncidentSlaProjection> incidents = entry.getValue();
                    return new SlaSeveritySummaryDTO(
                            entry.getKey(),
                            incidents.size(),
                            incidents.stream().filter(incident -> incident.getComputedStatus() == SlaProjectionStatus.AT_RISK).count(),
                            incidents.stream().filter(incident -> incident.getComputedStatus() == SlaProjectionStatus.BREACHED).count(),
                            incidents.stream().filter(incident -> incident.getComputedStatus() == SlaProjectionStatus.PAUSED).count()
                    );
                })
                .sorted(Comparator.comparing(SlaSeveritySummaryDTO::getSeverity))
                .toList();
    }

    private Integer resolveTargetMinutes(IncidentEventPayloadDTO event) {
        if (event.getSlaTargetMinutes() != null) {
            return event.getSlaTargetMinutes();
        }
        return slaPolicyProjectionService.getActiveBySeverity(event.getSeverity()).getTargetMinutes();
    }

    private LocalDateTime resolveDueAt(IncidentEventPayloadDTO event) {
        if (event.getSlaDueAt() != null) {
            return event.getSlaDueAt();
        }
        if (event.getCreatedAt() == null) {
            return LocalDateTime.now();
        }
        return event.getCreatedAt().plusMinutes(resolveTargetMinutes(event));
    }

    private SlaProjectionStatus calculateStatus(IncidentSlaProjection incident, LocalDateTime now) {
        if (incident.getSlaPausedAt() != null) {
            return SlaProjectionStatus.PAUSED;
        }
        if ("CLOSED".equalsIgnoreCase(incident.getStatus())) {
            LocalDateTime closedAt = incident.getClosedAt() != null ? incident.getClosedAt() : now;
            return closedAt.isAfter(incident.getSlaDueAt()) ? SlaProjectionStatus.BREACHED : SlaProjectionStatus.MET;
        }
        if (!now.isBefore(incident.getSlaDueAt())) {
            return SlaProjectionStatus.BREACHED;
        }

        SlaPolicyProjection policy = slaPolicyProjectionService.getActiveBySeverity(incident.getSeverity());
        long targetMinutes = incident.getSlaTargetMinutes() != null ? incident.getSlaTargetMinutes() : policy.getTargetMinutes();
        long elapsedMinutes = incident.getCreatedAt() != null ? Duration.between(incident.getCreatedAt(), now).toMinutes() : 0;
        double threshold = policy.getWarningThresholdPercent() / 100.0;
        double ratio = targetMinutes == 0 ? 1 : (double) elapsedMinutes / targetMinutes;
        return ratio >= threshold ? SlaProjectionStatus.AT_RISK : SlaProjectionStatus.ON_TRACK;
    }

    private void validateSchema(IncidentEventPayloadDTO event) {
        if (!SUPPORTED_SCHEMA_VERSION.equals(event.getSchemaVersion())) {
            throw new IllegalArgumentException("Unsupported incident event schema version: " + event.getSchemaVersion());
        }
    }

    private boolean containsIgnoreCase(String value, String keyword) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(keyword);
    }

    private SlaIncidentResponseDTO mapIncident(IncidentSlaProjection incident) {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime dueAt = incident.getSlaDueAt();
        Long remainingMinutes = null;
        Long overdueMinutes = null;

        if (dueAt != null) {
            long deltaMinutes = Duration.between(now, dueAt).toMinutes();
            if (deltaMinutes >= 0) {
                remainingMinutes = deltaMinutes;
                overdueMinutes = 0L;
            } else {
                remainingMinutes = 0L;
                overdueMinutes = Math.abs(deltaMinutes);
            }
        }

        int warningThresholdPercent = slaPolicyProjectionService.getActiveBySeverity(incident.getSeverity()).getWarningThresholdPercent();

        return new SlaIncidentResponseDTO(
                incident.getCaseId(),
                incident.getTitle(),
                incident.getSeverity(),
                incident.getStatus(),
                incident.getComputedStatus().name(),
                incident.getSlaTargetMinutes(),
                warningThresholdPercent,
                incident.getSlaDueAt(),
                incident.getSlaPausedAt(),
                incident.getTotalPausedMinutes(),
                incident.getSlaPauseReason(),
                incident.getAssignmentGroupName(),
                incident.getAssigneeId(),
                incident.getAssigneeEmail(),
                incident.getCreatedAt(),
                incident.getClosedAt(),
                incident.getLastEventAt(),
                incident.getLastEventType(),
                remainingMinutes,
                overdueMinutes
        );
    }

    private boolean isStaleEvent(IncidentSlaProjection projection, IncidentEventPayloadDTO event) {
        LocalDateTime occurredAt = resolveOccurredAt(event);
        return projection.getLastEventAt() != null && occurredAt.isBefore(projection.getLastEventAt());
    }

    private LocalDateTime resolveOccurredAt(IncidentEventPayloadDTO event) {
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

    private void persistProcessedEvent(IncidentEventPayloadDTO event, String eventKey) {
        ProcessedIncidentEvent processedEvent = new ProcessedIncidentEvent();
        processedEvent.setCaseId(event.getCaseId());
        processedEvent.setEventType(event.getEventType());
        processedEvent.setEventKey(eventKey);
        processedEvent.setOccurredAt(resolveOccurredAt(event));
        processedEvent.setProcessedAt(LocalDateTime.now());
        processedIncidentEventRepository.save(processedEvent);
    }

    private void persistDeadLetter(String payload, Exception ex) {
        SlaDeadLetterEvent deadLetterEvent = new SlaDeadLetterEvent();
        deadLetterEvent.setPayload(payload);
        deadLetterEvent.setErrorMessage(resolveErrorMessage(ex));
        deadLetterEvent.setRetryCount(0);
        deadLetterEvent.setResolved(false);
        deadLetterEvent.setFailedAt(LocalDateTime.now());
        slaDeadLetterEventRepository.save(deadLetterEvent);
    }

    private String resolveErrorMessage(Exception ex) {
        if (ex.getMessage() != null && !ex.getMessage().isBlank()) {
            return ex.getMessage();
        }
        return ex.getClass().getSimpleName();
    }

    private SlaDeadLetterEventResponseDTO mapDeadLetter(SlaDeadLetterEvent event) {
        return new SlaDeadLetterEventResponseDTO(
                event.getId(),
                event.getErrorMessage(),
                event.getRetryCount(),
                event.isResolved(),
                event.getFailedAt(),
                event.getLastRetriedAt()
        );
    }

    private boolean shouldIgnorePayload(JsonNode root) {
        String eventType = root.path("eventType").asText("");
        return "ESCALATION_TRIGGERED".equalsIgnoreCase(eventType);
    }

    private List<IncidentSlaProjection> activeIncidents() {
        return repository.findAll().stream()
                .filter(incident -> incident.getDeletedAt() == null)
                .toList();
    }
}
