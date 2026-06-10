package com.pranav.reportingservice.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.JsonNode;
import com.pranav.reportingservice.dto.IncidentEventPayloadDTO;
import com.pranav.reportingservice.dto.ReportingIncidentSearchCriteriaDTO;
import com.pranav.reportingservice.dto.ReportingOperationalMetricsDTO;
import com.pranav.reportingservice.dto.ReportingSummaryDTO;
import com.pranav.reportingservice.dto.ReportingDeadLetterEventResponseDTO;
import com.pranav.reportingservice.dto.ReportingTrendPointDTO;
import com.pranav.reportingservice.dto.ReportingTrendSeriesDTO;
import com.pranav.reportingservice.dto.SeveritySummaryDTO;
import com.pranav.reportingservice.dto.TeamIncidentSummaryDTO;
import com.pranav.reportingservice.entity.IncidentProjection;
import com.pranav.reportingservice.entity.ProcessedIncidentEvent;
import com.pranav.reportingservice.entity.ReportingDeadLetterEvent;
import com.pranav.reportingservice.repository.IncidentProjectionRepository;
import com.pranav.reportingservice.repository.ProcessedIncidentEventRepository;
import com.pranav.reportingservice.repository.ReportingDeadLetterEventRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Predicate;

@Service
public class ReportingProjectionService {

    private static final Logger log = LoggerFactory.getLogger(ReportingProjectionService.class);
    private static final String SUPPORTED_SCHEMA_VERSION = "v1";

    private final IncidentProjectionRepository incidentProjectionRepository;
    private final ProcessedIncidentEventRepository processedIncidentEventRepository;
    private final ReportingDeadLetterEventRepository reportingDeadLetterEventRepository;
    private final ObjectMapper objectMapper;

    public ReportingProjectionService(IncidentProjectionRepository incidentProjectionRepository,
                                      ProcessedIncidentEventRepository processedIncidentEventRepository,
                                      ReportingDeadLetterEventRepository reportingDeadLetterEventRepository,
                                      ObjectMapper objectMapper) {
        this.incidentProjectionRepository = incidentProjectionRepository;
        this.processedIncidentEventRepository = processedIncidentEventRepository;
        this.reportingDeadLetterEventRepository = reportingDeadLetterEventRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public void processRawEvent(String payload) {
        processRawEvent(payload, true);
    }

    @Transactional
    public ReportingDeadLetterEventResponseDTO retryDeadLetterEvent(Long id) {
        ReportingDeadLetterEvent deadLetterEvent = reportingDeadLetterEventRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Reporting dead letter event not found"));

        deadLetterEvent.setRetryCount(deadLetterEvent.getRetryCount() + 1);
        deadLetterEvent.setLastRetriedAt(LocalDateTime.now());
        reportingDeadLetterEventRepository.save(deadLetterEvent);

        boolean resolved = processRawEvent(deadLetterEvent.getPayload(), false);
        if (resolved) {
            deadLetterEvent.setResolved(true);
            deadLetterEvent.setErrorMessage("Resolved by manual retry");
            reportingDeadLetterEventRepository.save(deadLetterEvent);
        }

        return mapDeadLetter(deadLetterEvent);
    }

    public List<ReportingDeadLetterEventResponseDTO> getDeadLetterEvents() {
        return reportingDeadLetterEventRepository.findAllByOrderByFailedAtDesc().stream()
                .map(this::mapDeadLetter)
                .toList();
    }

    private boolean processRawEvent(String payload, boolean createDeadLetterOnFailure) {
        try {
            JsonNode root = objectMapper.readTree(payload);
            if (shouldIgnorePayload(root)) {
                log.info("Skipping non-reporting incident event payload with eventType {}", root.path("eventType").asText("UNKNOWN"));
                return true;
            }
            IncidentEventPayloadDTO event = objectMapper.readValue(payload, IncidentEventPayloadDTO.class);
            MDC.put("correlationId", event.getCorrelationId());
            validateSchema(event);
            String eventKey = buildEventKey(event);

            if (processedIncidentEventRepository.existsByEventKey(eventKey)) {
                log.info("Skipping duplicate reporting event {} for case {}", event.getEventType(), event.getCaseId());
                return true;
            }

            IncidentProjection projection = incidentProjectionRepository.findById(event.getCaseId())
                    .orElseGet(IncidentProjection::new);
            if (isStaleEvent(projection, event)) {
                log.info("Skipping stale reporting event {} for case {}", event.getEventType(), event.getCaseId());
                persistProcessedEvent(event, eventKey);
                return true;
            }

            projection.setCaseId(event.getCaseId());
            projection.setTitle(event.getTitle());
            projection.setSeverity(event.getSeverity());
            projection.setStatus(event.getStatus());
            projection.setSlaStatus(event.getSlaStatus());
            projection.setMajorIncident(event.isMajorIncident());
            projection.setAssignmentGroupId(event.getAssignmentGroupId());
            projection.setAssignmentGroupName(event.getAssignmentGroupName());
            projection.setAssigneeId(event.getAssigneeId());
            projection.setAssigneeEmail(event.getAssigneeEmail());
            projection.setCreatedAt(event.getCreatedAt());
            projection.setAcknowledgedAt(event.getAcknowledgedAt());
            projection.setResolvedAt(event.getResolvedAt());
            projection.setClosedAt(event.getClosedAt());
            projection.setDeletedAt(event.getDeletedAt());
            projection.setDeletedBy(event.getDeletedBy());
            projection.setDeletionReason(event.getDeletionReason());
            projection.setLastSchemaVersion(event.getSchemaVersion());
            projection.setLastProducer(event.getProducer());
            projection.setLastEventType(event.getEventType());
            projection.setLastEventAt(event.getOccurredAt());

            incidentProjectionRepository.save(projection);
            persistProcessedEvent(event, eventKey);
            log.info("Updated reporting projection for case {} from event {}", event.getCaseId(), event.getEventType());
            return true;
        } catch (Exception ex) {
            log.error("Failed to process reporting event payload", ex);
            if (createDeadLetterOnFailure) {
                persistDeadLetter(payload, ex);
            }
            return false;
        } finally {
            MDC.remove("correlationId");
        }
    }

    public ReportingSummaryDTO getSummary() {
        List<IncidentProjection> activeIncidents = activeIncidents();
        return new ReportingSummaryDTO(
                activeIncidents.size(),
                activeIncidents.stream().filter(this::isOpen).count(),
                activeIncidents.stream().filter(this::isBreached).count(),
                activeIncidents.stream().filter(incident -> "AT_RISK".equalsIgnoreCase(incident.getSlaStatus())).count(),
                activeIncidents.stream().filter(IncidentProjection::isMajorIncident).count()
        );
    }

    public List<IncidentProjection> getHighSeverityOpenCases() {
        return activeIncidents().stream()
                .filter(this::isOpen)
                .filter(incident -> "CRITICAL".equalsIgnoreCase(incident.getSeverity()) || "HIGH".equalsIgnoreCase(incident.getSeverity()))
                .sorted(Comparator.comparing(IncidentProjection::getLastEventAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
    }

    public List<IncidentProjection> searchIncidents(ReportingIncidentSearchCriteriaDTO criteria) {
        return activeIncidents().stream()
                .filter(matchesStatus(criteria.getStatus()))
                .filter(matchesSeverity(criteria.getSeverity()))
                .filter(matchesSlaStatus(criteria.getSlaStatus()))
                .filter(matchesAssignmentGroup(criteria.getAssignmentGroupName()))
                .filter(matchesAssignee(criteria.getAssigneeId()))
                .filter(matchesMajorIncident(criteria.getMajorIncident()))
                .filter(matchesKeyword(criteria.getKeyword()))
                .sorted(Comparator.comparing(IncidentProjection::getLastEventAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
    }

    public List<TeamIncidentSummaryDTO> getTeamSummaries() {
        Map<String, List<IncidentProjection>> grouped = activeIncidents().stream()
                .collect(java.util.stream.Collectors.groupingBy(projection ->
                        projection.getAssignmentGroupName() != null ? projection.getAssignmentGroupName() : "UNASSIGNED_TEAM"));

        return grouped.entrySet().stream()
                .map(entry -> {
                    List<IncidentProjection> incidents = entry.getValue();
                    return new TeamIncidentSummaryDTO(
                            entry.getKey(),
                            incidents.size(),
                            incidents.stream().filter(this::isOpen).count(),
                            incidents.stream().filter(this::isBreached).count(),
                            incidents.stream().filter(IncidentProjection::isMajorIncident).count()
                    );
                })
                .sorted(Comparator.comparing(TeamIncidentSummaryDTO::getOpenIncidents).reversed()
                        .thenComparing(TeamIncidentSummaryDTO::getAssignmentGroupName))
                .toList();
    }

    public List<SeveritySummaryDTO> getSeveritySummaries() {
        Map<String, List<IncidentProjection>> grouped = activeIncidents().stream()
                .filter(projection -> projection.getSeverity() != null)
                .collect(java.util.stream.Collectors.groupingBy(IncidentProjection::getSeverity));

        return grouped.entrySet().stream()
                .map(entry -> {
                    List<IncidentProjection> incidents = entry.getValue();
                    return new SeveritySummaryDTO(
                            entry.getKey(),
                            incidents.size(),
                            incidents.stream().filter(this::isOpen).count(),
                            incidents.stream().filter(this::isBreached).count()
                    );
                })
                .sorted(Comparator.comparing(SeveritySummaryDTO::getSeverity))
                .toList();
    }

    public ReportingOperationalMetricsDTO getOperationalMetrics() {
        List<IncidentProjection> incidents = activeIncidents();
        long total = incidents.size();
        long closed = incidents.stream().filter(incident -> "CLOSED".equalsIgnoreCase(incident.getStatus())).count();
        long open = total - closed;
        long breached = incidents.stream().filter(this::isBreached).count();
        long major = incidents.stream().filter(IncidentProjection::isMajorIncident).count();
        long highSeverityOpen = incidents.stream()
                .filter(this::isOpen)
                .filter(incident -> "CRITICAL".equalsIgnoreCase(incident.getSeverity()) || "HIGH".equalsIgnoreCase(incident.getSeverity()))
                .count();

        return new ReportingOperationalMetricsDTO(
                total,
                open,
                closed,
                breached,
                major,
                highSeverityOpen,
                averageMinutes(incidents, "acknowledged"),
                averageMinutes(incidents, "resolved"),
                percentage(breached, total),
                percentage(major, total)
        );
    }

    public ReportingTrendSeriesDTO getTrendSeries(int days) {
        int resolvedDays = Math.max(1, Math.min(days, 30));
        List<IncidentProjection> incidents = activeIncidents();
        LocalDate today = LocalDate.now();
        LocalDate startDate = today.minusDays(resolvedDays - 1L);

        List<ReportingTrendPointDTO> points = new ArrayList<>();
        for (int offset = 0; offset < resolvedDays; offset++) {
            LocalDate date = startDate.plusDays(offset);
            long created = incidents.stream()
                    .filter(incident -> sameDate(incident.getCreatedAt(), date))
                    .count();
            long closed = incidents.stream()
                    .filter(incident -> sameDate(resolveClosedAt(incident), date))
                    .count();
            long breached = incidents.stream()
                    .filter(this::isBreached)
                    .filter(incident -> sameDate(incident.getLastEventAt(), date))
                    .count();

            points.add(new ReportingTrendPointDTO(
                    date.toString(),
                    created,
                    closed,
                    breached
            ));
        }

        return new ReportingTrendSeriesDTO(resolvedDays, points);
    }

    private void validateSchema(IncidentEventPayloadDTO event) {
        if (!SUPPORTED_SCHEMA_VERSION.equals(event.getSchemaVersion())) {
            throw new IllegalArgumentException("Unsupported incident event schema version: " + event.getSchemaVersion());
        }
    }

    private Predicate<IncidentProjection> matchesStatus(String status) {
        return projection -> status == null || status.isBlank() || status.equalsIgnoreCase(projection.getStatus());
    }

    private Predicate<IncidentProjection> matchesSeverity(String severity) {
        return projection -> severity == null || severity.isBlank() || severity.equalsIgnoreCase(projection.getSeverity());
    }

    private Predicate<IncidentProjection> matchesSlaStatus(String slaStatus) {
        return projection -> slaStatus == null || slaStatus.isBlank() || slaStatus.equalsIgnoreCase(projection.getSlaStatus());
    }

    private Predicate<IncidentProjection> matchesAssignmentGroup(String assignmentGroupName) {
        return projection -> assignmentGroupName == null || assignmentGroupName.isBlank()
                || assignmentGroupName.equalsIgnoreCase(projection.getAssignmentGroupName());
    }

    private Predicate<IncidentProjection> matchesAssignee(Long assigneeId) {
        return projection -> assigneeId == null || Objects.equals(assigneeId, projection.getAssigneeId());
    }

    private Predicate<IncidentProjection> matchesMajorIncident(Boolean majorIncident) {
        return projection -> majorIncident == null || majorIncident == projection.isMajorIncident();
    }

    private Predicate<IncidentProjection> matchesKeyword(String keyword) {
        String normalizedKeyword = keyword != null ? keyword.trim().toLowerCase(Locale.ROOT) : null;
        return projection -> normalizedKeyword == null
                || normalizedKeyword.isBlank()
                || containsIgnoreCase(projection.getTitle(), normalizedKeyword)
                || containsIgnoreCase(projection.getAssignmentGroupName(), normalizedKeyword)
                || containsIgnoreCase(projection.getAssigneeEmail(), normalizedKeyword)
                || containsIgnoreCase(projection.getLastEventType(), normalizedKeyword);
    }

    private boolean containsIgnoreCase(String value, String keyword) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(keyword);
    }

    private boolean isOpen(IncidentProjection projection) {
        return !"CLOSED".equalsIgnoreCase(projection.getStatus())
                && !"CANCELLED".equalsIgnoreCase(projection.getStatus());
    }

    private boolean isBreached(IncidentProjection projection) {
        return "BREACHED".equalsIgnoreCase(projection.getSlaStatus());
    }

    private boolean sameDate(LocalDateTime timestamp, LocalDate date) {
        return timestamp != null && timestamp.toLocalDate().isEqual(date);
    }

    private LocalDateTime resolveClosedAt(IncidentProjection incident) {
        return incident.getClosedAt() != null ? incident.getClosedAt() : incident.getResolvedAt();
    }

    private Double averageMinutes(List<IncidentProjection> incidents, String metricType) {
        List<Long> values = incidents.stream()
                .map(incident -> durationMinutes(incident, metricType))
                .filter(Objects::nonNull)
                .toList();
        if (values.isEmpty()) {
            return null;
        }
        return values.stream().mapToLong(Long::longValue).average().orElse(0);
    }

    private Long durationMinutes(IncidentProjection incident, String metricType) {
        if (incident.getCreatedAt() == null) {
            return null;
        }
        LocalDateTime end = "acknowledged".equals(metricType)
                ? incident.getAcknowledgedAt()
                : incident.getResolvedAt() != null ? incident.getResolvedAt() : incident.getClosedAt();
        if (end == null || end.isBefore(incident.getCreatedAt())) {
            return null;
        }
        return Duration.between(incident.getCreatedAt(), end).toMinutes();
    }

    private Double percentage(long part, long total) {
        if (total == 0) {
            return 0.0;
        }
        return ((double) part / total) * 100;
    }

    private boolean isStaleEvent(IncidentProjection projection, IncidentEventPayloadDTO event) {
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
        ReportingDeadLetterEvent deadLetterEvent = new ReportingDeadLetterEvent();
        deadLetterEvent.setPayload(payload);
        deadLetterEvent.setErrorMessage(resolveErrorMessage(ex));
        deadLetterEvent.setRetryCount(0);
        deadLetterEvent.setResolved(false);
        deadLetterEvent.setFailedAt(LocalDateTime.now());
        reportingDeadLetterEventRepository.save(deadLetterEvent);
    }

    private String resolveErrorMessage(Exception ex) {
        if (ex.getMessage() != null && !ex.getMessage().isBlank()) {
            return ex.getMessage();
        }
        return ex.getClass().getSimpleName();
    }

    private ReportingDeadLetterEventResponseDTO mapDeadLetter(ReportingDeadLetterEvent event) {
        return new ReportingDeadLetterEventResponseDTO(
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

    private List<IncidentProjection> activeIncidents() {
        return incidentProjectionRepository.findAll().stream()
                .filter(incident -> incident.getDeletedAt() == null)
                .toList();
    }
}
