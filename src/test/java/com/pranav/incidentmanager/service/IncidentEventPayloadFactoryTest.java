package com.pranav.incidentmanager.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.pranav.incidentmanager.dto.IncidentEventPayloadDTO;
import com.pranav.incidentmanager.entity.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;

import java.nio.file.Path;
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
        assertThat(payload.getProducer()).isEqualTo("incident-manager");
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
    }

    @Test
    void payloadShouldSatisfyRequiredIncidentEventSchemaFields() throws Exception {
        IncidentEventPayloadDTO payload = factory.build("CASE_CREATED", baseIncident());
        ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());
        JsonNode schema = objectMapper.readTree(Path.of("contracts/incident-events/v1/incident-event.schema.json").toFile());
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
        assertThat(payload.getProducer()).isEqualTo("incident-manager");
        assertThat(payload.getAggregateType()).isEqualTo("CASE");
    }

    private Case baseIncident() {
        Team team = new Team();
        team.setId(2L);
        team.setName("Platform");

        Case incident = new Case();
        incident.setId(55L);
        incident.setTitle("API latency spike");
        incident.setSeverity(CaseSeverity.HIGH);
        incident.setStatus(CaseStatus.OPEN);
        incident.setSlaStatus(SlaStatus.ON_TRACK);
        incident.setSlaTargetMinutes(240);
        incident.setSlaDueAt(LocalDateTime.now().plusHours(4));
        incident.setTotalPausedMinutes(0L);
        incident.setMajorIncident(true);
        incident.setAssignmentGroup(team);
        incident.setCreatedAt(LocalDateTime.now().minusMinutes(20));
        return incident;
    }
}
