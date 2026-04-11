# Incident Manager Project Context

## Overview

This repository contains a Spring Boot REST API for incident and case management.

Primary capabilities:

- JWT-based authentication
- role-based access control
- user, role, and team management
- case creation, update, reassignment, and status transitions
- severity-driven SLA tracking
- database-backed SLA policy management
- case audit history
- notification and escalation event logging
- SLA pause/resume support
- RCA lifecycle tracking
- optimistic locking on write models
- Kafka-ready outbox event publishing
- async background publishing
- dashboard read-model style queries
- major incident tracking
- typed incident event payloads
- retry/backoff and dead-letter outbox behavior
- internal async consumer hook
- case comments and work notes
- unified case timeline
- explicit major incident declare/resolve workflow
- assignee ownership on cases
- filtered operational search
- escalation matrix and execution tracking
- approval request workflow
- first extracted microservice scaffold under `services/notification-service`
- second extracted microservice scaffold under `services/reporting-service`
- shared versioned incident event contracts under `contracts/incident-events`
- versioned event envelope metadata with producer and aggregate fields
- richer read-model fields for team, assignee, and lifecycle timestamps
- notification-service delivery lifecycle tracking with retry and dead-letter visibility
- monolith edge-style gateway endpoints for reporting and notification reads
- extracted `sla-service` scaffold with policy and incident-SLA projections
- SLA policy sync from monolith admin updates into extracted SLA projections
- SLA-owned status transition events through `sla-service` outbox and `sla-events`
- `notification-service` consumes `sla-events` and creates notification records for SLA at-risk/breached transitions
- lightweight `api-gateway` service now exposes `/gateway/**` routes for reporting, notification, SLA, and selected incident reads
- `api-gateway` applies downstream timeouts, lightweight per-client rate limiting, lightweight circuit breaker protection, and normalized downstream failure responses
- `api-gateway` validates JWTs for `/gateway/**`, enforces route-level authorization for sensitive gateway actions, forwards `Authorization` downstream during migration, and sends `X-Internal-Service-Token` to extracted read services
- notification-service, reporting-service, and SLA service reject non-actuator HTTP calls that do not include the configured internal service token
- all services now expose Prometheus-compatible metrics at `/actuator/prometheus`
- Docker Compose includes a Prometheus server on host port `19090`
- custom low-cardinality metrics are emitted for incident creation, outbox publish success/failure, and gateway downstream latency/outcomes
- Docker Compose now runs PostgreSQL, Kafka, the incident manager, notification service, reporting service, SLA service, and API gateway together on host ports `18080`-`18090`
- local demo identity is seeded with Flyway users such as `service.desk@ims.local` / `password123`
- Compose smoke script verifies gateway auth rejection -> login -> case creation -> outbox `PUBLISHED` -> Kafka `incident-events` -> reporting/SLA projections
- root tests include a lightweight producer-side incident event contract check against `contracts/incident-events/v1/incident-event.schema.json`
- correlation ID propagation across request and Kafka event flow
- actuator health/readiness exposure and structured logging patterns

## Stack

- Java 17
- Spring Boot 4.0.2
- Spring Web MVC
- Spring Data JPA
- Spring Security
- PostgreSQL
- Maven Wrapper
- JJWT

## Important Paths

- `pom.xml`
- `src/main/resources/application.yaml`
- `src/main/java/com/pranav/incidentmanager/config`
- `src/main/java/com/pranav/incidentmanager/controller`
- `src/main/java/com/pranav/incidentmanager/service`
- `src/main/java/com/pranav/incidentmanager/security`
- `src/main/java/com/pranav/incidentmanager/entity`
- `src/main/java/com/pranav/incidentmanager/repository`
- `src/main/java/com/pranav/incidentmanager/exception`
- `.codex/training`

## Runtime Configuration

Current configuration uses PostgreSQL:

- URL: `jdbc:postgresql://localhost:5432/incident_db`
- JPA schema mode: `update`
- SQL logging: enabled

## Security Model

- `POST /auth/login` is public
- `POST /users/{roleName}` is public
- all other routes require authentication
- `/teams/**` requires `ADMIN`
- `POST /cases` requires `SERVICE_DESK`
- workflow rules for status changes and reassignment are enforced in `CaseService`

## Business Rules

- new cases start in `OPEN`
- only `ENGINEER` can move `OPEN -> IN_PROGRESS`
- only `MANAGER` can move `IN_PROGRESS -> CLOSED`
- only `MANAGER` can reassign a case
- closed cases cannot be modified or reassigned
- severity is the single operational classification used to drive SLA

## Enterprise Additions

- `SlaPolicy` stores SLA target minutes and warning thresholds by severity
- default SLA policies are seeded automatically on startup
- `CaseAuditLog` records create, update, status, and reassignment events
- `NotificationEvent` stores SLA at-risk and breached notifications
- `CaseRca` stores interim/final RCA state per incident
- `OutboxEvent` stores domain events pending publication
- `CaseComment` stores comments and work notes
- `EscalationRule` stores recipient routing for escalation triggers
- `ApprovalRequest` stores pending/approved/rejected controlled actions
- `/sla-policies` is the admin surface for policy management
- `/cases/{id}/audit` exposes incident audit history
- `/cases/{id}/comments` manages incident notes
- `/cases/{id}/notifications` exposes incident notification history
- `/cases/{id}/sla/pause` and `/cases/{id}/sla/resume` control SLA pausing
- `/cases/{id}/rca` manages RCA state
- `/cases/{id}/timeline` exposes a combined incident timeline
- `/cases/{id}/major-incident/declare` and `/cases/{id}/major-incident/resolve` manage major incident state
- `/cases/{id}/assign` and `/cases/{id}/unassign` manage assignee ownership
- `/cases/search` provides operational filtering
- `/escalation-rules` manages escalation matrix rules
- `/approvals/cases/{caseId}` manages case-specific approval requests
- `/notifications` exposes all notification events for admins
- `/dashboard/summary` and `/dashboard/high-severity` provide operational views
- `/outbox-events` exposes event publication state

## Concurrency And Control Rules

- `Case`, `SlaPolicy`, and `CaseRca` use optimistic locking
- severity is the single operational classification; downgrades are restricted
- only `MANAGER` or `ADMIN` can downgrade severity, and a reason is required
- major incident declaration requires a reason and is emitted as an event
- escalation execution is evaluated on scheduled SLA refresh cycles
- approvals are available for controlled operational actions

## Microservice Evolution Notes

- the current monolith now has a transaction-safe outbox pattern foundation
- Kafka publication is asynchronous and separate from the write transaction
- dashboard endpoints are a first step toward dedicated read models
- this structure can evolve into separate incident, notification, SLA, and reporting services
- event payloads are now typed, making external consumer contracts easier to stabilize
- producer and aggregate metadata are now part of the event envelope
- retry/backoff plus dead-letter state gives a path toward production-grade event operations
- the repo now includes a first standalone `notification-service` scaffold to begin the actual extraction path
- the notification scaffold now supports scheduled retry processing and case-level notification reads
- the repo now includes a `reporting-service` scaffold for projection/read-model evolution
- shared contracts have started, which is essential for safe multi-service Kafka consumption
- the monolith now proxies extracted read services through `/platform/reporting/**` and `/platform/notifications/**`
- the monolith now also proxies SLA reads through `/platform/sla/**`
- `/platform/sla/**` now also exposes richer incident detail, paused views, severity summary, and policy upsert routing
- the reporting scaffold now supports filtered incident search and grouped summaries without reading monolith tables

## Known Caveats

- database credentials and JWT secrets support environment variables, but local defaults are development/demo values
- production should replace local secrets with a secrets manager or platform-managed secret injection
- local test execution may fail because of Maven repository permission issues outside the repo
- `target/` is present in the repository
- test package naming contains spelling mismatches

## Recommended Working Style

- inspect controller, service, and security code before changing behavior
- preserve existing package structure under `com.pranav.incidentmanager`
- prefer small, targeted edits over broad refactors unless requested
- when changing API behavior, update `README.md` and this folder if project assumptions change

## Training Material

Project-specific learning material now lives under `.codex/training` and covers:

- architecture walkthrough
- request flow scenarios
- SDE2-style interview preparation
