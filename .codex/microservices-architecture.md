# Microservice Architecture

## Goal

Evolve the current enterprise IMS monolith into a set of bounded-context services without losing the operational behavior already implemented.

## Recommended Service Boundaries

### 1. Incident Service

Owns:

- incident/case lifecycle
- assignment
- comments and work notes
- timeline aggregation input events
- major incident state
- approval request initiation
- outbox event production

Current monolith packages that map here:

- `controller/CaseController`
- `service/CaseService`
- `service/CaseCommentService`
- `service/CaseTimelineService`
- `service/CaseRcaService`
- `entity/Case*`

### 2. SLA Service

Owns:

- SLA policy configuration
- due-time calculation
- pause/resume accounting
- SLA monitoring and breach evaluation
- SLA-owned event production through a local outbox
- escalation trigger evaluation
- operational SLA projections and severity-level SLA views
- idempotent event consumption and stale-event rejection for SLA projections

Current monolith packages that map here:

- `service/SlaService`
- `service/SlaPolicyService`
- `service/SlaMonitoringService`
- `service/EscalationRuleService`
- `service/EscalationService`

### 3. Notification Service

Owns:

- event-driven notifications
- recipient routing
- escalation delivery
- delivery retries, failures, and dead-letter handling
- channel integrations such as email, Slack, Teams, webhook
- operational notification read endpoints and retry controls
- duplicate-event protection so the same incident event does not create repeated notifications
- consumption of SLA-owned events such as `SLA_AT_RISK` and `SLA_BREACHED`

Current monolith packages that map here:

- `service/NotificationService`
- `entity/NotificationEvent*`

### 4. Reporting Service

Owns:

- dashboard projections
- MTTA/MTTR analytics
- breach trends
- read-model materialization
- saved filters and export APIs later
- operational query endpoints over projected incident data
- replay-safe projection updates so late events do not overwrite newer reporting state

Current monolith packages that map here:

- `service/DashboardService`

### 5. Identity/Access Service

Owns:

- users
- roles
- teams
- authentication and token issuance later

Current monolith packages that map here:

- `controller/AuthController`
- `controller/UserController`
- `controller/RoleController`
- `controller/TeamController`
- `service/UserService`
- `service/RoleService`
- `service/TeamService`

### 6. API Gateway / BFF

Owns:

- client-facing routing
- request shaping for UI/API clients
- correlation ID propagation to downstream services
- JWT validation for `/gateway/**` routes
- route-level authorization for sensitive gateway actions
- Authorization header forwarding to preserve downstream security checks while migration continues
- internal service token propagation to extracted services through `X-Internal-Service-Token`
- lightweight per-client rate limiting for `/gateway/**`
- lightweight downstream circuit breaker protection for proxied calls
- Prometheus-compatible actuator metrics for local distributed observability
- custom operational metrics for incident creation, outbox publishing, and gateway downstream traffic
- future distributed rate limiting, request limits, and OpenAPI aggregation
- downstream timeout enforcement and normalized gateway error responses

Current extracted service:

- `services/api-gateway`

## Migration Order

### Phase 1

- keep the monolith as the system of record
- stabilize Kafka contracts
- expand outbox usage for all major workflows
- move notification handling to an extracted service first

### Phase 2

- extract reporting as a projection/read-model service
- let reporting consume Kafka events instead of reading incident DB tables

### Phase 3

- extract SLA service after event contracts for lifecycle changes are stable
- current repo status: `sla-service` consumes incident events, maintains SLA projections, and emits SLA-owned status events through its own outbox

### Phase 4

- extract identity/access only if operationally justified

### Phase 5

- introduce a dedicated API gateway/BFF so clients stop depending on monolith-owned `/platform/**` proxy endpoints
- current repo status: lightweight `api-gateway` exists and proxies reporting, notification, SLA, and selected incident reads behind gateway-side JWT validation
- Docker Compose can run the current distributed stack locally with the gateway on `127.0.0.1:18090` and Kafka exposed externally on `localhost:39092`
- the latest smoke path verified unauthenticated gateway rejection, login, authenticated incident create from the monolith, outbox publish to Kafka, and projection updates in reporting/SLA services

## Database Ownership

### Incident DB

Own tables:

- `cases`
- `case_comments`
- `case_rca`
- `case_audit_logs`
- `approval_requests`
- `outbox_events`

### SLA DB

Own tables:

- `sla_policies`
- `escalation_rules`
- `escalation_executions`
- `sla_policy_projections`
- `incident_sla_projections`
- `sla_outbox_events`

### Notification DB

Own tables:

- `notification_events`
- future delivery tables
- future channel configuration tables

### Reporting DB

Own tables:

- materialized read models
- dashboard aggregates
- trend snapshots

## Kafka Event Contract Direction

Shared schemas now live under `contracts/incident-events`, and consumers should reject unsupported schema versions rather than silently projecting bad payloads.

Core topics:

- `incident-events`
- `incident-events-dlq`
- `sla-events`

Recommended future topics:

- `notification-events`
- `reporting-events`

Recommended event families:

- `CASE_CREATED`
- `CASE_UPDATED`
- `CASE_STATUS_CHANGED`
- `CASE_ASSIGNED`
- `CASE_UNASSIGNED`
- `CASE_REASSIGNED`
- `SLA_PAUSED`
- `SLA_RESUMED`
- `SLA_STATUS_CHANGED`
- `SLA_AT_RISK`
- `SLA_BREACHED`
- `SLA_PAUSED`
- `SLA_MET`
- `MAJOR_INCIDENT_DECLARED`
- `MAJOR_INCIDENT_RESOLVED`
- `ESCALATION_TRIGGERED`
- `APPROVAL_REQUESTED`
- `APPROVAL_APPROVED`
- `APPROVAL_REJECTED`

Current envelope metadata:

- `schemaVersion`
- `producer`
- `aggregateType`

## Transaction Boundary Guidance

- writes remain local and transactional within a service boundary
- publish integration events through outbox, not direct cross-service writes
- consumers update their own storage asynchronously
- cross-service consistency should be eventual, not synchronous

## Observability Direction

- propagate correlation IDs from edge request to event payload to downstream services
- expose actuator-based health and readiness endpoints per service
- use consistent log patterns so multi-service incident traces are easier to reconstruct

## Edge Routing Direction

- keep the monolith focused on incident write workflows while extraction is in progress
- expose extracted read services through edge-style gateway endpoints first
- gradually shift clients from legacy monolith read endpoints to `/platform/**`

## Immediate Next Extraction

The best first extracted service is `notification-service` because:

- it is already event-driven in nature
- it has clear boundaries
- it depends on incident events rather than owning incident state
- failure isolation matters
- it is a natural place for future external integrations
