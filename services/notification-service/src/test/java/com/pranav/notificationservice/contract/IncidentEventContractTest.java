package com.pranav.notificationservice.contract;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.pranav.notificationservice.dto.IncidentEventPayloadDTO;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class IncidentEventContractTest {

    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());

    @Test
    void incidentEventPayloadShouldSatisfySharedSchema() throws Exception {
        IncidentEventPayloadDTO payload = samplePayload();
        JsonNode schema = objectMapper.readTree(resolveSchemaPath().toFile());
        JsonNode payloadJson = objectMapper.valueToTree(payload);

        List<String> missingFields = new ArrayList<>();
        for (JsonNode requiredField : schema.get("required")) {
            String fieldName = requiredField.asText();
            if (!payloadJson.has(fieldName) || payloadJson.get(fieldName).isNull()) {
                missingFields.add(fieldName);
            }
        }

        assertThat(missingFields).isEmpty();
        assertThat(payloadJson.path("schemaVersion").asText()).isEqualTo("v1");
        assertThat(payloadJson.path("aggregateType").asText()).isEqualTo("CASE");
    }

    @Test
    void incidentEventPayloadShouldDeserializeFromSharedContractShape() throws Exception {
        IncidentEventPayloadDTO payload = objectMapper.readValue(objectMapper.writeValueAsString(samplePayload()), IncidentEventPayloadDTO.class);

        assertThat(payload.getSchemaVersion()).isEqualTo("v1");
        assertThat(payload.getProducer()).isEqualTo("incident-service");
        assertThat(payload.getCaseId()).isEqualTo(101L);
        assertThat(payload.getAssigneeEmail()).isEqualTo("operator@ims.local");
        assertThat(payload.getAckSlaStatus()).isEqualTo("MET");
        assertThat(payload.getOccurredAt()).isNotNull();
    }

    private IncidentEventPayloadDTO samplePayload() {
        IncidentEventPayloadDTO payload = new IncidentEventPayloadDTO();
        payload.setSchemaVersion("v1");
        payload.setProducer("incident-service");
        payload.setEventId("evt-101");
        payload.setCorrelationId("corr-101");
        payload.setAggregateType("CASE");
        payload.setEventType("CASE_CREATED");
        payload.setCaseId(101L);
        payload.setTitle("Payment API latency");
        payload.setSeverity("HIGH");
        payload.setImpact("HIGH");
        payload.setUrgency("MEDIUM");
        payload.setPriority("P2");
        payload.setStatus("RESOLVED");
        payload.setSlaStatus("ON_TRACK");
        payload.setAckSlaDueAt(LocalDateTime.of(2026, 4, 22, 14, 30));
        payload.setAckSlaStatus("MET");
        payload.setSlaTargetMinutes(240);
        payload.setSlaDueAt(LocalDateTime.of(2026, 4, 22, 18, 0));
        payload.setSlaPausedAt(null);
        payload.setTotalPausedMinutes(0L);
        payload.setSlaPauseReason(null);
        payload.setMajorIncident(true);
        payload.setAssignmentGroupId(7L);
        payload.setAssignmentGroupName("Service Desk");
        payload.setAssigneeId(19L);
        payload.setAssigneeEmail("operator@ims.local");
        payload.setCreatedAt(LocalDateTime.of(2026, 4, 22, 14, 0));
        payload.setAcknowledgedAt(null);
        payload.setResolvedAt(LocalDateTime.of(2026, 4, 22, 15, 30));
        payload.setClosedAt(null);
        payload.setOccurredAt(LocalDateTime.of(2026, 4, 22, 13, 58));
        return payload;
    }

    private Path resolveSchemaPath() {
        Path repoRootPath = Path.of("contracts", "incident-events", "v1", "incident-event.schema.json");
        if (Files.exists(repoRootPath)) {
            return repoRootPath;
        }
        Path modulePath = Path.of("..", "..", "contracts", "incident-events", "v1", "incident-event.schema.json");
        if (Files.exists(modulePath)) {
            return modulePath.normalize();
        }
        throw new IllegalStateException("Unable to locate incident event schema for notification-service contract test");
    }
}
