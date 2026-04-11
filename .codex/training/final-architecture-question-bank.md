# Final Architecture Question Bank

Use this when you want to present the project as the distributed-system architecture it is evolving toward.

Important rule for interviews:

- do not claim everything is already fully extracted if it is not
- do explain the target architecture, current state, migration path, and why that path is intentional

## 1. Final Architecture Story

### Q1. If this project reaches its target state, what will the architecture be?

Answer:
The target state is an event-driven distributed Incident Management platform with separate incident, notification, reporting, SLA, and identity/access boundaries. Each service owns its own database, consumes or emits Kafka events as needed, and exposes APIs for its domain. The write path is isolated from projection-heavy read paths.

### Q2. What is the write system in the final architecture?

Answer:
The final write system should be `incident-service`, which owns incident lifecycle and core domain invariants.

### Q3. What are the main read/projection services?

Answer:
- `reporting-service`
- `notification-service`
- `sla-service`

## 2. Bounded Context Questions

### Q4. Why is SLA a separate bounded context?

Answer:
Because SLA policy, due-time evaluation, pause/resume math, and at-risk/breached operational views are a distinct domain from incident CRUD itself.

### Q5. Why is reporting a separate bounded context?

Answer:
Because reporting is projection-heavy, query-heavy, and optimized for read flexibility rather than transactional correctness of writes.

### Q6. Why is notification a separate bounded context?

Answer:
Because notification delivery has its own lifecycle, retries, dead-letter handling, channels, and operational concerns that should not block incident writes.

## 3. Service Interaction Questions

### Q7. How do services communicate?

Answer:
Primarily through Kafka events, with the monolith or future gateway layer offering an API edge for clients.

### Q8. Why is event-driven communication preferred here?

Answer:
Because most downstream services are consumers of incident changes rather than co-owners of the write transaction, and async event propagation reduces coupling and failure chaining.

### Q9. When would synchronous communication still be acceptable?

Answer:
For read-through edge/gateway behavior, lightweight orchestration, or user-facing aggregation where immediate response is required and the dependency is acceptable.

## 4. Migration Questions

### Q10. How would you explain the migration from monolith to microservices?

Answer:
I would explain it as a risk-managed migration:
- stabilize domain rules in a modular monolith
- add outbox + Kafka
- extract projection/read services first
- shift service ownership gradually
- only move core write ownership when contracts and boundaries are stable

### Q11. Why is that migration strategy strong?

Answer:
Because it avoids a big-bang rewrite, preserves business correctness, and lets each service boundary prove its value before deeper extraction.

### Q12. What are the dangers of migrating too early?

Answer:
- duplicated logic
- unclear ownership
- operational overhead before domain maturity
- harder debugging and testing

## 5. Distributed Systems Questions

### Q13. How do you handle eventual consistency?

Answer:
By keeping write truth local to the owning service and allowing derived views to catch up asynchronously through Kafka. The design intentionally accepts temporary lag in projections.

### Q14. How would you handle duplicate events?

Answer:
Make consumers idempotent through deterministic upsert logic, event IDs, or processed-event tracking.

### Q15. How would you handle out-of-order events?

Answer:
Prefer partitioning by aggregate key and, if necessary, compare timestamps/version fields before updating projections.

### Q16. How would you handle consumer lag?

Answer:
Monitor lag, scale consumers, partition smartly, and make sure the write system remains correct even while projections are stale.

### Q17. How would you handle Kafka broker outage?

Answer:
The outbox preserves business events locally so publication can resume later, keeping write truth safe even if propagation is delayed.

## 6. Operational Excellence Questions

### Q18. Why add correlation IDs?

Answer:
Because once a request crosses service boundaries through Kafka, logs without shared identifiers become much harder to trace.

### Q19. Why add Actuator health/readiness?

Answer:
Because service operations, orchestration, and incident response depend on knowing whether a service is alive and ready to handle work.

### Q20. What observability improvements would you add next?

Answer:
- OpenTelemetry tracing
- structured metrics
- consumer lag dashboards
- DLQ dashboards
- per-service latency/error dashboards

## 7. Advanced Architecture Questions

### Q21. What would make this architecture SDE3-level?

Answer:
- stronger schema governance
- idempotent consumer guarantees
- replay-safe projections
- production-grade metrics/tracing
- true gateway/BFF ownership
- clearer service-level error budgets
- capacity planning and operational playbooks

### Q22. If an interviewer challenges that this is "not fully microservices yet," how should you answer?

Answer:
I would agree partially and explain honestly that it is a transitional event-driven architecture, then describe what has already been extracted, what remains centralized, and why the migration order is deliberate. That answer is stronger than pretending the migration is already complete.

### Q23. What is the best one-line description of the final design?

Answer:
It is an event-driven incident platform where transactional incident writes are isolated from independently scalable notification, SLA, and reporting services through Kafka-backed domain events and service-owned projections.

## 8. Final-State Service Ownership

### Q24. What should `incident-service` own in the final architecture?

Answer:
It should own incident lifecycle, status transitions, assignment, comments, work notes, RCA initiation, major incident state, approvals tied to incident actions, audit source events, and the outbox for incident-domain events.

### Q25. What should `sla-service` own in the final architecture?

Answer:
It should own SLA policies, due-date calculations, pause/resume accounting, breach/at-risk detection, SLA dashboards, and eventually SLA-owned events such as `SLA_AT_RISK`, `SLA_BREACHED`, and `SLA_MET`.

### Q26. What should `notification-service` own in the final architecture?

Answer:
It should own notification routing, channel adapters, delivery state, retry/backoff, dead-letter handling, manual retry operations, and channel-specific delivery metrics.

### Q27. What should `reporting-service` own in the final architecture?

Answer:
It should own read projections and analytics such as open incident counts, high-severity queues, MTTA, MTTR, SLA breach rate, team summaries, severity trends, and export-oriented read APIs.

### Q28. What should remain out of reporting-service?

Answer:
It should not enforce incident workflow rules or become a second write source for incident state. Reporting should consume events and build read models, not own the core transactional domain.

## 9. Final-State Data Ownership

### Q29. Why should each microservice own its own database?

Answer:
Database ownership prevents hidden coupling. If multiple services write the same tables directly, schema changes become dangerous and service autonomy is lost.

### Q30. How does reporting get data if it cannot read the incident database?

Answer:
It consumes Kafka incident events and materializes its own projection tables. This creates eventual consistency but keeps ownership boundaries clean.

### Q31. What is the risk of shared database access between services?

Answer:
It creates tight coupling, bypasses service APIs/events, makes schema evolution harder, and can cause one service to depend on another service's internal data model.

### Q32. Would every service use PostgreSQL in the final architecture?

Answer:
Not necessarily. PostgreSQL is a good default, but reporting could later use a read-optimized store if query complexity grows. For this project, PostgreSQL keeps the architecture simpler and interview-friendly.

## 10. Deep Failure Scenarios

### Q33. What happens if `incident-service` is up but Kafka is down?

Answer:
Incident writes can still succeed because events are stored in the outbox. Downstream services will lag until Kafka publishing resumes. This protects the write path but makes projections temporarily stale.

### Q34. What happens if Kafka accepts the message but the publisher crashes before marking the outbox row `PUBLISHED`?

Answer:
The outbox row may be retried and the same event may be published again. That is why consumers use `eventId` and idempotency tracking to skip duplicate side effects.

### Q35. What happens if a consumer receives a newer event and then later receives an older event?

Answer:
The projection service compares event timing with the current projection state. If the event is stale, it should not overwrite newer projection state.

### Q36. What happens if `notification-service` is down for one hour?

Answer:
Kafka retains messages, and when the service comes back it can catch up from its consumer group offset. Notifications may be delayed, but the incident write system remains correct.

### Q37. What if `reporting-service` projection data is wrong?

Answer:
Because reporting is derived data, we can rebuild projections by replaying events if event retention and schema compatibility allow it. This is one advantage of event-driven read models.

### Q38. What if an SLA breach must trigger an urgent notification?

Answer:
In the final design, `sla-service` should emit an SLA breach event, and `notification-service` should consume it and route urgent notifications. This avoids making the incident write service responsible for all downstream actions.

## 11. SDE2/SDE3 Tradeoff Questions

### Q39. Why is the current system not 100 percent microservices yet?

Answer:
The monolith still owns transactional incident writes and acts partly as an edge layer. Some responsibilities are extracted as projections, but full ownership transfer and independent deployment maturity are still in progress.

### Q40. Is that a weakness in interviews?

Answer:
Not if explained honestly. A deliberate migration from modular monolith to microservices is realistic and often stronger than claiming a risky big-bang rewrite.

### Q41. What would you say if asked, "Why not split everything now?"

Answer:
Splitting before domain boundaries are stable creates distributed complexity, duplicate logic, and harder debugging. I would first prove the boundary with events and projections, then move ownership gradually.

### Q42. What would you say if asked, "How do you scale this system?"

Answer:
Scale the write service vertically or horizontally with database safeguards, partition Kafka by `caseId`, independently scale notification/reporting/SLA consumers, optimize projection queries, and monitor outbox lag plus consumer lag.

### Q43. What would you say if asked, "Where is the single source of truth?"

Answer:
Today, the monolith incident database is the write truth. In the target architecture, `incident-service` becomes the write truth for incidents, while reporting, notification, and SLA stores are derived or domain-specific views.

### Q44. What would you say if asked, "How do you prevent data loss?"

Answer:
Use transactional outbox for event capture, wait for Kafka acknowledgement before marking events published, retry failed publishes with backoff, and make consumers idempotent so retries do not create duplicate side effects.

### Q45. What would you say if asked, "What is your next production-readiness step?"

Answer:
I would add database migrations, Docker Compose for the full stack, real notification adapters, stronger metrics/tracing, and end-to-end multi-service integration tests.

### Q46. Why is Flyway important in a microservice architecture?

Answer:
Each service should own and evolve its database independently. Flyway gives every service a clear, versioned schema history so database changes can be deployed safely and audited.

### Q47. Why not let Hibernate manage schemas in production?

Answer:
Automatic schema updates can make unexpected database changes at startup and are hard to review. Production systems need controlled migrations, rollback planning, and compatibility checks.

### Q48. How does Docker Compose help before Kubernetes or cloud deployment?

Answer:
It provides a simple local distributed environment. Developers can run PostgreSQL, Kafka, and all Spring services together before investing in more complex orchestration.

### Q49. What is the limitation of Docker Compose?

Answer:
It is great for local development but not a full production orchestrator. It lacks the same level of scaling, rollout, secret management, service discovery, and resilience tooling that Kubernetes or managed platforms provide.

### Q50. What would you add after Docker Compose?

Answer:
I would add proper CI checks, container image versioning, secret management, OpenTelemetry, metrics dashboards, and eventually deployment manifests for the chosen runtime platform.

### Q51. Why is notification delivery a separate service concern?

Answer:
Notification delivery has its own retry rules, channel-specific failures, provider configuration, and operational dashboards. It should not block or complicate the core incident write transaction.

### Q52. Why use a router plus adapters for delivery?

Answer:
It keeps the notification workflow stable while allowing delivery channels to evolve independently. Email, webhook, Slack, Teams, and in-app delivery can have separate adapters but share the same retry lifecycle.

### Q53. What is the production risk of external notification providers?

Answer:
Providers can time out, rate-limit, reject payloads, or have credential problems. The service needs timeouts, retries, dead-letter tracking, metrics, and safe manual retry operations.

### Q54. How would you secure webhook delivery?

Answer:
Use HTTPS endpoints, sign webhook payloads, store secrets outside source code, rotate credentials, validate endpoint configuration, and avoid logging sensitive payloads.

### Q55. Why are MTTA and MTTR important enterprise IMS metrics?

Answer:
MTTA shows response speed, while MTTR shows restoration speed. Together they help evaluate operational effectiveness, team performance, SLA health, and incident process maturity.

### Q56. Why are analytics endpoints placed in reporting-service?

Answer:
Analytics are read-heavy and projection-driven. Placing them in reporting-service lets the write service stay focused on workflow correctness while reporting can scale and evolve independently.

### Q57. How would you make reporting analytics production-grade?

Answer:
I would add indexed queries, rollup tables, date-range filters, pagination, trend buckets, data freshness metadata, and tests that verify metric correctness under event replay and out-of-order delivery.

### Q58. What changes when `sla-service` publishes its own events?

Answer:
SLA transitions become first-class domain events instead of only derived read state. Other services can consume `SLA_AT_RISK`, `SLA_BREACHED`, `SLA_PAUSED`, and `SLA_MET` without calling the incident write service or duplicating SLA calculation.

### Q59. Why should SLA events also use an outbox pattern?

Answer:
Because SLA breach detection is a business-significant event. If `sla-service` updates its projection and then Kafka is unavailable, a direct publish could lose that breach notification. An outbox makes the transition durable and retryable.

### Q60. Does this make the architecture fully microservice-based?

Answer:
Not fully yet. It is closer because SLA now owns and emits domain events, but incident writes still live in the monolith. The honest story is that the platform is evolving into microservices through bounded-context extraction.

### Q61. Why is an API gateway useful in the final architecture?

Answer:
It gives clients a single entry point and hides internal service topology. It can centralize edge concerns such as authentication, rate limiting, correlation IDs, request shaping, and routing while services remain focused on their own domains.

### Q62. Is the current gateway production-grade?

Answer:
Not fully yet. It is stronger now because it validates JWTs, applies route-level authorization for sensitive routes, forwards correlation IDs, enforces downstream timeouts, applies lightweight rate limiting, applies lightweight circuit breaker protection, and normalizes downstream errors. A production gateway would still add distributed rate limiting, richer circuit breaker policies, service-to-service authentication, request validation, stronger observability, and possibly a dedicated gateway technology depending on requirements.

### Q63. What is the risk of putting too much logic in the gateway?

Answer:
The gateway can become a new monolith if it starts owning domain rules. It should handle edge orchestration and client-facing shaping, while domain decisions stay inside incident, SLA, notification, and reporting services.

### Q64. Why do gateway timeouts matter in distributed systems?

Answer:
They stop a slow or unavailable downstream service from exhausting gateway resources. In production, every cross-service call should have a timeout because network calls can hang or degrade unpredictably.

### Q65. Why return a normalized gateway error instead of the raw downstream error?

Answer:
It gives clients a stable contract, avoids leaking internal service details, and keeps troubleshooting possible through correlation ID and downstream status metadata.

### Q66. Why forward `Authorization` headers through the gateway?

Answer:
During migration, forwarding preserves the existing security behavior of downstream services like the incident write owner. It avoids weakening access control while the gateway is still a lightweight BFF.

### Q67. What is the final security direction for the gateway?

Answer:
The gateway already validates JWTs for local Compose and enforces route-level authorization for sensitive actions. The final direction is to integrate with an identity provider or JWKS, propagate only necessary identity claims downstream, avoid forwarding unnecessary sensitive headers, and use service-to-service credentials internally.

### Q68. How would you present the current runnable architecture?

Answer:
I would say it is a Docker Compose runnable distributed backend where the incident manager owns writes, Kafka carries domain events, and notification, reporting, and SLA services own their projections or delivery workflows. The API gateway is the preferred client-facing read entry point, while incident writes are still handled by the current incident manager service.

### Q69. Why is the latest Compose verification important for the project story?

Answer:
It moves the project from code-only architecture to a runnable distributed system. It proves the services, databases, Kafka broker, migrations, gateway routes, and event consumers can operate together locally.

### Q70. What would you improve after the Compose stack is stable?

Answer:
I would add contract tests, richer end-to-end integration tests, service-to-service authentication, real notification provider configuration, OpenTelemetry, distributed rate limiting, richer circuit breaker policies, and eventually Kubernetes or OKD manifests if deployment portability becomes the goal.

### Q71. Why is an in-memory gateway rate limiter acceptable here but not final?

Answer:
It is acceptable for a local interview-grade project because it demonstrates the design concern and protects a single running gateway instance. It is not final because multiple gateway replicas would each maintain separate counters, so production needs distributed counters or gateway-level infrastructure.

### Q72. How would you improve the current circuit breaker?

Answer:
I would add half-open probing, metrics, alerting, separate policies per downstream route, integration with a mature resilience library, and operational dashboards showing open circuits and failure rates.

### Q73. What is the difference between user authentication and service-to-service authentication here?

Answer:
User authentication is handled through JWTs and answers "who is the client/user?" Service-to-service authentication answers "is this internal caller allowed to call this service?" The current project uses gateway JWT validation for client access and a shared internal service token for extracted-service HTTP calls.

### Q74. What would replace the internal service token in a more production-grade setup?

Answer:
Depending on infrastructure, I would use mTLS, a service mesh, signed short-lived service tokens, OAuth2 client credentials, or a managed API gateway/service gateway. The important idea is that internal APIs should not rely only on network location for trust.

### Q75. Why is Prometheus a good next step for this architecture?

Answer:
Because once a system is distributed, you need a shared metrics plane to understand it. Prometheus is a pragmatic next step: it is standard, easy to run in Compose, and lets every service expose metrics through the same `/actuator/prometheus` contract.

### Q76. Why not jump directly to full tracing first?

Answer:
You can, but metrics are usually the lower-friction first win. They are easier to wire, cheaper to explain, and immediately useful for service health, request rates, error counts, JVM visibility, and early performance analysis. Tracing is still valuable later for request-level latency debugging across services.

### Q77. Which custom metrics would you demo from this architecture?

Answer:
I would demo `ims_incident_created_total` to show domain throughput, `ims_outbox_published_total` and `ims_outbox_publish_failed_total` to show event delivery reliability, and `ims_gateway_downstream_requests_total` plus `ims_gateway_downstream_latency` to show distributed read-path health. Together they cover business activity, messaging reliability, and gateway performance.
