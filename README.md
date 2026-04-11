# Incident Manager

Incident Manager is a Spring Boot REST API for handling incident and case management workflows. It includes JWT-based authentication, role management, team assignment, and rule-driven case lifecycle operations.

## Tech Stack

- Java 17
- Spring Boot 4.0.2
- Spring Web MVC
- Spring Data JPA
- Spring Security
- PostgreSQL
- Flyway
- Docker Compose
- Maven Wrapper
- JWT (`jjwt`)

## What The Project Does

The application supports:

- user registration with a selected role
- login using email and password
- role and team management
- case creation and lookup
- case status transitions with role-based restrictions
- case reassignment to a different team

## Domain Model

### Entities

- `User`: stores `username`, `email`, `password`, and assigned `Role`
- `Role`: stores a unique role name and description
- `Team`: stores a team name
- `Case`: stores title, description, severity, status, and assignment group

### Case Severity Values

- `LOW` (`S4`, 5 days)
- `MEDIUM` (`S3`, 24 hours)
- `HIGH` (`S2`, 4 hours)
- `CRITICAL` (`S1`, 1 hour)

### Case Status Values

- `OPEN`
- `IN_PROGRESS`
- `CLOSED`

## Security Model

The project uses Spring Security with a JWT filter.

- `POST /auth/login` is public
- `POST /users/{roleName}` is public
- all other endpoints require authentication
- `POST /cases` requires authority `SERVICE_DESK`
- all `/teams/**` endpoints require authority `ADMIN`
- case status and reassignment behavior is additionally checked in service-layer business rules
- the API gateway also validates JWTs for `/gateway/**` routes and applies route-level authorization for sensitive gateway actions

### JWT Notes

After successful login, the API returns a JWT token as a raw string. Use it in requests as:

```http
Authorization: Bearer <token>
```

## Business Rules

The case workflow is controlled in `CaseService`:

- new cases are always created with status `OPEN`
- a `CLOSED` case cannot be edited or reassigned
- only `ENGINEER` can move a case from `OPEN` to `IN_PROGRESS`
- only `MANAGER` can move a case from `IN_PROGRESS` to `CLOSED`
- only `MANAGER` can reassign a case to another team
- invalid transitions return a business-rule error
- SLA is driven by the existing `severity` field, so there is no separate `priority` field in the current design

## SLA Model

The current implementation uses one operational classification field, `severity`, and maps it to enterprise-style SLA targets:

- `CRITICAL` -> `S1` -> 60 minutes
- `HIGH` -> `S2` -> 240 minutes
- `MEDIUM` -> `S3` -> 1440 minutes
- `LOW` -> `S4` -> 7200 minutes

Each case now tracks:

- `createdAt`
- `acknowledgedAt`
- `resolvedAt`
- `closedAt`
- `slaTargetMinutes`
- `slaDueAt`
- `slaStatus`

Supported SLA statuses:

- `ON_TRACK`
- `AT_RISK`
- `BREACHED`
- `MET`

## Enterprise Phase 2

The project now includes a second-phase enterprise foundation:

- database-backed SLA policy management
- seeded default SLA policies for each severity
- configurable warning threshold percentage per severity
- case audit history for key lifecycle changes
- admin API for SLA policy management

## Enterprise Phase 3

The project now includes an internal notification and escalation foundation for SLA events:

- notification records are generated when a case newly enters `AT_RISK`
- escalation records are generated when a case newly enters `BREACHED`
- notifications are stored in the database for later integration with email, Slack, Teams, or webhooks
- notification creation is also captured in the case audit trail

### Current Escalation Routing

- `AT_RISK` + `CRITICAL` -> `MAJOR_INCIDENT_TEAM`
- `AT_RISK` + `HIGH` -> `TEAM_MANAGER`
- `AT_RISK` + `MEDIUM` or `LOW` -> `TEAM_LEAD`
- `BREACHED` -> `INCIDENT_MANAGER`

### Current Delivery Channel

- `IN_APP`

## Enterprise Phase 4

The project now includes the next operational controls:

- optimistic locking on core write models
- SLA pause and resume support
- restricted severity downgrade rules
- RCA module with interim and final summaries

## Enterprise Phase 5

The project now includes the first distributed-systems bridge:

- Kafka-ready outbox event publishing
- asynchronous background event publishing
- dashboard query endpoints
- high severity and major incident tracking

## Enterprise Phase 6

The event bridge is now more production-like:

- structured incident event payloads instead of hand-built JSON strings
- delayed retry with increasing backoff for failed publications
- terminal `DEAD_LETTER` state for repeatedly failing events
- first-class `eventId` support for stable consumer idempotency
- Kafka publish key based on `caseId` for per-incident partition ordering
- publisher waits for Kafka acknowledgement before marking outbox rows as `PUBLISHED`
- opt-in Testcontainers integration suite for Kafka + PostgreSQL broker-path verification
- async internal consumer hook for future projections and downstream processors
- idempotent downstream consumers so duplicate Kafka deliveries do not repeat side effects
- stale-event protection so older out-of-order events do not move projections backward

## Production-Readiness Phase

The project now includes the first production-readiness layer:

- Flyway migrations for the monolith and extracted services
- `ddl-auto: validate` instead of Hibernate-driven schema mutation
- environment-variable driven database, Kafka, and service URL configuration
- Dockerfiles for the monolith, `notification-service`, `reporting-service`, and `sla-service`
- `compose.yaml` for local PostgreSQL, Kafka, and all four Spring services

## Notification Delivery

`notification-service` now routes delivery through channel adapters:

- `IN_APP`: validates and stores internal notification state
- `EMAIL`: currently provider-ready/simulated unless explicitly enabled
- `WEBHOOK`: supports configurable endpoint delivery when enabled

Delivery settings are configured through environment variables:

- `NOTIFICATION_EMAIL_ENABLED`
- `NOTIFICATION_EMAIL_FROM`
- `NOTIFICATION_WEBHOOK_ENABLED`
- `NOTIFICATION_WEBHOOK_URL`
- `NOTIFICATION_WEBHOOK_MAX_PAYLOAD_LENGTH`

## Reporting Analytics

`reporting-service` now exposes operational analytics through:

```http
GET /reporting/analytics/operational
GET /platform/reporting/analytics/operational
```

Current metrics include:

- total incidents
- open incidents
- closed incidents
- breached incidents
- major incidents
- high-severity open incidents
- average MTTA in minutes
- average MTTR in minutes
- SLA breach rate percentage
- major incident rate percentage

Run the local distributed stack with:

```powershell
docker compose up --build
```

For host tools connecting to Kafka from outside Docker, use:

```text
localhost:39092
```

The Docker Compose stack publishes service ports on `18xxx` host ports to avoid conflicts with locally running apps:

- API gateway: `http://127.0.0.1:18090`
- incident manager: `http://127.0.0.1:18080`
- notification service: `http://127.0.0.1:18081`
- reporting service: `http://127.0.0.1:18082`
- SLA service: `http://127.0.0.1:18083`
- Kafka external listener: `localhost:39092`

Local demo users are seeded through Flyway:

- `admin@ims.local` / `admin123`
- `manager@ims.local` / `password123`
- `engineer@ims.local` / `password123`
- `service.desk@ims.local` / `password123`

For a Windows host smoke test, prefer `127.0.0.1` instead of `localhost` if `curl` or PowerShell reports an empty reply because of localhost/IPv6 resolution behavior.

Current Compose smoke status:

- containers start for PostgreSQL, Kafka, incident manager, notification service, reporting service, SLA service, and API gateway
- Flyway migrations run inside containers before Hibernate schema validation
- the gateway rejects unauthenticated `/gateway/**` requests
- `POST /auth/login` works with seeded demo users
- `POST /cases` works with the seeded `SERVICE_DESK` user
- the incident outbox publishes `CASE_CREATED` to Kafka
- reporting and SLA services consume the event and update projections
- gateway read routes return downstream JSON, for example `/gateway/reporting/analytics/operational`

Run the repeatable Windows smoke test with:

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\compose-smoke.ps1
```

The root test suite also includes a lightweight incident-event contract check that verifies generated producer payloads satisfy the required fields in `contracts/incident-events/v1/incident-event.schema.json`.

The gateway also sends `X-Internal-Service-Token` on downstream calls to notification, reporting, and SLA services. Those services reject non-actuator HTTP requests without the configured internal token. This is still a local/demo shared-secret model, not a final production service-mesh or mTLS setup.

The Compose stack also includes Prometheus on `http://127.0.0.1:19090`, scraping the monolith, gateway, notification, reporting, and SLA services from their `/actuator/prometheus` endpoints.
Custom low-cardinality metrics now cover incident creation, outbox publish success/failure, and gateway downstream latency/request outcomes through metric names like `ims_incident_created_total`, `ims_outbox_published_total`, `ims_outbox_publish_failed_total`, `ims_gateway_downstream_requests_total`, and `ims_gateway_downstream_latency`.

Spring Boot 4 note: services use `spring-boot-starter-flyway` and `spring-boot-starter-kafka` so Flyway and Kafka auto-configuration modules are actually present at runtime.

### Event Contract

Outbox events now carry a typed incident payload with:

- `schemaVersion`
- `producer`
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

### Retry And Dead Letter Behavior

Failed outbox publishes now retry with backoff:

- retry 1 -> 1 minute
- retry 2 -> 2 minutes
- retry 3 -> 5 minutes
- retry 4 -> 10 minutes
- retry 5 -> dead letter

After max retries, the event is marked `DEAD_LETTER` for operational review.

## Enterprise Phase 7

The application now adds more real incident-management workflow features:

- comments and work notes on cases
- unified case timeline view
- explicit major incident declare/resolve actions

## Enterprise Phase 8

The application now includes ownership and operational search:

- assignee ownership on cases
- explicit assign and unassign actions
- filtered case search across status, severity, SLA, team, assignee, major incident, and keyword

## Enterprise Phase 9

The application now includes escalation and approval workflow foundations:

- database-backed escalation rules
- scheduled escalation evaluation on SLA and major incident conditions
- approval requests for controlled actions
- approve and reject actions for managers/admins

## Enterprise Phase 10

The repo now includes the first concrete microservice extraction step:

- service-boundary architecture document
- first standalone `notification-service` scaffold under `services/`
- Kafka consumer-based notification projection service

## Enterprise Phase 11

The repo now includes:

- a second extracted microservice scaffold: `reporting-service`
- a shared contracts area for incident event schemas
- explicit event envelope metadata for versioned producer/consumer compatibility

## Enterprise Phase 12

The monolith now acts as a lightweight edge for extracted read services:

- `/platform/reporting/**` proxies reporting-service read endpoints
- `/platform/notifications/**` proxies notification-service read endpoints
- `/platform/sla/**` proxies sla-service read endpoints
- legacy monolith `/dashboard/**` and `/notifications` reads now emit warning headers

## Enterprise Phase 13

The repo now includes the first extracted `sla-service` scaffold:

- independent SLA policy and incident-SLA projection storage
- Kafka consumer for incident lifecycle events
- independent SLA summary, at-risk, breached, and policy endpoints
- scheduled recomputation of projection-level SLA state
- policy sync path from monolith admin updates into extracted SLA service

## Enterprise Phase 14

The platform now includes a first observability and runtime-hardening layer:

- correlation ID propagation from HTTP requests into Kafka event payloads
- structured log patterns across the monolith and extracted services
- health and readiness endpoints through Spring Boot Actuator

### Shared Contracts

Versioned event contracts now live under:

- `contracts/incident-events`

Current schema:

- `contracts/incident-events/v1/incident-event.schema.json`

This is the starting point for stabilizing producer/consumer compatibility across services.
Consumers now validate `schemaVersion` and persist producer metadata so schema drift is easier to detect.

### Reporting Service Scaffold

The new reporting service currently provides:

- independent Spring Boot application
- Kafka consumer for `incident-events`
- incident projection storage
- summary and high-severity reporting endpoints
- filtered incident search over projected data
- grouped team and severity summary endpoints

### Platform Gateway

The monolith now exposes preferred read paths for extracted services:

- `GET /platform/reporting/summary`
- `GET /platform/reporting/high-severity`
- `GET /platform/reporting/incidents`
- `GET /platform/reporting/teams/summary`
- `GET /platform/reporting/severity/summary`
- `GET /platform/notifications`
- `GET /platform/notifications/summary`
- `GET /platform/notifications/cases/{caseId}`
- `POST /platform/notifications/{id}/retry`
- `GET /platform/sla/summary`
- `GET /platform/sla/incidents`
- `GET /platform/sla/incidents/{caseId}`
- `GET /platform/sla/incidents/at-risk`
- `GET /platform/sla/incidents/paused`
- `GET /platform/sla/incidents/breached`
- `GET /platform/sla/severity-summary`
- `GET /platform/sla/policies`
- `POST /platform/sla/policies`

Service base URLs are configured in [`application.yaml`](/C:/Pranav/incidentmanager/src/main/resources/application.yaml) under:

- `ims.services.reporting.base-url`
- `ims.services.notification.base-url`
- `ims.services.sla.base-url`

### Runtime Health And Observability

Each service now exposes Actuator health endpoints including readiness/liveness-style probes:

- `/actuator/health`
- `/actuator/health/liveness`
- `/actuator/health/readiness`

Each HTTP request now carries or generates `X-Correlation-Id`, and that correlation ID is propagated into incident events for downstream logging.

## Enterprise Phase 15

The repo now includes a lightweight `api-gateway`/BFF service:

- independent Spring Boot application on port `8090`
- client-facing `/gateway/**` endpoints
- proxy routes for reporting, notification, SLA, and selected incident search reads
- correlation ID propagation to downstream services
- gateway-side JWT validation for `/gateway/**` routes
- route-level authorization for sensitive gateway actions such as notification retry and SLA policy upsert
- `Authorization` header forwarding to preserve downstream security checks during migration
- configurable downstream connect/read timeouts
- lightweight per-client rate limiting for `/gateway/**`
- lightweight downstream circuit breaker protection for proxied service calls
- internal service token propagation to extracted read services through `X-Internal-Service-Token`
- normalized `502 Bad Gateway` error responses for downstream failures
- Docker Compose integration for local distributed runs

This begins moving edge responsibility out of the monolith. The monolith still exposes transitional `/platform/**` endpoints, but the gateway is now the cleaner target entry point for demos and future client integration.

See:

- [`services/api-gateway/README.md`](/C:/Pranav/incidentmanager/services/api-gateway/README.md)

### SLA Service Scaffold

The new SLA service currently provides:

- independent Spring Boot application
- Kafka consumer for `incident-events`
- SLA policy projection storage
- incident SLA projection storage with pause/due-time fields
- SLA status-change outbox storage
- Kafka publishing for SLA-owned domain events on `sla-events`
- summary, filtered incident, severity summary, and detailed incident endpoints

SLA-owned events currently include:

- `SLA_AT_RISK`
- `SLA_BREACHED`
- `SLA_PAUSED`
- `SLA_MET`

These are captured through the SLA service's own outbox so status transitions remain durable and retryable if Kafka is temporarily unavailable.

`notification-service` now also consumes `sla-events`, so SLA breach and at-risk transitions can create notification records through the extracted notification workflow.

See:

- [`services/sla-service/README.md`](/C:/Pranav/incidentmanager/services/sla-service/README.md)

See:

- [`services/reporting-service/README.md`](/C:/Pranav/incidentmanager/services/reporting-service/README.md)
- [`contracts/incident-events/README.md`](/C:/Pranav/incidentmanager/contracts/incident-events/README.md)

### Microservice Direction

The planned bounded contexts are:

- `incident-service`
- `sla-service`
- `notification-service`
- `reporting-service`
- `identity/access-service` later if needed

The first extracted service is `notification-service` because it is naturally event-driven and depends on incident events rather than owning incident state.

### New Repo Area

Microservice scaffolds now live under:

- `services/`

Current extracted scaffold:

- `services/notification-service`

### Notification Service Scaffold

The new notification service currently provides:

- independent Spring Boot application
- Kafka consumer for `incident-events`
- inbound event persistence
- notification record persistence
- delivery status, retry, and dead-letter lifecycle tracking
- summary and case-level notification read endpoints
- manual retry endpoint for stuck delivery records

See:

- [`.codex/microservices-architecture.md`](/C:/Pranav/incidentmanager/.codex/microservices-architecture.md)
- [`services/notification-service/README.md`](/C:/Pranav/incidentmanager/services/notification-service/README.md)

### Escalation Matrix

Escalation rules are now configurable by:

- `severity`
- `triggerType`
- `recipient`
- `active`

Current trigger types:

- `SLA_AT_RISK`
- `SLA_BREACHED`
- `MAJOR_INCIDENT_OPEN`

### Approval Workflow

Approval requests now support:

- `SEVERITY_DOWNGRADE`
- `MAJOR_INCIDENT_RESOLUTION`
- `MANUAL_CASE_CLOSURE`

Approval statuses:

- `PENDING`
- `APPROVED`
- `REJECTED`

### Case Ownership

Cases now support an assignee:

- `assigneeId`
- `assigneeEmail`

Assignment changes are:

- audited
- published as events

### Search Filters

The search endpoint supports:

- `status`
- `severity`
- `slaStatus`
- `teamId`
- `assigneeId`
- `majorIncident`
- `keyword`

### Case Collaboration

Cases now support two note types:

- `COMMENT`
- `WORK_NOTE`

These notes are stored separately from audit records and are included in the timeline.

### Timeline

Each case now has a unified timeline combining:

- audit history
- comments/work notes
- notification events

### Major Incident Workflow

Cases can now be explicitly declared or resolved as major incidents:

- declaration requires a reason
- resolution requires a reason
- declaration is audited and published as an event
- resolution is audited and published as an event
- if a lower-severity case is declared as major, it is promoted to `HIGH`

### Transaction Boundary Approach

The current design follows a microservice-friendly pattern:

- business updates are written to the main transaction first
- an outbox event is stored in the same service boundary
- a scheduled async publisher sends pending events to Kafka
- failed publishes are retained and visible for retry or operational review

This is the first step toward an outbox/event-driven architecture.

### Current Event Flow

The system now writes outbox events for:

- case creation
- case update
- case deletion
- case reassignment
- case status changes
- SLA pause/resume
- SLA status transitions

### High Severity Tracking

Cases with severity `CRITICAL` or `HIGH` are treated as major/high-severity incidents:

- `majorIncident = true`
- `majorIncidentDeclaredAt` is tracked
- dashboard views now expose these cases directly

### Async Processing

The application now uses:

- scheduled background processing for pending outbox events
- asynchronous Kafka publishing
- retry/failed event visibility through outbox status

### Optimistic Locking

The following entities now carry optimistic locking versions:

- `Case`
- `SlaPolicy`
- `CaseRca`

Concurrent conflicting updates now return `409 Conflict`.

### Severity Downgrade Rules

- severity still drives SLA
- a severity downgrade is treated as a controlled action
- only `MANAGER` or `ADMIN` can downgrade severity
- a downgrade reason must be provided in `severityChangeReason`

### SLA Pause/Resume

Cases can now pause SLA timing temporarily.

Tracked fields include:

- `slaPausedAt`
- `totalPausedMinutes`
- `slaPauseReason`

When resumed:

- paused duration is added back to `slaDueAt`
- SLA status is recalculated

### RCA Module

Each case can now have an RCA record with:

- owner
- interim summary
- final summary
- RCA status
- audit trail updates

### SLA Policy Defaults

Default policies are automatically seeded on startup:

- `CRITICAL`: 60 minutes, 75% warning threshold
- `HIGH`: 240 minutes, 75% warning threshold
- `MEDIUM`: 1440 minutes, 75% warning threshold
- `LOW`: 7200 minutes, 75% warning threshold

### Audit Trail

The application now stores audit events for:

- case creation
- case update
- status changes
- reassignment

## Project Structure

```text
src/main/java/com/pranav/incidentmanager
|- config/         Security configuration
|- controller/     REST endpoints
|- dto/            Request/response DTOs
|- entity/         JPA entities and enums
|- exception/      Global exception handling
|- repository/     Spring Data repositories
|- security/       JWT utility and filter
|- service/        Business logic

src/main/resources
|- application.yaml
```

## Configuration

Current application settings are in [`src/main/resources/application.yaml`](/C:/Pranav/incidentmanager/src/main/resources/application.yaml).

The app is configured for PostgreSQL on:

- database: `incident_db`
- host: `localhost`
- port: `5432`

Current JPA behavior:

- `ddl-auto: update`
- SQL logging enabled

## Prerequisites

Before running the project, make sure you have:

- Java 17 installed
- PostgreSQL running locally
- a database named `incident_db`

## Running The Application

### 1. Create the database

```sql
CREATE DATABASE incident_db;
```

### 2. Update database credentials

Edit [`src/main/resources/application.yaml`](/C:/Pranav/incidentmanager/src/main/resources/application.yaml) with your local PostgreSQL username and password if needed.

### 3. Start the application

On Windows:

```powershell
.\mvnw.cmd spring-boot:run
```

On macOS/Linux:

```bash
./mvnw spring-boot:run
```

By default, Spring Boot will run on:

```text
http://localhost:8080
```

## Build And Test

Build the project:

```powershell
.\mvnw.cmd clean package
```

Run tests:

```powershell
.\mvnw.cmd test
```

Note: in the current environment, `test` is blocked by a local Maven repository permission error under `C:\Users\rachi\.m2\repository`, so test execution could not be fully verified here.

## API Overview

### Authentication

#### Login

`POST /auth/login`

Request body:

```json
{
  "email": "alice@example.com",
  "password": "secret123"
}
```

Response:

```text
<jwt-token>
```

### Users

#### Create user with role

`POST /users/{roleName}`

Example:

`POST /users/ENGINEER`

Request body:

```json
{
  "username": "alice",
  "email": "alice@example.com",
  "password": "secret123"
}
```

### Roles

#### Create role

`POST /roles`

```json
{
  "name": "ENGINEER",
  "description": "Handles incidents in progress"
}
```

#### List roles

`GET /roles`

### Teams

#### Create team

`POST /teams`

```json
{
  "name": "Network Operations"
}
```

#### List teams

`GET /teams`

#### Get team by id

`GET /teams/{id}`

### Cases

#### Create case

`POST /cases`

```json
{
  "title": "Email server down",
  "description": "Users cannot send or receive emails",
  "severity": "HIGH",
  "assignmentGroupId": 1
}
```

#### List cases

`GET /cases?page=0&size=5&sortBy=id`

#### Get case by id

`GET /cases/{id}`

#### Update case

`PUT /cases/{id}`

```json
{
  "title": "Email server degraded",
  "description": "Intermittent email delays",
  "severity": "MEDIUM",
  "assignmentGroupId": 1,
  "severityChangeReason": "Impact assessment corrected after service restoration"
}
```

#### Delete case

`DELETE /cases/{id}`

#### Update case status

`PUT /cases/{id}/status?status=IN_PROGRESS`

Allowed transitions:

- `OPEN -> IN_PROGRESS` by `ENGINEER`
- `IN_PROGRESS -> CLOSED` by `MANAGER`

#### Reassign case

`PUT /cases/{id}/reassign?teamId=2`

Only `MANAGER` can reassign a case.

#### Get case audit history

`GET /cases/{id}/audit`

#### Get case comments

`GET /cases/{id}/comments`

#### Add case comment or work note

`POST /cases/{id}/comments`

```json
{
  "type": "WORK_NOTE",
  "message": "Reached vendor support and waiting for upstream fix."
}
```

#### Get case notifications

`GET /cases/{id}/notifications`

#### Pause SLA

`PUT /cases/{id}/sla/pause`

```json
{
  "reason": "Waiting on external vendor response"
}
```

#### Resume SLA

`PUT /cases/{id}/sla/resume`

#### Get RCA

`GET /cases/{id}/rca`

#### Update RCA

`PUT /cases/{id}/rca`

```json
{
  "owner": "incident.manager@example.com",
  "interimSummary": "Initial analysis points to a failed upstream dependency.",
  "finalSummary": "Root cause was an expired certificate on the upstream gateway."
}
```

#### Get timeline

`GET /cases/{id}/timeline`

#### Declare major incident

`PUT /cases/{id}/major-incident/declare`

```json
{
  "reason": "Business-critical customer impact across multiple teams."
}
```

#### Resolve major incident

`PUT /cases/{id}/major-incident/resolve`

```json
{
  "reason": "War room closed after service restoration and stakeholder confirmation."
}
```

#### Assign case

`PUT /cases/{id}/assign`

```json
{
  "assigneeId": 9
}
```

#### Unassign case

`PUT /cases/{id}/unassign`

#### Search cases

`GET /cases/search?status=OPEN&severity=HIGH&teamId=3&majorIncident=true&keyword=kafka`

### Escalation Rules

These endpoints are intended for `ADMIN` users.

#### List escalation rules

`GET /escalation-rules`

#### Create escalation rule

`POST /escalation-rules`

```json
{
  "severity": "CRITICAL",
  "triggerType": "SLA_BREACHED",
  "recipient": "INCIDENT_MANAGER",
  "active": true,
  "description": "Escalate breached critical incidents"
}
```

### Approvals

#### List approvals for a case

`GET /approvals/cases/{caseId}`

#### Create approval request

`POST /approvals/cases/{caseId}`

```json
{
  "approvalType": "SEVERITY_DOWNGRADE",
  "reason": "Initial blast radius was overestimated; requesting controlled downgrade."
}
```

#### Approve request

`PUT /approvals/{id}/approve`

```json
{
  "decisionNote": "Approved after review of incident evidence."
}
```

#### Reject request

`PUT /approvals/{id}/reject`

```json
{
  "decisionNote": "Rejected because customer impact remains high."
}
```

### SLA Policies

These endpoints are intended for `ADMIN` users.

#### List SLA policies

`GET /sla-policies`

#### Create or update SLA policy

`POST /sla-policies`

```json
{
  "severity": "HIGH",
  "targetMinutes": 240,
  "warningThresholdPercent": 75,
  "active": true,
  "description": "S2 enterprise default"
}
```

### Notifications

These endpoints are intended for `ADMIN` users.

#### List all notifications

`GET /notifications`

### Dashboard

These endpoints are intended for `ADMIN` or `MANAGER` users.

#### Dashboard summary

`GET /dashboard/summary`

#### High severity open cases

`GET /dashboard/high-severity`

### Outbox Events

These endpoints are intended for `ADMIN` users.

#### List outbox events

`GET /outbox-events`

The response now includes `nextAttemptAt`, `retryCount`, and terminal failure visibility.

## Error Handling

The global exception handler returns plain-text error responses for:

- validation failures
- missing resources
- business-rule violations

Typical HTTP statuses used:

- `400 Bad Request`
- `404 Not Found`

## Current Caveats

- database credentials and JWT secrets now support environment variables, but the local defaults are still development/demo values and should be replaced by a secrets manager in production
- the test package contains a spelling mismatch (`incidentmanagaer`), though the test class still compiles
- the repository includes a generated `target/` directory, which is usually excluded from source control

## Suggested First-Time Setup Flow

1. Create roles such as `ADMIN`, `MANAGER`, `ENGINEER`, and `SERVICE_DESK`
2. Create one or more teams
3. Register users with the appropriate role
4. Log in to get a JWT
5. Call secured endpoints with the bearer token

## Main Source Files

- [`pom.xml`](/C:/Pranav/incidentmanager/pom.xml)
- [`src/main/resources/application.yaml`](/C:/Pranav/incidentmanager/src/main/resources/application.yaml)
- [`src/main/java/com/pranav/incidentmanager/config/SecurityConfig.java`](/C:/Pranav/incidentmanager/src/main/java/com/pranav/incidentmanager/config/SecurityConfig.java)
- [`src/main/java/com/pranav/incidentmanager/controller/AuthController.java`](/C:/Pranav/incidentmanager/src/main/java/com/pranav/incidentmanager/controller/AuthController.java)
- [`src/main/java/com/pranav/incidentmanager/controller/CaseController.java`](/C:/Pranav/incidentmanager/src/main/java/com/pranav/incidentmanager/controller/CaseController.java)
- [`src/main/java/com/pranav/incidentmanager/service/CaseService.java`](/C:/Pranav/incidentmanager/src/main/java/com/pranav/incidentmanager/service/CaseService.java)
- [`src/main/java/com/pranav/incidentmanager/controller/SlaPolicyController.java`](/C:/Pranav/incidentmanager/src/main/java/com/pranav/incidentmanager/controller/SlaPolicyController.java)
- [`src/main/java/com/pranav/incidentmanager/service/SlaPolicyService.java`](/C:/Pranav/incidentmanager/src/main/java/com/pranav/incidentmanager/service/SlaPolicyService.java)
- [`src/main/java/com/pranav/incidentmanager/service/CaseAuditService.java`](/C:/Pranav/incidentmanager/src/main/java/com/pranav/incidentmanager/service/CaseAuditService.java)
