# Incident Event Contracts

This folder defines versioned event contracts for incident-domain Kafka messages.

## Current Version

- `v1`

## Current Topic

- `incident-events`

## Contract Rules

- producers should emit the latest supported version
- consumers should parse by `schemaVersion`
- additive changes are preferred over breaking changes
- breaking changes should create a new versioned schema file

## Current Envelope Fields

- `schemaVersion`
- `producer`
- `eventId`
- `correlationId`
- `aggregateType`
- `eventType`
- `caseId`
- `title`
- `severity`
- `status`
- `slaStatus`
- `slaTargetMinutes`
- `slaDueAt`
- `slaPausedAt`
- `totalPausedMinutes`
- `slaPauseReason`
- `majorIncident`
- `assignmentGroupId`
- `assignmentGroupName`
- `assigneeId`
- `assigneeEmail`
- `createdAt`
- `closedAt`
- `occurredAt`

## Current Producer

- monolith outbox publisher in the main IMS app

## Partitioning Strategy

- Kafka messages are keyed by `caseId`
- this keeps incident events for the same case on the same partition
- consumers still protect themselves against stale or replayed events

## Delivery Reliability

- the producer writes events through the outbox table first
- the background publisher waits for Kafka acknowledgement before marking an event `PUBLISHED`
- failed broker acknowledgements keep the event retryable through outbox backoff

## Current Consumers

- `services/notification-service`
- `services/reporting-service`
