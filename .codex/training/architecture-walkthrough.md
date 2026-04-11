# Architecture Walkthrough

## 1. Big Picture

The current platform is in a transitional architecture:

- the monolith is still the write system of record
- Kafka is the event backbone between write-side and extracted read/projection services
- extracted services now exist for notification, reporting, and SLA
- the monolith also acts as a lightweight edge layer through `/platform/**`

Think of the system in two halves:

- write side: incident creation, status changes, assignment, RCA, approvals, comments, timeline, major incident actions
- read/projection side: reporting dashboards, notification delivery state, SLA projections

## 2. Main Services

### Incident Manager Monolith

Primary role:

- owns incident writes and business rules

Owns:

- auth and basic access control
- user, role, and team management
- case lifecycle
- SLA fields on incident records
- comments, RCA, approvals, timeline
- outbox creation
- legacy dashboard and notification endpoints
- `/platform/**` gateway endpoints for extracted services

Key packages:

- `controller`
- `service`
- `entity`
- `repository`
- `security`

### Notification Service

Primary role:

- consumes incident events and builds notification delivery state

Owns:

- inbound event receipts
- notification dispatch records
- delivery status
- retry timing
- dead-letter visibility

### Reporting Service

Primary role:

- consumes incident events and builds dashboard-style read models

Owns:

- incident projections
- summary views
- high-severity operational views
- grouped team and severity views
- filtered incident read APIs

### SLA Service

Primary role:

- consumes incident events and builds SLA policy and incident-SLA projections

Owns:

- SLA policy projection storage
- incident SLA projection storage
- scheduled recomputation of SLA state
- at-risk and breached operational views

## 3. Core Data Flow

The most important system flow is:

1. client calls monolith API
2. monolith validates auth and business rules
3. monolith writes DB changes inside its transaction
4. monolith writes an outbox event in the same service boundary
5. scheduled publisher sends the outbox event to Kafka
6. notification/reporting/SLA services consume the event
7. each service updates its own database projection
8. clients read from extracted services directly or through `/platform/**`

This is the main distributed-systems idea in the project:

- writes are strongly consistent inside one service
- cross-service views become eventually consistent through Kafka

## 4. Why The Outbox Pattern Matters

Without the outbox pattern, the monolith might:

- write incident data successfully
- fail to publish the Kafka event

That would make downstream services stale and inconsistent.

With the outbox pattern:

- incident write and event capture happen together
- publication is retried asynchronously
- failed events can be inspected and recovered

This is one of the strongest enterprise design points in the project.

## 5. Where SLA Fits

SLA is driven by `severity`, not a separate `priority`.

Current baseline:

- `CRITICAL` -> 60 minutes
- `HIGH` -> 240 minutes
- `MEDIUM` -> 1440 minutes
- `LOW` -> 7200 minutes

SLA lifecycle concepts:

- `ON_TRACK`
- `AT_RISK`
- `BREACHED`
- `PAUSED`
- `MET`

The monolith still calculates and stores SLA on the incident entity, but the extracted `sla-service` now builds an independent projection from Kafka events.

That means:

- monolith = write truth today
- SLA service = read and evaluation boundary for extraction tomorrow

## 6. Notification Architecture

Today, notification logic exists in two layers:

- monolith business-layer notification creation for current workflow behavior
- extracted notification service for delivery-style projection and retry lifecycle

This is intentional during migration:

- we avoid breaking the current working behavior
- we build the new service boundary in parallel

The end-state is that notification ownership should move fully to `notification-service`.

## 7. Reporting Architecture

Reporting is the cleanest extracted read-model today.

Why:

- it does not need to own incident writes
- it naturally fits projection-based reads
- dashboards can tolerate eventual consistency

This is why reporting is usually one of the easiest first services to extract in event-driven systems.

## 8. Gateway Pattern In This Repo

The monolith now exposes:

- `/platform/reporting/**`
- `/platform/notifications/**`
- `/platform/sla/**`

These are edge-style routes that call extracted services.

Why this helps:

- clients can move gradually
- UI/backend consumers do not need to know every service immediately
- the monolith becomes thinner over time instead of being replaced all at once

## 9. Current Architectural Strengths

- clear incident write boundary
- outbox + Kafka foundation
- optimistic locking on core write models
- extracted read/projection services already started
- shared versioned event contracts
- retry and dead-letter handling in event paths

## 10. Current Architectural Gaps

- monolith still owns too much business logic
- auth/identity is not yet extracted
- no real API gateway product yet, just edge-style proxy endpoints
- no shared schema registry or contract testing yet
- limited automated test coverage for distributed flows
- no centralized tracing/metrics stack yet

## 11. End-State Direction

The likely long-term shape is:

- `incident-service`
- `notification-service`
- `reporting-service`
- `sla-service`
- `identity/access-service`
- Kafka backbone
- real gateway/BFF layer
- separate DB ownership per service

That is the architecture you should keep in mind when reasoning about why current code is written this way.
