package com.pranav.notificationservice.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.pranav.notificationservice.delivery.NotificationDeliveryRouter;
import com.pranav.notificationservice.dto.IncidentEventPayloadDTO;
import com.pranav.notificationservice.dto.SlaStatusChangedEventDTO;
import com.pranav.notificationservice.entity.NotificationChannel;
import com.pranav.notificationservice.entity.NotificationRecord;
import com.pranav.notificationservice.repository.InboundIncidentEventRepository;
import com.pranav.notificationservice.repository.NotificationRecordRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationProjectionServiceTest {

    @Mock
    private InboundIncidentEventRepository inboundIncidentEventRepository;

    @Mock
    private NotificationRecordRepository notificationRecordRepository;

    @Mock
    private NotificationDeliveryRouter notificationDeliveryRouter;

    private NotificationProjectionService service;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());
        service = new NotificationProjectionService(
                inboundIncidentEventRepository,
                notificationRecordRepository,
                notificationDeliveryRouter,
                objectMapper
        );
    }

    @Test
    void shouldSkipDuplicateEvent() throws Exception {
        IncidentEventPayloadDTO event = buildEvent(LocalDateTime.now());
        String payload = objectMapper.writeValueAsString(event);

        when(inboundIncidentEventRepository.existsByEventKey(any())).thenReturn(true);

        service.processRawEvent(payload);

        verify(inboundIncidentEventRepository, never()).save(any());
        verify(notificationRecordRepository, never()).save(any());
    }

    @Test
    void shouldSkipStaleEvent() throws Exception {
        LocalDateTime now = LocalDateTime.now();
        IncidentEventPayloadDTO event = buildEvent(now.minusMinutes(10));
        String payload = objectMapper.writeValueAsString(event);

        com.pranav.notificationservice.entity.InboundIncidentEvent latestEvent =
                new com.pranav.notificationservice.entity.InboundIncidentEvent();
        latestEvent.setOccurredAt(now);

        when(inboundIncidentEventRepository.existsByEventKey(any())).thenReturn(false);
        when(inboundIncidentEventRepository.findTopByCaseIdOrderByOccurredAtDesc(101L))
                .thenReturn(Optional.of(latestEvent));

        service.processRawEvent(payload);

        verify(inboundIncidentEventRepository, never()).save(any());
        verify(notificationRecordRepository, never()).save(any());
    }

    @Test
    void shouldCreateEmailNotificationForSlaBreachEvent() throws Exception {
        SlaStatusChangedEventDTO event = buildSlaEvent(LocalDateTime.now(), "SLA_BREACHED", "AT_RISK", "BREACHED");
        String payload = objectMapper.writeValueAsString(event);

        when(inboundIncidentEventRepository.existsByEventKey(any())).thenReturn(false);
        when(inboundIncidentEventRepository.findTopByCaseIdAndProducerOrderByOccurredAtDesc(101L, "sla-service"))
                .thenReturn(Optional.empty());

        service.processRawSlaEvent(payload);

        verify(inboundIncidentEventRepository).save(any());
        verify(notificationRecordRepository).save(argThat(record ->
                record instanceof NotificationRecord
                        && ((NotificationRecord) record).getChannel() == NotificationChannel.EMAIL
                        && "INCIDENT_MANAGER".equals(((NotificationRecord) record).getRecipient())
                        && "SLA_BREACHED".equals(((NotificationRecord) record).getEventType())
        ));
    }

    @Test
    void shouldCreateTeamManagerNotificationForHighAtRiskSlaEvent() throws Exception {
        SlaStatusChangedEventDTO event = buildSlaEvent(LocalDateTime.now(), "SLA_AT_RISK", "ON_TRACK", "AT_RISK");
        String payload = objectMapper.writeValueAsString(event);

        when(inboundIncidentEventRepository.existsByEventKey(any())).thenReturn(false);
        when(inboundIncidentEventRepository.findTopByCaseIdAndProducerOrderByOccurredAtDesc(101L, "sla-service"))
                .thenReturn(Optional.empty());

        service.processRawSlaEvent(payload);

        verify(notificationRecordRepository).save(argThat(record ->
                record instanceof NotificationRecord
                        && ((NotificationRecord) record).getChannel() == NotificationChannel.IN_APP
                        && "TEAM_MANAGER".equals(((NotificationRecord) record).getRecipient())
                        && "SLA_AT_RISK".equals(((NotificationRecord) record).getEventType())
        ));
    }

    @Test
    void shouldIgnoreEscalationTriggeredPayload() {
        service.processRawEvent("{\"eventType\":\"ESCALATION_TRIGGERED\",\"caseId\":707,\"triggerType\":\"SLA_BREACHED\",\"recipient\":\"INCIDENT_MANAGER\"}");

        verify(inboundIncidentEventRepository, never()).save(any());
        verify(notificationRecordRepository, never()).save(any());
    }

    @Test
    void shouldMarkNotificationSentWhenDeliverySucceeds() {
        NotificationRecord record = new NotificationRecord();
        record.setCaseId(101L);
        record.setDeliveryStatus(com.pranav.notificationservice.entity.NotificationDeliveryStatus.PENDING);
        record.setNextAttemptAt(LocalDateTime.now().minusSeconds(1));

        when(notificationRecordRepository.findByDeliveryStatusInAndNextAttemptAtLessThanEqual(any(), any()))
                .thenReturn(List.of(record));

        service.processPendingNotifications();

        verify(notificationDeliveryRouter).deliver(record);
        verify(notificationRecordRepository).save(argThat(saved ->
                saved.getDeliveryStatus() == com.pranav.notificationservice.entity.NotificationDeliveryStatus.SENT
                        && saved.getDeliveredAt() != null
                        && saved.getNextAttemptAt() == null
        ));
    }

    @Test
    void shouldMoveNotificationToRetryWhenDeliveryFails() {
        NotificationRecord record = new NotificationRecord();
        record.setCaseId(102L);
        record.setDeliveryStatus(com.pranav.notificationservice.entity.NotificationDeliveryStatus.PENDING);
        record.setRetryCount(0);
        record.setNextAttemptAt(LocalDateTime.now().minusSeconds(1));

        when(notificationRecordRepository.findByDeliveryStatusInAndNextAttemptAtLessThanEqual(any(), any()))
                .thenReturn(List.of(record));
        org.mockito.Mockito.doThrow(new IllegalStateException("provider timeout"))
                .when(notificationDeliveryRouter).deliver(record);

        service.processPendingNotifications();

        verify(notificationRecordRepository).save(argThat(saved ->
                saved.getDeliveryStatus() == com.pranav.notificationservice.entity.NotificationDeliveryStatus.RETRY
                        && saved.getRetryCount() == 1
                        && saved.getNextAttemptAt() != null
                        && "provider timeout".equals(saved.getLastError())
        ));
    }

    @Test
    void shouldMoveNotificationToDeadLetterAfterMaxRetries() {
        NotificationRecord record = new NotificationRecord();
        record.setCaseId(103L);
        record.setDeliveryStatus(com.pranav.notificationservice.entity.NotificationDeliveryStatus.RETRY);
        record.setRetryCount(4);
        record.setNextAttemptAt(LocalDateTime.now().minusSeconds(1));

        when(notificationRecordRepository.findByDeliveryStatusInAndNextAttemptAtLessThanEqual(any(), any()))
                .thenReturn(List.of(record));
        org.mockito.Mockito.doThrow(new IllegalStateException("provider unavailable"))
                .when(notificationDeliveryRouter).deliver(record);

        service.processPendingNotifications();

        verify(notificationRecordRepository).save(argThat(saved ->
                saved.getDeliveryStatus() == com.pranav.notificationservice.entity.NotificationDeliveryStatus.DEAD_LETTER
                        && saved.getRetryCount() == 5
                        && saved.getNextAttemptAt() == null
                        && "provider unavailable".equals(saved.getLastError())
        ));
    }

    @Test
    void shouldResetNotificationForManualRetry() {
        NotificationRecord record = new NotificationRecord();
        record.setCaseId(104L);
        record.setChannel(NotificationChannel.EMAIL);
        record.setDeliveryStatus(com.pranav.notificationservice.entity.NotificationDeliveryStatus.DEAD_LETTER);
        record.setRecipient("ops@example.com");
        record.setMessage("dead");
        record.setCreatedAt(LocalDateTime.now());
        record.setRetryCount(5);
        record.setLastError("provider unavailable");

        when(notificationRecordRepository.findById(504L)).thenReturn(Optional.of(record));

        var response = service.retryNotification(504L);

        verify(notificationRecordRepository).save(argThat(saved ->
                saved.getDeliveryStatus() == com.pranav.notificationservice.entity.NotificationDeliveryStatus.PENDING
                        && saved.getNextAttemptAt() != null
                        && saved.getLastError() == null
        ));
        assertThat(response.getDeliveryStatus()).isEqualTo("PENDING");
    }

    @Test
    void shouldExposeRetryQueueAndDeadLetterViews() {
        NotificationRecord pending = new NotificationRecord();
        pending.setCaseId(201L);
        pending.setChannel(NotificationChannel.EMAIL);
        pending.setDeliveryStatus(com.pranav.notificationservice.entity.NotificationDeliveryStatus.PENDING);
        pending.setRecipient("ops@example.com");
        pending.setMessage("pending");
        pending.setCreatedAt(LocalDateTime.now());
        pending.setRetryCount(0);

        NotificationRecord deadLetter = new NotificationRecord();
        deadLetter.setCaseId(202L);
        deadLetter.setChannel(NotificationChannel.EMAIL);
        deadLetter.setDeliveryStatus(com.pranav.notificationservice.entity.NotificationDeliveryStatus.DEAD_LETTER);
        deadLetter.setRecipient("ops@example.com");
        deadLetter.setMessage("dead");
        deadLetter.setCreatedAt(LocalDateTime.now());
        deadLetter.setRetryCount(5);

        when(notificationRecordRepository.findByDeliveryStatusInOrderByCreatedAtDesc(any()))
                .thenReturn(List.of(pending));
        when(notificationRecordRepository.findByDeliveryStatusOrderByCreatedAtDesc(com.pranav.notificationservice.entity.NotificationDeliveryStatus.DEAD_LETTER))
                .thenReturn(List.of(deadLetter));

        var retryQueue = service.getRetryQueue();
        var deadLetters = service.getDeadLetterNotifications();

        assertThat(retryQueue).hasSize(1);
        assertThat(retryQueue.get(0).getDeliveryStatus()).isEqualTo("PENDING");
        assertThat(deadLetters).hasSize(1);
        assertThat(deadLetters.get(0).getDeliveryStatus()).isEqualTo("DEAD_LETTER");
        verify(notificationRecordRepository, times(1)).findByDeliveryStatusInOrderByCreatedAtDesc(any());
        verify(notificationRecordRepository, times(1)).findByDeliveryStatusOrderByCreatedAtDesc(com.pranav.notificationservice.entity.NotificationDeliveryStatus.DEAD_LETTER);
    }

    private IncidentEventPayloadDTO buildEvent(LocalDateTime occurredAt) {
        IncidentEventPayloadDTO event = new IncidentEventPayloadDTO();
        event.setSchemaVersion("v1");
        event.setProducer("incident-service");
        event.setEventId("evt-101");
        event.setCorrelationId("corr-101");
        event.setAggregateType("CASE");
        event.setEventType("CASE_CREATED");
        event.setCaseId(101L);
        event.setTitle("API outage");
        event.setSeverity("HIGH");
        event.setStatus("OPEN");
        event.setSlaStatus("ON_TRACK");
        event.setMajorIncident(true);
        event.setCreatedAt(occurredAt.minusMinutes(5));
        event.setOccurredAt(occurredAt);
        return event;
    }

    private SlaStatusChangedEventDTO buildSlaEvent(LocalDateTime occurredAt,
                                                   String eventType,
                                                   String previousStatus,
                                                   String currentStatus) {
        SlaStatusChangedEventDTO event = new SlaStatusChangedEventDTO();
        event.setSchemaVersion("v1");
        event.setProducer("sla-service");
        event.setEventId("sla-evt-101-" + eventType);
        event.setCorrelationId("corr-101");
        event.setAggregateType("SLA");
        event.setEventType(eventType);
        event.setCaseId(101L);
        event.setTitle("API outage");
        event.setSeverity("HIGH");
        event.setIncidentStatus("IN_PROGRESS");
        event.setPreviousSlaStatus(previousStatus);
        event.setCurrentSlaStatus(currentStatus);
        event.setSlaDueAt(occurredAt.minusMinutes(1));
        event.setAssignmentGroupName("Core Ops");
        event.setAssigneeId(77L);
        event.setAssigneeEmail("engineer@example.com");
        event.setOccurredAt(occurredAt);
        return event;
    }
}
