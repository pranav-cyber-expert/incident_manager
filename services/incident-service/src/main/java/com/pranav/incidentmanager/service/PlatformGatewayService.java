package com.pranav.incidentmanager.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pranav.incidentmanager.dto.SlaPolicyRequestDTO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

@Service
public class PlatformGatewayService {

    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final String reportingBaseUrl;
    private final String notificationBaseUrl;
    private final String slaBaseUrl;

    public PlatformGatewayService(RestClient restClient,
                                  ObjectMapper objectMapper,
                                  @Value("${ims.services.reporting.base-url}") String reportingBaseUrl,
                                  @Value("${ims.services.notification.base-url}") String notificationBaseUrl,
                                  @Value("${ims.services.sla.base-url}") String slaBaseUrl) {
        this.restClient = restClient;
        this.objectMapper = objectMapper;
        this.reportingBaseUrl = reportingBaseUrl;
        this.notificationBaseUrl = notificationBaseUrl;
        this.slaBaseUrl = slaBaseUrl;
    }

    public Object getReportingSummary() {
        return get(reportingBaseUrl + "/reporting/summary");
    }

    public Object getReportingOperationalMetrics() {
        return get(reportingBaseUrl + "/reporting/analytics/operational");
    }

    public Object getReportingHighSeverity() {
        return get(reportingBaseUrl + "/reporting/high-severity");
    }

    public Object searchReportingIncidents(String status,
                                           String severity,
                                           String slaStatus,
                                           String assignmentGroupName,
                                           Long assigneeId,
                                           Boolean majorIncident,
                                           String keyword) {
        String uri = UriComponentsBuilder.fromUriString(reportingBaseUrl + "/reporting/incidents")
                .queryParamIfPresent("status", optional(status))
                .queryParamIfPresent("severity", optional(severity))
                .queryParamIfPresent("slaStatus", optional(slaStatus))
                .queryParamIfPresent("assignmentGroupName", optional(assignmentGroupName))
                .queryParamIfPresent("assigneeId", optional(assigneeId))
                .queryParamIfPresent("majorIncident", optional(majorIncident))
                .queryParamIfPresent("keyword", optional(keyword))
                .toUriString();
        String body = restClient.get()
                .uri(uri)
                .retrieve()
                .body(String.class);
        return parseJson(body);
    }

    public Object getReportingTeamSummary() {
        return get(reportingBaseUrl + "/reporting/teams/summary");
    }

    public Object getReportingSeveritySummary() {
        return get(reportingBaseUrl + "/reporting/severity/summary");
    }

    public Object getNotifications(String status) {
        if (status == null || status.isBlank()) {
            return get(notificationBaseUrl + "/notifications");
        }
        String uri = UriComponentsBuilder.fromUriString(notificationBaseUrl + "/notifications")
                .queryParam("status", status)
                .toUriString();
        String body = restClient.get()
                .uri(uri)
                .retrieve()
                .body(String.class);
        return parseJson(body);
    }

    public Object getNotificationSummary() {
        return get(notificationBaseUrl + "/notifications/summary");
    }

    public Object getCaseNotifications(Long caseId) {
        return get(notificationBaseUrl + "/notifications/cases/" + caseId);
    }

    public Object retryNotification(Long id) {
        String body = restClient.post()
                .uri(notificationBaseUrl + "/notifications/" + id + "/retry")
                .contentType(MediaType.APPLICATION_JSON)
                .retrieve()
                .body(String.class);
        return parseJson(body);
    }

    public Object getSlaSummary() {
        return get(slaBaseUrl + "/sla/summary");
    }

    public Object getSlaIncidents(String computedStatus,
                                  String severity,
                                  String assignmentGroupName,
                                  String keyword) {
        String uri = UriComponentsBuilder.fromUriString(slaBaseUrl + "/sla/incidents")
                .queryParamIfPresent("computedStatus", optional(computedStatus))
                .queryParamIfPresent("severity", optional(severity))
                .queryParamIfPresent("assignmentGroupName", optional(assignmentGroupName))
                .queryParamIfPresent("keyword", optional(keyword))
                .toUriString();
        return parseJson(restClient.get().uri(uri).retrieve().body(String.class));
    }

    public Object getAtRiskSlaIncidents() {
        return get(slaBaseUrl + "/sla/incidents/at-risk");
    }

    public Object getPausedSlaIncidents() {
        return get(slaBaseUrl + "/sla/incidents/paused");
    }

    public Object getBreachedSlaIncidents() {
        return get(slaBaseUrl + "/sla/incidents/breached");
    }

    public Object getSlaIncident(Long caseId) {
        return get(slaBaseUrl + "/sla/incidents/" + caseId);
    }

    public Object getSlaSeveritySummary() {
        return get(slaBaseUrl + "/sla/severity-summary");
    }

    public Object getSlaPolicies() {
        return get(slaBaseUrl + "/sla/policies");
    }

    public Object upsertSlaPolicy(SlaPolicyRequestDTO dto) {
        try {
            String body = restClient.post()
                    .uri(slaBaseUrl + "/sla/policies")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(dto)
                    .retrieve()
                    .body(String.class);
            return parseJson(body);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to upsert SLA policy in downstream SLA service", ex);
        }
    }

    private Object get(String uri) {
        String body = restClient.get()
                .uri(uri)
                .retrieve()
                .body(String.class);
        return parseJson(body);
    }

    private Object parseJson(String body) {
        try {
            return body == null || body.isBlank() ? objectMapper.createObjectNode() : objectMapper.readTree(body);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to parse downstream service response", ex);
        }
    }

    private java.util.Optional<String> optional(String value) {
        return value == null || value.isBlank() ? java.util.Optional.empty() : java.util.Optional.of(value);
    }

    private java.util.Optional<Long> optional(Long value) {
        return value == null ? java.util.Optional.empty() : java.util.Optional.of(value);
    }

    private java.util.Optional<Boolean> optional(Boolean value) {
        return value == null ? java.util.Optional.empty() : java.util.Optional.of(value);
    }
}
