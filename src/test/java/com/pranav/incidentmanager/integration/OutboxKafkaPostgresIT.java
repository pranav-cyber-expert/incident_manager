package com.pranav.incidentmanager.integration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pranav.incidentmanager.dto.IncidentEventPayloadDTO;
import com.pranav.incidentmanager.entity.OutboxAggregateType;
import com.pranav.incidentmanager.entity.OutboxEvent;
import com.pranav.incidentmanager.entity.OutboxEventStatus;
import com.pranav.incidentmanager.repository.OutboxEventRepository;
import com.pranav.incidentmanager.service.KafkaOutboxPublisher;
import com.pranav.incidentmanager.service.OutboxEventService;
import org.apache.kafka.clients.admin.AdminClient;
import org.apache.kafka.clients.admin.AdminClientConfig;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.KafkaContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
        "ims.kafka.topics.incident-events=incident-events-it",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.jpa.show-sql=false"
})
@Testcontainers(disabledWithoutDocker = true)
class OutboxKafkaPostgresIT {

    private static final String TOPIC = "incident-events-it";

    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:17-alpine")
            .withDatabaseName("incident_it")
            .withUsername("it_user")
            .withPassword("it_password");

    @Container
    static final KafkaContainer KAFKA = new KafkaContainer(
            DockerImageName.parse("confluentinc/cp-kafka:7.6.1")
    );

    @Autowired
    private OutboxEventService outboxEventService;

    @Autowired
    private OutboxEventRepository outboxEventRepository;

    @Autowired
    private KafkaOutboxPublisher kafkaOutboxPublisher;

    @Autowired
    private ObjectMapper objectMapper;

    @DynamicPropertySource
    static void configureContainers(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("spring.kafka.bootstrap-servers", KAFKA::getBootstrapServers);
    }

    @BeforeEach
    void setUp() throws Exception {
        outboxEventRepository.deleteAll();
        createTopicIfMissing();
    }

    @Test
    void shouldPersistOutboxPublishToKafkaAndMarkEventPublished() throws Exception {
        IncidentEventPayloadDTO payload = buildPayload(8801L);
        outboxEventService.createEvent(
                OutboxAggregateType.CASE,
                payload.getCaseId(),
                payload.getEventType(),
                objectMapper.writeValueAsString(payload)
        );

        kafkaOutboxPublisher.publishPendingEvents();

        List<OutboxEvent> events = outboxEventRepository.findAll();
        assertThat(events).hasSize(1);
        assertThat(events.get(0).getStatus()).isEqualTo(OutboxEventStatus.PUBLISHED);
        assertThat(events.get(0).getPublishedAt()).isNotNull();

        String consumedPayload = consumeSingleMessage();
        assertThat(consumedPayload).contains("\"eventId\":\"" + payload.getEventId() + "\"");
        assertThat(consumedPayload).contains("\"caseId\":8801");
    }

    private IncidentEventPayloadDTO buildPayload(Long caseId) {
        IncidentEventPayloadDTO payload = new IncidentEventPayloadDTO();
        payload.setSchemaVersion("v1");
        payload.setProducer("incident-manager");
        payload.setEventId(UUID.randomUUID().toString());
        payload.setCorrelationId(UUID.randomUUID().toString());
        payload.setAggregateType("CASE");
        payload.setEventType("CASE_CREATED");
        payload.setCaseId(caseId);
        payload.setTitle("Integration test incident");
        payload.setSeverity("HIGH");
        payload.setStatus("OPEN");
        payload.setSlaStatus("ON_TRACK");
        payload.setSlaTargetMinutes(240);
        payload.setSlaDueAt(LocalDateTime.now().plusHours(4));
        payload.setMajorIncident(false);
        payload.setAssignmentGroupId(1L);
        payload.setAssignmentGroupName("Platform");
        payload.setCreatedAt(LocalDateTime.now().minusMinutes(5));
        payload.setOccurredAt(LocalDateTime.now());
        return payload;
    }

    private void createTopicIfMissing() throws Exception {
        try (AdminClient adminClient = AdminClient.create(Map.of(
                AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG,
                KAFKA.getBootstrapServers()
        ))) {
            adminClient.createTopics(List.of(new NewTopic(TOPIC, 1, (short) 1))).all().get();
        } catch (Exception ignored) {
            // Topic may already exist when tests are rerun inside the same container lifecycle.
        }
    }

    private String consumeSingleMessage() {
        Properties properties = new Properties();
        properties.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, KAFKA.getBootstrapServers());
        properties.put(ConsumerConfig.GROUP_ID_CONFIG, "incident-it-" + UUID.randomUUID());
        properties.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        properties.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());
        properties.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class.getName());

        try (KafkaConsumer<String, String> consumer = new KafkaConsumer<>(properties)) {
            consumer.subscribe(List.of(TOPIC));
            long deadline = System.currentTimeMillis() + 10000;
            while (System.currentTimeMillis() < deadline) {
                var records = consumer.poll(Duration.ofMillis(500));
                if (!records.isEmpty()) {
                    return records.iterator().next().value();
                }
            }
        }
        throw new AssertionError("Expected one Kafka message on topic " + TOPIC);
    }
}
