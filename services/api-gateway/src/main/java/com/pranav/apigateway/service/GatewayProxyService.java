package com.pranav.apigateway.service;

import com.pranav.apigateway.exception.DownstreamServiceException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.util.UriComponentsBuilder;

@Service
public class GatewayProxyService {

    private final RestClient restClient;
    private final String incidentServiceBaseUrl;
    private final String identityBaseUrl;
    private final String reportingBaseUrl;
    private final String notificationBaseUrl;
    private final String slaBaseUrl;
    private final GatewayCircuitBreaker circuitBreaker;
    private final GatewayMetricsService gatewayMetricsService;

    public GatewayProxyService(RestClient restClient,
                               @Value("${gateway.services.incident-service-base-url}") String incidentServiceBaseUrl,
                               @Value("${gateway.services.identity-base-url}") String identityBaseUrl,
                               @Value("${gateway.services.reporting-base-url}") String reportingBaseUrl,
                               @Value("${gateway.services.notification-base-url}") String notificationBaseUrl,
                               @Value("${gateway.services.sla-base-url}") String slaBaseUrl,
                               GatewayCircuitBreaker circuitBreaker,
                               GatewayMetricsService gatewayMetricsService) {
        this.restClient = restClient;
        this.incidentServiceBaseUrl = incidentServiceBaseUrl;
        this.identityBaseUrl = identityBaseUrl;
        this.reportingBaseUrl = reportingBaseUrl;
        this.notificationBaseUrl = notificationBaseUrl;
        this.slaBaseUrl = slaBaseUrl;
        this.circuitBreaker = circuitBreaker;
        this.gatewayMetricsService = gatewayMetricsService;
    }

    public ResponseEntity<String> getReportingSummary() {
        return get("reporting-service", reportingBaseUrl + "/reporting/summary");
    }

    public ResponseEntity<String> login(Object request) {
        return post("identity-service", identityBaseUrl + "/auth/login", request);
    }

    public ResponseEntity<String> createUser(String roleName, Object request) {
        return post("identity-service", identityBaseUrl + "/users/" + roleName, request);
    }

    public ResponseEntity<String> getRoles() {
        return get("identity-service", identityBaseUrl + "/roles");
    }

    public ResponseEntity<String> createRole(Object request) {
        return post("identity-service", identityBaseUrl + "/roles", request);
    }

    public ResponseEntity<String> getTeams() {
        return get("identity-service", identityBaseUrl + "/teams");
    }

    public ResponseEntity<String> getTeam(Long id) {
        return get("identity-service", identityBaseUrl + "/teams/" + id);
    }

    public ResponseEntity<String> createTeam(Object request) {
        return post("identity-service", identityBaseUrl + "/teams", request);
    }

    public ResponseEntity<String> getReportingOperationalMetrics() {
        return get("reporting-service", reportingBaseUrl + "/reporting/analytics/operational");
    }

    public ResponseEntity<String> getReportingTrendSeries(Integer days) {
        String uri = UriComponentsBuilder.fromUriString(reportingBaseUrl + "/reporting/analytics/trends")
                .queryParam("days", days == null ? 7 : days)
                .toUriString();
        return get("reporting-service", uri);
    }

    public ResponseEntity<String> getReportingHighSeverity() {
        return get("reporting-service", reportingBaseUrl + "/reporting/high-severity");
    }

    public ResponseEntity<String> searchReportingIncidents(String status,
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
        return get("reporting-service", uri);
    }

    public ResponseEntity<String> getReportingTeamSummary() {
        return get("reporting-service", reportingBaseUrl + "/reporting/teams/summary");
    }

    public ResponseEntity<String> getReportingSeveritySummary() {
        return get("reporting-service", reportingBaseUrl + "/reporting/severity/summary");
    }

    public ResponseEntity<String> getReportingDeadLetterEvents() {
        return get("reporting-service", reportingBaseUrl + "/reporting/dead-letter");
    }

    public ResponseEntity<String> retryReportingDeadLetterEvent(Long id) {
        return post("reporting-service", reportingBaseUrl + "/reporting/dead-letter/" + id + "/retry", null);
    }

    public ResponseEntity<String> getNotifications(String status) {
        String uri = UriComponentsBuilder.fromUriString(notificationBaseUrl + "/notifications")
                .queryParamIfPresent("status", optional(status))
                .toUriString();
        return get("notification-service", uri);
    }

    public ResponseEntity<String> getNotificationSummary() {
        return get("notification-service", notificationBaseUrl + "/notifications/summary");
    }

    public ResponseEntity<String> getCaseNotifications(Long caseId) {
        return get("notification-service", notificationBaseUrl + "/notifications/cases/" + caseId);
    }

    public ResponseEntity<String> retryNotification(Long id) {
        return post("notification-service", notificationBaseUrl + "/notifications/" + id + "/retry", null);
    }

    public ResponseEntity<String> getSlaSummary() {
        return get("sla-service", slaBaseUrl + "/sla/summary");
    }

    public ResponseEntity<String> getSlaIncidents(String computedStatus,
                                                  String severity,
                                                  String assignmentGroupName,
                                                  String keyword) {
        String uri = UriComponentsBuilder.fromUriString(slaBaseUrl + "/sla/incidents")
                .queryParamIfPresent("computedStatus", optional(computedStatus))
                .queryParamIfPresent("severity", optional(severity))
                .queryParamIfPresent("assignmentGroupName", optional(assignmentGroupName))
                .queryParamIfPresent("keyword", optional(keyword))
                .toUriString();
        return get("sla-service", uri);
    }

    public ResponseEntity<String> getSlaIncident(Long caseId) {
        return get("sla-service", slaBaseUrl + "/sla/incidents/" + caseId);
    }

    public ResponseEntity<String> getAtRiskSlaIncidents() {
        return get("sla-service", slaBaseUrl + "/sla/incidents/at-risk");
    }

    public ResponseEntity<String> getPausedSlaIncidents() {
        return get("sla-service", slaBaseUrl + "/sla/incidents/paused");
    }

    public ResponseEntity<String> getBreachedSlaIncidents() {
        return get("sla-service", slaBaseUrl + "/sla/incidents/breached");
    }

    public ResponseEntity<String> getSlaSeveritySummary() {
        return get("sla-service", slaBaseUrl + "/sla/severity-summary");
    }

    public ResponseEntity<String> getSlaPolicies() {
        return get("sla-service", slaBaseUrl + "/sla/policies");
    }

    public ResponseEntity<String> upsertSlaPolicy(Object request) {
        return post("sla-service", slaBaseUrl + "/sla/policies", request);
    }

    public ResponseEntity<String> getSlaDeadLetterEvents() {
        return get("sla-service", slaBaseUrl + "/sla/dead-letter");
    }

    public ResponseEntity<String> retrySlaDeadLetterEvent(Long id) {
        return post("sla-service", slaBaseUrl + "/sla/dead-letter/" + id + "/retry", null);
    }

    public ResponseEntity<String> searchIncidents(String status,
                                                  String severity,
                                                  String slaStatus,
                                                  Long teamId,
                                                  Long assigneeId,
                                                  Boolean majorIncident,
                                                  String keyword) {
        String uri = UriComponentsBuilder.fromUriString(incidentServiceBaseUrl + "/cases/search")
                .queryParamIfPresent("status", optional(status))
                .queryParamIfPresent("severity", optional(severity))
                .queryParamIfPresent("slaStatus", optional(slaStatus))
                .queryParamIfPresent("teamId", optional(teamId))
                .queryParamIfPresent("assigneeId", optional(assigneeId))
                .queryParamIfPresent("majorIncident", optional(majorIncident))
                .queryParamIfPresent("keyword", optional(keyword))
                .toUriString();
        return get("incident-service", uri);
    }

    public ResponseEntity<String> createIncident(Object request) {
        return post("incident-service", incidentServiceBaseUrl + "/cases", request);
    }

    public ResponseEntity<String> getIncident(Long caseId) {
        return get("incident-service", incidentServiceBaseUrl + "/cases/" + caseId);
    }

    public ResponseEntity<String> listIncidents(Integer page, Integer size, String sortBy) {
        String uri = UriComponentsBuilder.fromUriString(incidentServiceBaseUrl + "/cases")
                .queryParam("page", page == null ? 0 : page)
                .queryParam("size", size == null ? 20 : size)
                .queryParam("sortBy", sortBy == null || sortBy.isBlank() ? "id" : sortBy)
                .toUriString();
        return get("incident-service", uri);
    }

    private ResponseEntity<String> get(String downstreamName, String uri) {
        long startNanos = System.nanoTime();
        try {
            ResponseEntity<String> response = circuitBreaker.execute(downstreamName, () -> doGet(uri));
            gatewayMetricsService.recordSuccess(downstreamName, "GET", System.nanoTime() - startNanos);
            return response;
        } catch (RuntimeException ex) {
            gatewayMetricsService.recordFailure(downstreamName, "GET", ex.getClass().getSimpleName(), System.nanoTime() - startNanos);
            throw ex;
        }
    }

    private ResponseEntity<String> doGet(String uri) {
        try {
            String body = restClient.get()
                    .uri(uri)
                    .retrieve()
                    .body(String.class);
            return jsonResponse(body);
        } catch (RestClientResponseException ex) {
            throw new DownstreamServiceException(
                    "Downstream service returned an error",
                    ex.getStatusCode().toString(),
                    ex
            );
        } catch (RestClientException ex) {
            throw new DownstreamServiceException("Downstream service is unavailable or timed out", null, ex);
        }
    }

    private ResponseEntity<String> post(String downstreamName, String uri, Object request) {
        long startNanos = System.nanoTime();
        try {
            ResponseEntity<String> response = circuitBreaker.execute(downstreamName, () -> doPost(uri, request));
            gatewayMetricsService.recordSuccess(downstreamName, "POST", System.nanoTime() - startNanos);
            return response;
        } catch (RuntimeException ex) {
            gatewayMetricsService.recordFailure(downstreamName, "POST", ex.getClass().getSimpleName(), System.nanoTime() - startNanos);
            throw ex;
        }
    }

    private ResponseEntity<String> doPost(String uri, Object request) {
        try {
            RestClient.RequestBodySpec spec = restClient.post()
                    .uri(uri)
                    .contentType(MediaType.APPLICATION_JSON);
            String body = request == null
                    ? spec.retrieve().body(String.class)
                    : spec.body(request).retrieve().body(String.class);
            return jsonResponse(body);
        } catch (RestClientResponseException ex) {
            throw new DownstreamServiceException(
                    "Downstream service returned an error",
                    ex.getStatusCode().toString(),
                    ex
            );
        } catch (RestClientException ex) {
            throw new DownstreamServiceException("Downstream service is unavailable or timed out", null, ex);
        }
    }

    private ResponseEntity<String> jsonResponse(String body) {
        String responseBody = body == null || body.isBlank() ? "{}" : body;
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_JSON)
                .body(responseBody);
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
