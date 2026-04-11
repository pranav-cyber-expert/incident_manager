# Project Question Bank

This question bank is designed so that if you can answer these clearly, you can handle most project-based SDE2 interview questions on this Incident Manager system, and a good portion of SDE3-style follow-ups.

Use it in order:

1. basics
2. code and framework understanding
3. system design and architecture
4. failure/scaling/tradeoff questions
5. product and scenario questions

## Section 1: Basics

### Q1. What is this project?

Answer:
This is an enterprise Incident Management System built with Spring Boot. It started as a modular monolith and is evolving into an event-driven microservice architecture. The monolith still owns transactional incident writes, while extracted services handle notification, reporting, and SLA projections through Kafka events.

### Q2. What problem does it solve?

Answer:
It helps organizations manage operational incidents end to end: creation, assignment, status transitions, SLA tracking, escalation, RCA, approvals, notifications, and operational reporting.

### Q3. Who are the main users of the system?

Answer:
- `SERVICE_DESK` creates incidents
- `ENGINEER` works incidents
- `MANAGER` closes/reassigns or approves controlled actions
- `ADMIN` manages platform-level configuration like teams, roles, and SLA policies

### Q4. What is the core domain object?

Answer:
The core domain object is `Case`, which represents an incident. It holds severity, status, team ownership, assignee, SLA state, major incident flags, timestamps, and links to RCA, comments, audit, and notifications.

### Q5. Why did you keep `severity` and not introduce a separate `priority`?

Answer:
In mature ITSM systems they can differ, but in this project I intentionally kept one operational field to reduce ambiguity and complexity. `severity` directly drives SLA, escalation, and major incident handling.

## Section 2: Tech Stack

### Q6. Why Spring Boot?

Answer:
It gave fast productivity for REST APIs, dependency injection, JPA, scheduling, validation, security, and actuator support, which were all useful for enterprise workflow development.

### Q7. Why PostgreSQL?

Answer:
It’s reliable, widely used in enterprise systems, works well with Spring Data JPA, and is a good fit for transactional incident workflows and read-model projection storage.

### Q8. Why Kafka?

Answer:
Kafka is the event backbone for service decoupling. It lets the monolith publish incident events asynchronously while downstream services build their own projections and delivery workflows independently.

### Q9. Why JPA/Hibernate?

Answer:
It speeds up entity mapping and repository-based persistence for the transactional parts of the system, while still allowing custom queries where needed.

### Q10. Why use Actuator?

Answer:
To expose health and readiness endpoints for runtime monitoring and service operations, especially important once multiple services exist.

## Section 3: Monolith Design

### Q11. Why didn’t you start directly with microservices?

Answer:
Starting with microservices would have increased operational complexity before the business workflows were stable. I first built the workflows in a modular monolith, then extracted read/projection services once the boundaries became clearer.

### Q12. What does the monolith still own today?

Answer:
It owns incident writes, business rules, auth/security, teams/roles/users, comments, RCA, approvals, major incident actions, and outbox event creation.

### Q13. What is the most important class in the monolith?

Answer:
`CaseService` is the core business orchestrator. It enforces incident lifecycle rules and coordinates SLA updates, audit, comments, RCA, notifications, and event creation.

### Q14. Why is `CaseService` a service-layer rule engine rather than only controller logic?

Answer:
Because business rules must remain consistent regardless of how the API is called. Controllers should stay thin while service classes enforce domain invariants centrally.

### Q15. What are the main workflow rules in the incident lifecycle?

Answer:
- new cases start as `OPEN`
- only `ENGINEER` can move `OPEN -> IN_PROGRESS`
- only `MANAGER` can move `IN_PROGRESS -> CLOSED`
- only `MANAGER` can reassign a case
- closed cases cannot be modified or reassigned

## Section 4: Java And Code Quality

### Q16. How did you try to keep the code maintainable?

Answer:
By keeping controllers thin, separating services by domain concern, using DTOs for request/response boundaries, and gradually moving projection logic into extracted services rather than centralizing everything in the monolith.

### Q17. Where do SOLID principles show up in the project?

Answer:
- SRP: different services handle case lifecycle, SLA policy, reporting projection, notification projection
- DIP: dependencies are injected through constructors
- OCP: event-driven extensions let downstream behavior grow without changing the core write path as much

### Q18. Where would Builder or Factory patterns make sense here?

Answer:
Factories fit event payload creation and channel-based notification behavior. Builders fit large DTO/entity construction where many optional fields make constructors hard to read and easy to misuse.

### Q19. What are the biggest Java code risks in this repo?

Answer:
- service-class growth
- duplicated business logic during migration
- time-sensitive logic using `LocalDateTime.now()` directly
- broad `findAll()` usage in some projection services as data volume grows

### Q20. How do you think about memory leaks in a Java backend like this?

Answer:
I look for unbounded collections, retained large payloads, mutable static state, scheduler loops that accumulate work, and async paths that keep references alive longer than needed.

## Section 5: Spring Boot And Security

### Q21. How does authentication work?

Answer:
The system uses JWT-based authentication. Login returns a token, and secured endpoints require `Authorization: Bearer <token>`.

### Q22. What are the limitations of the current auth model?

Answer:
The JWT secret is now environment-driven and shared between the incident manager and gateway for local Compose runs. The remaining limitation is that the local default is still a development/demo secret; production should use an identity provider, key rotation, and secret injection through a platform secret manager.

### Q23. Why are service-layer authorization checks still needed if Spring Security exists?

Answer:
Endpoint authorization and business-rule authorization are different. Spring Security controls who can reach an endpoint; service-layer checks enforce workflow-specific rules like valid status transitions or severity downgrade restrictions.

### Q24. How would you improve security for production?

Answer:
- externalize secrets
- persist signing keys or use a proper identity provider
- tighten public registration flow
- add audit and stronger role/permission modeling
- eventually support SSO/OAuth2

## Section 6: SLA

### Q25. How is SLA modeled today?

Answer:
SLA is driven by `severity`. The system stores target minutes, due time, pause state, total paused minutes, and a computed SLA status like `ON_TRACK`, `AT_RISK`, `BREACHED`, `PAUSED`, or `MET`.

### Q26. What are the default SLA targets?

Answer:
- `CRITICAL`: 60 minutes
- `HIGH`: 240 minutes
- `MEDIUM`: 1440 minutes
- `LOW`: 7200 minutes

### Q27. Why store `slaDueAt` on the incident instead of computing it every time?

Answer:
Because it simplifies operational queries and lets the system search/sort on deadlines directly without recalculating from scratch for every request.

### Q28. How does pause/resume work?

Answer:
Pause sets `slaPausedAt` and a reason, and marks the incident `PAUSED`. Resume computes paused duration, adds it to total paused minutes, shifts `slaDueAt`, clears pause fields, and recalculates SLA state.

### Q29. What are the main risks in SLA code?

Answer:
- incorrect time math
- inconsistent pause/resume handling
- recalculation drift between monolith and extracted SLA service
- scheduler inefficiency at scale

### Q30. Why was an extracted `sla-service` introduced if the monolith still computes SLA?

Answer:
It’s an incremental extraction step. The monolith remains the write truth today, but `sla-service` now owns projection-oriented SLA views and policy sync groundwork, which prepares us for cleaner future ownership transfer.

## Section 7: Notifications

### Q31. What is the role of `notification-service`?

Answer:
It consumes incident events and builds notification delivery state. It tracks pending, retry, sent, failed, and dead-letter notification records and exposes operational read endpoints.

### Q32. Why not send email or webhook directly in the monolith request flow?

Answer:
That would couple core incident writes to external delivery behavior and make failures harder to isolate. The extracted notification service is a better place for eventual, retryable delivery logic.

### Q33. How does retry work in notifications?

Answer:
Failed deliveries move to `RETRY`, get a `nextAttemptAt`, and are retried with backoff. After max retries they move to `DEAD_LETTER`.

### Q34. What production improvements would you add next to notifications?

Answer:
- idempotency keys
- real channel adapters
- DLQ operational tooling
- delivery metrics
- channel-specific error classification

## Section 8: Reporting

### Q35. Why was reporting extracted early?

Answer:
Reporting is naturally projection-based and can tolerate eventual consistency, so it is a low-risk, high-value service to extract.

### Q36. What does `reporting-service` own?

Answer:
It owns incident projections used for dashboard-style reads, including high-severity views, team summaries, severity summaries, and filtered incident queries.

### Q37. Why is eventual consistency acceptable for reporting?

Answer:
A short lag in dashboards is usually acceptable, unlike core incident writes where correctness must be immediate and transactional.

## Section 9: Outbox And Kafka

### Q38. What problem does the outbox pattern solve?

Answer:
It prevents write/event drift. Incident data and event capture are persisted together, then Kafka publish happens asynchronously and can be retried.

### Q39. Why not publish directly to Kafka inside the request transaction?

Answer:
Because it mixes network reliability with user-facing write latency and risks a state where DB changes succeed but events are lost.

### Q40. How do downstream services stay in sync?

Answer:
They consume Kafka events and update their own local projections. This means cross-service consistency is eventual, not synchronous.

### Q41. What fields are in the event envelope?

Answer:
Key metadata includes:
- `schemaVersion`
- `producer`
- `correlationId`
- `aggregateType`

The payload also includes incident business fields like severity, status, SLA values, assignee/team, timestamps, and major incident flags.

### Q42. Why add `correlationId`?

Answer:
To trace one business request across the monolith, Kafka publishing, and downstream service processing using a shared identifier.

## Section 10: Microservices

### Q43. What services exist today?

Answer:
- monolith incident manager
- `notification-service`
- `reporting-service`
- `sla-service`

### Q44. Is this already a fully completed microservice architecture?

Answer:
No. It is a transitional architecture. The monolith still owns transactional writes, while extracted services own growing read/projection responsibilities and some domain-specific behavior.

### Q45. Why is that still a good design story in interviews?

Answer:
Because it shows realistic architecture evolution. Many real systems move from modular monoliths to service boundaries gradually, not in one rewrite.

### Q46. What would you extract next?

Answer:
Likely identity/access only if justified, or a proper gateway/BFF layer. Another strong option is moving more full notification and SLA ownership away from the monolith.

### Q47. What makes a service boundary "good" here?

Answer:
A good boundary owns its own storage, can evolve its own logic independently, and mostly depends on events or APIs instead of directly sharing write-side data.

## Section 11: Consistency, Concurrency, Reliability

### Q48. Why use optimistic locking?

Answer:
To prevent silent lost updates without introducing heavyweight pessimistic locking for user-driven workflows.

### Q49. Where is optimistic locking used?

Answer:
On important write models such as `Case`, `SlaPolicy`, and `CaseRca`.

### Q50. What happens on conflicting updates?

Answer:
One update succeeds, and the conflicting one fails with `409 Conflict`, which forces the caller to reload and retry.

### Q51. What failure modes did you consider in the event path?

Answer:
- outbox publish failure
- consumer lag
- malformed or unsupported event schema
- notification retry exhaustion
- stale projection data

### Q52. How did you improve observability?

Answer:
By adding correlation ID propagation, structured log patterns, and Actuator health/readiness endpoints across all services.

## Section 12: Databases And Query Design

### Q53. Why separate databases per extracted service?

Answer:
Because database ownership is part of service ownership. Each service should persist its own model and avoid tight coupling to other services’ tables.

### Q54. What database ownership model do you aim for?

Answer:
- incident DB for incident writes
- notification DB for delivery state
- reporting DB for dashboards/projections
- SLA DB for policy and incident-SLA projections

### Q55. What query risks exist today?

Answer:
Some services still use broad `findAll()` patterns, which are fine at smaller scale but will need pagination, filtering, better indexing, or scheduled chunking as data grows.

## Section 13: Product And Operations

### Q56. Why are approvals part of this system?

Answer:
Because some actions are controlled operational decisions, such as severity downgrade or major incident resolution, and enterprises need auditability around them.

### Q57. Why is RCA part of the platform?

Answer:
Because incident management doesn’t stop at restoration. Enterprises need interim and final RCA to capture learning, accountability, and post-incident process improvements.

### Q58. What makes something a major incident here?

Answer:
A major incident is explicitly declared when impact justifies higher operational handling. The system tracks flags, timestamps, and in some cases promotes lower severity to `HIGH`.

## Section 14: Testing Strategy

### Q59. What tests did you prioritize?

Answer:
I prioritized tests around:
- incident business rules
- SLA status computation
- event envelope metadata like correlation IDs
- application context boot verification

### Q60. Why not start with full integration tests everywhere?

Answer:
Because targeted tests around the highest-risk business paths provide better feedback early. Full distributed integration suites are valuable, but they come after the critical workflow rules are stabilized.

### Q61. What verification did you actually run?

Answer:
- focused JUnit tests for `CaseService`
- focused JUnit tests for `SlaService`
- focused JUnit tests for `IncidentEventPayloadFactory`
- Spring Boot context load test
- service compiles for monolith plus extracted services

## Section 15: Scenario-Based Questions

### Q62. Walk me through `POST /cases` end to end.

Answer:
The monolith validates auth and role, creates the incident with initial SLA state, writes the incident and outbox event, then Kafka publishes that event asynchronously. Reporting, notification, and SLA services consume the event and update their own projections.

### Q63. What happens if Kafka is down when an incident is created?

Answer:
The incident write can still succeed because the outbox event is stored locally. Publication will fail and retry later, so downstream projections may lag, but write truth is preserved.

### Q64. What happens if a consumer is down for 30 minutes?

Answer:
Kafka retains the messages, so once the consumer comes back it can catch up from lag. During downtime, projections are stale but the write system remains correct.

### Q65. What happens if two managers edit the same incident?

Answer:
Optimistic locking prevents silent overwrite. The second conflicting update should fail with `409 Conflict`.

### Q66. What happens if an incident is paused and resumed multiple times?

Answer:
The system accumulates paused duration in `totalPausedMinutes`, shifts due time on each resume, and recalculates SLA state using the updated timeline.

### Q67. What happens if notification delivery repeatedly fails?

Answer:
The notification record moves through retry states with backoff and eventually reaches `DEAD_LETTER`, where it can be reviewed or retried manually.

## Section 16: Tradeoff Questions

### Q68. Why not use synchronous REST calls between services for every update?

Answer:
That would tightly couple write paths to downstream availability and increase latency/failure propagation. Kafka-based async propagation is more resilient for projections.

### Q69. Why keep the monolith as an edge proxy right now?

Answer:
Because it lets clients move gradually to extracted services without forcing a big-bang routing change. It also centralizes access while the architecture is still evolving.

### Q70. What are the downsides of this transitional model?

Answer:
- some logic exists in both monolith and extracted services
- architectural ownership is not fully settled
- consistency reasoning is more complex than a pure monolith
- full-service autonomy is not there yet

### Q71. Why is that acceptable anyway?

Answer:
Because it reduces migration risk while preserving working business behavior. It’s a practical evolution strategy rather than an idealized rewrite.

## Section 17: Advanced SDE2/SDE3 Follow-Ups

### Q72. How would you partition Kafka topics here?

Answer:
By `caseId` or incident aggregate key, so ordering for a given incident remains stable while still allowing horizontal scale across partitions.

### Q73. How would you make consumers idempotent?

Answer:
Use event IDs or deterministic upsert logic, guard against duplicate processing, and make projection updates safe under replay.

### Q74. How would you improve schema governance?

Answer:
Introduce stronger contract versioning, compatibility checks, contract tests, and ideally a schema registry or equivalent governance process.

### Q75. How would you scale scheduler-heavy logic like SLA recomputation?

Answer:
Move from full scans to bounded batches, deadline-based queries, or timer/event-driven reevaluation. Also partition work and avoid every instance doing the same scan.

### Q76. How would you introduce distributed tracing later?

Answer:
Propagate correlation or trace IDs through HTTP and Kafka, add OpenTelemetry instrumentation, and export traces/metrics to a monitoring backend.

### Q77. How would you improve production readiness further?

Answer:
- externalized secrets
- stronger config management
- structured metrics
- distributed tracing
- DLQ monitoring
- contract tests
- paging/indexing strategy
- proper CI integration suite

### Q78. How would you explain this project in one strong interview paragraph?

Answer:
I built an incident management platform in Spring Boot that started as a modular monolith and evolved into an event-driven architecture. The monolith still owns transactional incident writes and enforces workflow rules, while Kafka-backed notification, reporting, and SLA services build independent projections and operational views. I used an outbox pattern for reliable event capture, optimistic locking for safe concurrent updates, and added observability with correlation IDs, health probes, and structured logging to make the system more production-oriented.

## Section 19: Migrations And Local Distributed Runtime

### Q79. Why did you add Flyway?

Answer:
Flyway makes database schema changes explicit, repeatable, and reviewable. It is safer than relying on Hibernate `ddl-auto=update`, especially when multiple environments and services exist.

### Q80. Why switch from `ddl-auto=update` to `ddl-auto=validate`?

Answer:
`update` lets Hibernate mutate the schema automatically, which is convenient early but risky for production. `validate` makes Hibernate verify the schema matches the entity model while Flyway owns actual schema changes.

### Q81. What does a `V1__...sql` migration represent?

Answer:
It is the first versioned schema migration for a service. Flyway runs migrations in order and records which ones have already run in a schema history table.

### Q82. Why does each extracted service have its own migration folder?

Answer:
Each service owns its own database schema. Keeping migrations inside each service reinforces service ownership and prevents one service from managing another service's tables.

### Q83. Why add Docker Compose?

Answer:
Docker Compose gives a repeatable local distributed runtime. It can start PostgreSQL, Kafka, the monolith, and extracted services with consistent ports and environment variables.

### Q84. Why use environment variables in `application.yaml`?

Answer:
Environment variables let the same app run locally, in Docker, or in CI without changing code. For example, the database host is `localhost` on the host machine but `postgres` inside Docker Compose.

### Q85. What is the difference between `localhost:9092` and `kafka:9092`?

Answer:
`localhost:9092` is used when the app runs on the host machine and Kafka exposes a host port. `kafka:9092` is used inside Docker Compose, where services reach Kafka by container service name.

### Q86. What is one risk with initial migrations?

Answer:
If a migration does not match the JPA entity model, `ddl-auto=validate` will fail application startup. That is useful because it catches schema drift early.

### Q87. How would you handle migrations in production?

Answer:
I would review migrations, run them in CI/staging first, avoid destructive changes without a rollout plan, and coordinate backward-compatible schema changes with application deployment.

### Q88. How does this improve the interview story?

Answer:
It shows that the project is not only feature-focused. It also covers production-readiness concerns like schema governance, environment-based config, and repeatable local distributed setup.

## Section 20: Notification Adapter Design

### Q89. Why introduce notification delivery adapters?

Answer:
Adapters separate channel-specific delivery logic from the notification workflow. The service can decide when to retry or mark dead-letter, while each adapter owns how to deliver through in-app, email, or webhook channels.

### Q90. Which design principle does this improve?

Answer:
It improves Single Responsibility Principle and Open/Closed Principle. `NotificationProjectionService` no longer needs to know delivery details, and new channels can be added by implementing another adapter.

### Q91. Which design pattern does this resemble?

Answer:
It resembles the Strategy pattern. Each channel adapter is a strategy for delivering a notification through a specific channel, and the router selects the right strategy at runtime.

### Q92. Why not put email and webhook logic directly inside `NotificationProjectionService`?

Answer:
That would make the service grow too large and mix workflow state with external delivery details. Keeping adapters separate makes the code easier to test and extend.

### Q93. Why keep email simulated by default?

Answer:
Because provider credentials and SMTP setup are environment-specific. Simulated delivery lets local development and tests run safely without sending real emails.

### Q94. What happens if webhook delivery fails?

Answer:
The adapter throws an exception, the notification workflow records the failure, increments retry count, schedules a backoff retry, and eventually moves the record to dead-letter if failures continue.

### Q95. How would you add Slack or Teams delivery?

Answer:
Add a new channel enum if needed, create a new delivery adapter, configure endpoint/secrets through environment variables, and let the delivery router select it by channel.

## Section 21: Reporting Analytics

### Q96. What is MTTA?

Answer:
MTTA means Mean Time To Acknowledge. In this project, it is calculated from incident creation time to acknowledgement time for incidents that have an acknowledgement timestamp.

### Q97. What is MTTR?

Answer:
MTTR means Mean Time To Resolve. In this project, it is calculated from incident creation time to resolved time, falling back to closed time when resolved time is not available.

### Q98. Why do MTTA and MTTR belong in `reporting-service`?

Answer:
They are read-side analytics derived from incident lifecycle events. Keeping them in reporting avoids overloading the incident write service with dashboard-style calculations.

### Q99. Why did the event contract need `acknowledgedAt` and `resolvedAt`?

Answer:
Reporting cannot calculate MTTA or MTTR accurately from only created and closed timestamps. It needs acknowledgement and resolution timestamps in the event stream to build the read model independently.

### Q100. What is breach rate?

Answer:
Breach rate is the percentage of projected incidents whose SLA status is `BREACHED`. It helps managers understand whether teams are meeting SLA commitments.

### Q101. What is major incident rate?

Answer:
Major incident rate is the percentage of incidents marked as major incidents. It helps track high-impact operational load over time.

### Q102. Why should analytics ignore missing timestamps?

Answer:
Including missing timestamps as zero would make averages misleading. The reporting service averages only incidents that have the required lifecycle timestamps for that metric.

## Section 22: SLA-Owned Events

### Q103. Why should `sla-service` publish SLA domain events?

Answer:
SLA transitions like `AT_RISK`, `BREACHED`, `PAUSED`, and `MET` are SLA-domain facts. If `sla-service` owns breach evaluation, it should publish those facts so notification, reporting, and future automation can react without depending on the incident write service.

### Q104. Why use an SLA outbox instead of publishing directly from the scheduler?

Answer:
Direct publishing can lose events if the database update succeeds but Kafka is unavailable. The SLA outbox stores the event in the SLA database first, then retries asynchronous publishing until Kafka acknowledges it or the event reaches dead-letter.

### Q105. Why key SLA events by `caseId`?

Answer:
Keying by `caseId` keeps events for the same incident on the same Kafka partition, which preserves per-incident ordering for consumers.

### Q106. What is an example of an SLA event payload?

Answer:
An SLA event contains schema version, producer, event ID, case ID, previous SLA status, current SLA status, due time, severity, assignee/team context, occurrence time, and correlation ID.

### Q107. What is the tradeoff of moving SLA breach detection out of the monolith?

Answer:
The monolith becomes simpler and SLA logic can scale independently, but the system becomes eventually consistent. Consumers must handle slight delays, retries, duplicate events, and out-of-order events.

## Section 23: API Gateway / BFF

### Q108. Why introduce an API gateway/BFF service?

Answer:
It gives clients one cleaner entry point instead of making them know every downstream service. It also moves edge responsibilities like routing, request shaping, correlation ID propagation, and future authentication/rate limiting out of the monolith.

### Q109. Why not keep using the monolith `/platform/**` endpoints forever?

Answer:
Those endpoints are useful during migration, but they keep the monolith acting as an edge gateway. A dedicated gateway makes the architecture cleaner because the monolith can focus on incident writes while the gateway handles client-facing aggregation and routing.

### Q110. What does the current gateway proxy?

Answer:
It proxies reporting reads, notification reads and retry operations, SLA reads and policy upserts, and selected incident search reads from the current incident write owner.

### Q111. What should be added to the gateway later?

Answer:
Request/response shaping, OpenAPI aggregation, stronger service-to-service authentication, distributed rate limiting, richer circuit breaker policies, and identity-provider integration such as JWKS/OAuth2. The gateway already has JWT validation, route-level authorization for sensitive actions, downstream timeouts, lightweight in-memory rate limiting, lightweight circuit breaker protection, and normalized downstream errors.

### Q112. Why should a gateway have downstream timeouts?

Answer:
Without timeouts, a slow downstream service can tie up gateway threads and make the whole edge layer unstable. Timeouts fail fast and let clients receive a controlled error instead of waiting indefinitely.

### Q113. Why normalize downstream errors?

Answer:
It gives clients a predictable response shape and hides raw internal exception details. It also makes debugging easier because the response includes a correlation ID.

### Q114. Why does the gateway forward the `Authorization` header?

Answer:
The gateway now validates JWTs for `/gateway/**`, but it still forwards the token so downstream services that already enforce security, especially the incident write owner, can keep their existing checks during migration. This avoids a risky big-bang security rewrite.

### Q115. Is forwarding the token enough for a production gateway?

Answer:
No. Forwarding is only one part of the design. A production gateway should validate tokens, enforce route-level authorization, avoid forwarding unnecessary sensitive headers, use service-to-service authentication internally, and integrate with a proper identity provider or JWKS setup.

### Q116. Why did the project need `spring-boot-starter-flyway` in Spring Boot 4?

Answer:
Spring Boot 4 modularized auto-configuration. Adding only `flyway-core` provides the Flyway library, but not necessarily the Boot auto-configuration module that runs migrations automatically. `spring-boot-starter-flyway` is the correct dependency for letting Boot run Flyway before Hibernate validation.

### Q117. Why did the project need `spring-boot-starter-kafka` instead of only `spring-kafka`?

Answer:
`spring-kafka` gives access to Kafka APIs, but the starter pulls in the Spring Boot Kafka auto-configuration module. Without that module, runtime beans such as `KafkaTemplate` may not be created automatically.

### Q118. Why seed demo users with Flyway?

Answer:
The Docker Compose stack needs repeatable local credentials for smoke testing. Seeding demo roles, teams, and users through Flyway makes fresh databases usable without manual SQL steps while keeping the data versioned and reviewable.

### Q119. What did the latest Compose smoke test prove?

Answer:
It proved the full local distributed path: the gateway rejects unauthenticated requests, the user logs in, creates an incident, the monolith stores the case and outbox event, Kafka receives `CASE_CREATED`, and reporting/SLA services consume the event and update their projections. The repeatable script is `scripts/compose-smoke.ps1`.

### Q120. Why use `127.0.0.1` instead of `localhost` in the Windows smoke commands?

Answer:
On some Windows setups, `localhost` may resolve through IPv6 or behave differently with Docker port forwarding. Using `127.0.0.1` forces IPv4 and gave reliable host-to-container HTTP calls in this project.

### Q121. Why add rate limiting at the gateway?

Answer:
The gateway is the first service clients hit, so it is a natural place to protect downstream services from accidental request floods or simple abuse. In this project the limiter is intentionally lightweight and in-memory, which is useful for local/demo hardening but would need a distributed store or gateway product in a multi-instance production deployment.

### Q122. Why add a circuit breaker around gateway downstream calls?

Answer:
A circuit breaker prevents the gateway from repeatedly calling a failing downstream service after repeated failures. It lets the gateway fail fast for a short period, protects threads from piling up behind a bad dependency, and gives the failing service time to recover.

### Q123. What is the limitation of the current circuit breaker implementation?

Answer:
It is in-memory and service-local, so each gateway instance would have its own circuit state. That is acceptable for this learning/demo phase, but a production system would usually use a mature resilience library or gateway platform with metrics, half-open probes, and richer policies.

### Q124. What does the lightweight event contract test prove?

Answer:
It proves that the incident event producer still emits all fields marked as required in the shared `incident-event.schema.json` contract, including envelope fields like `schemaVersion`, `producer`, `eventId`, and `correlationId`. It is not a full schema-registry setup, but it is a useful guardrail against accidental contract drift.

### Q125. Why add an internal service token between the gateway and extracted services?

Answer:
It prevents direct unauthenticated HTTP access to extracted read services in the local distributed setup. The gateway is the intended client entry point, so it adds `X-Internal-Service-Token` when calling notification, reporting, and SLA services. This is a pragmatic migration step, not a final replacement for mTLS or a service mesh.

### Q126. Why keep actuator health endpoints open?

Answer:
Health endpoints need to be reachable by Docker Compose, load balancers, and orchestration tooling without requiring application credentials. The services still protect their business APIs while allowing `/actuator/**` health checks to stay operational.

### Q127. Why expose `/actuator/prometheus` in this project?

Answer:
It gives the distributed system a standard metrics surface without adding a lot of custom plumbing. Prometheus can scrape JVM, HTTP, and Spring metrics from every service, which makes the platform easier to observe and easier to explain in interviews.

### Q128. Why add Prometheus to Docker Compose?

Answer:
Because observability becomes real only when the metrics are actually collected somewhere. Running Prometheus locally proves the services are not only exposing metrics, but that the distributed stack can be scraped end to end on another machine with one Compose command.

### Q129. Which custom metrics matter most in this project?

Answer:
The most useful custom metrics are the ones that align with important workflows and stay low-cardinality. In this project that means incident creation rate, outbox publish success/failure, and gateway downstream request latency/success rate. These tell us whether business traffic is flowing, whether events are leaving the write service reliably, and whether the distributed read path is healthy.

## Section 24: Self-Check Prompts

If you can answer these without looking at the code, you're in strong shape:

- can I explain why the outbox exists
- can I explain why reporting was extracted first
- can I explain the difference between write truth and projections
- can I explain how pause/resume changes SLA deadlines
- can I explain why optimistic locking matters here
- can I explain the notification retry lifecycle
- can I explain the migration strategy honestly, without overselling it
- can I walk through one full incident from request to Kafka to downstream services

