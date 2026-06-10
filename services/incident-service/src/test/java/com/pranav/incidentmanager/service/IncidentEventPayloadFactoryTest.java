package com.pranav.incidentmanager.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.pranav.incidentmanager.dto.IncidentEventPayloadDTO;
import com.pranav.incidentmanager.entity.Case;
import com.pranav.incidentmanager.entity.CaseSeverity;
import com.pranav.incidentmanager.entity.CaseStatus;
import com.pranav.incidentmanager.entity.Impact;
import com.pranav.incidentmanager.entity.Priority;
import com.pranav.incidentmanager.entity.SlaStatus;
import com.pranav.incidentmanager.entity.Urgency;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;

import java.nio.file.Path;
import java.nio.file.Files;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class IncidentEventPayloadFactoryTest {

    private final IncidentEventPayloadFactory factory = new IncidentEventPayloadFactory();

    @AfterEach
    void tearDown() {
        MDC.clear();
    }

    @Test
    void buildShouldUseIncomingCorrelationIdFromMdc() {
        MDC.put("correlationId", "corr-123");

        IncidentEventPayloadDTO payload = factory.build("CASE_CREATED", baseIncident());

        assertThat(payload.getCorrelationId()).isEqualTo("corr-123");
        assertThat(payload.getProducer()).isEqualTo("incident-service");
        assertThat(payload.getAggregateType()).isEqualTo("CASE");
        assertThat(payload.getEventId()).isNotBlank();
    }

    @Test
    void buildShouldGenerateCorrelationIdWhenMissing() {
        IncidentEventPayloadDTO payload = factory.build("CASE_CREATED", baseIncident());

        assertThat(payload.getCorrelationId()).isNotBlank();
        assertThat(payload.getEventId()).isNotBlank();
        assertThat(payload.getEventType()).isEqualTo("CASE_CREATED");
        assertThat(payload.getCaseId()).isEqualTo(55L);
        assertThat(payload.getSlaDueAt()).isNotNull();
        assertThat(payload.getAckSlaDueAt()).isNotNull();
        assertThat(payload.getAckSlaStatus()).isEqualTo("ON_TRACK");
        assertThat(payload.getImpact()).isEqualTo("HIGH");
        assertThat(payload.getUrgency()).isEqualTo("MEDIUM");
        assertThat(payload.getPriority()).isEqualTo("P2");
    }

    @Test
    void buildShouldIncludeArchiveMetadataWhenCaseIsArchived() {
        Case incident = baseIncident();
        LocalDateTime deletedAt = LocalDateTime.now();
        incident.setDeletedAt(deletedAt);
        incident.setDeletedBy("manager@ims.local");
        incident.setDeletionReason("Retention archive");

        IncidentEventPayloadDTO payload = factory.build("CASE_ARCHIVED", incident);

        assertThat(payload.getEventType()).isEqualTo("CASE_ARCHIVED");
        assertThat(payload.getDeletedAt()).isEqualTo(deletedAt);
        assertThat(payload.getDeletedBy()).isEqualTo("manager@ims.local");
        assertThat(payload.getDeletionReason()).isEqualTo("Retention archive");
    }

    @Test
    void payloadShouldSatisfyRequiredIncidentEventSchemaFields() throws Exception {
        IncidentEventPayloadDTO payload = factory.build("CASE_CREATED", baseIncident());
        ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());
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
        assertThat(payload.getSchemaVersion()).isEqualTo("v1");
        assertThat(payload.getProducer()).isEqualTo("incident-service");
        assertThat(payload.getAggregateType()).isEqualTo("CASE");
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
        throw new IllegalStateException("Unable to locate incident event schema for contract test");
    }

    private Case baseIncident() {
        Case incident = new Case();
        incident.setId(55L);
        incident.setTitle("API latency spike");
        incident.setSeverity(CaseSeverity.HIGH);
        incident.setImpact(Impact.HIGH);
        incident.setUrgency(Urgency.MEDIUM);
        incident.setPriority(Priority.P2);
        incident.setStatus(CaseStatus.OPEN);
        incident.setSlaStatus(SlaStatus.ON_TRACK);
        incident.setSlaTargetMinutes(240);
        incident.setSlaDueAt(LocalDateTime.now().plusHours(4));
        incident.setAckSlaDueAt(LocalDateTime.now().plusMinutes(30));
        incident.setAckSlaStatus(SlaStatus.ON_TRACK);
        incident.setTotalPausedMinutes(0L);
        incident.setMajorIncident(true);
        incident.setAssignmentGroupId(2L);
        incident.setAssignmentGroupName("Platform");
        incident.setCreatedAt(LocalDateTime.now().minusMinutes(20));
        return incident;
    }
}
