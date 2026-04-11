# SDE2 Interview Prep

Use these questions to practice explaining this project like an SDE2 who understands both code and system design.

## 1. Why did you keep `severity` and not add a separate `priority`?

What a strong answer should include:

- enterprise systems often separate them
- this project intentionally simplified them into one operational field
- `severity` directly drives SLA to reduce workflow ambiguity
- keeping one field reduced model complexity during the current maturity phase

## 2. Why use the outbox pattern here?

Strong answer points:

- incident write and event capture must not drift
- direct Kafka publish inside request flow is fragile
- outbox gives transactional capture plus async delivery
- failed events can be retried and inspected

## 3. Why was reporting extracted before SLA write ownership?

Strong answer points:

- reporting is projection-heavy and naturally eventually consistent
- it doesn’t need to own write transactions
- extracting it reduces coupling without risking incident write correctness

## 4. How would you explain eventual consistency in this project?

Strong answer points:

- monolith writes become visible immediately in incident DB
- downstream services update after Kafka consumption
- reports/notifications/SLA projections may lag briefly
- that lag is acceptable for read models but not for core writes

## 5. What are the main risks in scheduler-based SLA processing?

Strong answer points:

- duplicate evaluation
- missed runs
- race conditions with concurrent writes
- stale projections
- full-table scans as data grows

## 6. How would you scale this system for 10x traffic?

Strong answer points:

- keep write and read workloads separate
- scale consumers independently
- partition Kafka by case id
- add pagination/indexing for projections
- move from broad scans to bounded queries and better scheduling strategies
- add observability and tracing

## 7. What would you extract next after SLA?

Strong answer points:

- identity/access only if operationally justified
- or a true API gateway/BFF layer
- notification full ownership is also a realistic next move
- answer should discuss tradeoffs, not just name a service

## 8. Why optimistic locking instead of pessimistic locking?

Strong answer points:

- incident updates are user-driven and not extremely long transactions
- optimistic locking keeps throughput better
- conflicts are rare enough to resolve with retry/reload
- pessimistic locking would add contention and operational cost

## 9. How would you make event contracts safer in production?

Strong answer points:

- schema registry or stronger contract governance
- compatibility rules
- consumer-driven contract tests
- versioning strategy
- dead-letter monitoring

## 10. What are the biggest code-quality risks in a growing Java IMS like this?

Strong answer points:

- service-class bloat
- duplicated business rules
- hidden synchronous coupling
- unbounded scans in read services
- unclear transaction boundaries
- scheduler and retry complexity

## Scenario Questions

### Scenario A

An incident is created as `MEDIUM`, later declared major, then paused for vendor dependency, then breached after resume.

What should you explain:

- how severity promotion affects SLA
- how pause/resume affects due time
- which services/projected views update by event
- where eventual consistency appears

### Scenario B

A Kafka consumer is down for 20 minutes while incidents continue being created.

What should you explain:

- monolith writes still succeed
- outbox still publishes if broker is healthy
- consumer lag builds
- projections become stale but recover once the consumer resumes
- this is why read models are separate from write truth

### Scenario C

Two managers try to downgrade severity at the same time.

What should you explain:

- authorization check
- mandatory downgrade reason
- optimistic locking conflict behavior
- auditability

### Scenario D

Notification delivery fails repeatedly for a breached critical incident.

What should you explain:

- notification service retry lifecycle
- dead-letter state
- operational visibility
- manual retry path

## What Interviewers Often Look For

- can you explain tradeoffs instead of only describing code
- can you distinguish write truth from projections
- can you reason about failure modes
- can you discuss concurrency and scaling
- can you justify migration order instead of saying "microservices are better"

## 11. Reporting And Metrics Scenarios

### Q1. How would you explain MTTA and MTTR in this project?

Answer:
MTTA measures how quickly an incident is acknowledged after creation. MTTR measures how long it takes to resolve or close an incident after creation. In this project, reporting-service calculates these from projected incident lifecycle timestamps that arrive through Kafka events.

### Q2. Why not calculate MTTA/MTTR directly inside the incident write API?

Answer:
The write API should stay focused on transactional correctness and workflow rules. MTTA/MTTR are analytics concerns, so they belong in reporting-service where read models can be optimized independently.

### Q3. What would you do if MTTR looks wrong in the dashboard?

Answer:
I would verify the event payload has correct `createdAt`, `resolvedAt`, and `closedAt` fields, check consumer lag, inspect the reporting projection row, and confirm stale-event protection did not skip a valid newer event.

### Q4. How would you scale reporting analytics if data grows?

Answer:
I would move away from broad in-memory `findAll()` calculations and introduce paged queries, pre-aggregated tables, scheduled rollups, database indexes, and possibly a read-optimized analytics store.

### Q5. Why is reporting eventually consistent acceptable?

Answer:
Dashboards can tolerate short delays because the incident write service remains the source of truth. Reporting is a derived view that catches up through Kafka events.

### Q6. What is the risk of adding too many metrics in the write service?

Answer:
It can slow down writes, mix concerns, increase transaction complexity, and make incident operations depend on dashboard logic. Separating reporting keeps the write path cleaner.

### Q7. What observability choices in this project are good SDE2 talking points?

Answer:
I would highlight three things: standardized `/actuator/prometheus` exposure on every service, Prometheus running in Docker Compose so the stack is observable locally, and custom low-cardinality metrics around incident creation, outbox publishing, and gateway downstream behavior. That shows a balance of practicality and system design discipline.

## 12. SLA Ownership Scenarios

### Q1. A high-severity incident crosses the SLA due time. What happens in the newer design?

Answer:
The incident write service remains the source of truth for incident lifecycle data, but `sla-service` owns SLA projection recomputation. When it detects a status transition such as `ON_TRACK` to `BREACHED`, it writes an SLA outbox event and publishes it asynchronously to the `sla-events` Kafka topic.

### Q2. Why is this better than letting the monolith notify everyone directly?

Answer:
It separates concerns. The monolith should not become responsible for every downstream operational reaction. SLA breach detection belongs in `sla-service`, delivery belongs in `notification-service`, and analytics belongs in `reporting-service`.

### Q3. What failure mode does the SLA outbox solve?

Answer:
It solves the case where SLA state changes successfully in the SLA database but Kafka is temporarily unavailable. The outbox keeps the event durable and retryable instead of losing it.

### Q4. What is still not perfect in this design?

Answer:
It still has eventual consistency. Consumers may see SLA changes slightly after the projection updates, and the incident write system is still not fully extracted into its own microservice. That is acceptable during incremental migration, but it should be explained honestly.

### Q5. How does notification-service react to an SLA breach in the newer design?

Answer:
`notification-service` consumes `sla-events`, deduplicates the event using `eventId`, stores the inbound event receipt, creates a notification record, and then uses its delivery retry lifecycle to send or eventually dead-letter the notification.

### Q6. Why is this better than calling notification-service synchronously from SLA service?

Answer:
Kafka keeps SLA breach detection decoupled from notification delivery. If notification delivery is slow or down, SLA state can still be computed and the event can be retried without blocking the SLA scheduler.

## 13. API Gateway Scenarios

### Q1. Why did you add a gateway after already having `/platform/**` routes in the monolith?

Answer:
The monolith `/platform/**` routes were a transitional edge layer. Adding `api-gateway` moves client-facing routing into a dedicated service so the monolith can become more focused on incident write ownership.

### Q2. What should the gateway not do?

Answer:
It should not own core incident, SLA, notification, or reporting business rules. If the gateway contains too much domain logic, it becomes a distributed monolith problem.

### Q3. What would you add before calling the gateway production-ready?

Answer:
I would keep the current JWT validation, route-level authorization, timeout handling, lightweight rate limiting, lightweight circuit breaker protection, and normalized errors, then add request/response schemas, OpenAPI aggregation, service-to-service authentication, identity-provider/JWKS integration, distributed rate limiting, richer circuit breaker policies, and deeper observability.

### Q4. A downstream service hangs while the gateway is serving a client request. What should happen?

Answer:
The gateway should stop waiting after its configured read timeout, return a normalized `502 Bad Gateway` style response, include the correlation ID, and log enough metadata to debug the failed downstream call.

### Q5. Why not retry every failed gateway call automatically?

Answer:
Retries can amplify traffic during incidents and may be unsafe for non-idempotent operations. Gateway retries should be limited, intentional, and usually safer for read-only calls than write operations.

### Q6. Why does the gateway forward the Authorization header?

Answer:
Because the current incident write owner already validates JWTs for protected write APIs. The gateway now validates JWTs at the edge too, but forwarding keeps downstream authorization behavior intact during the migration and avoids a risky big-bang rewrite.

### Q7. What would you improve for gateway security later?

Answer:
I would move from a shared local demo secret to an identity provider or JWKS, avoid forwarding unnecessary sensitive headers, add service-to-service authentication for internal calls, and introduce rate limits and abuse protection. The gateway already validates JWTs and applies route-level authorization for sensitive routes.

## 14. Runtime And Compose Scenarios

### Q1. The service starts locally but Docker Compose fails schema validation. How would you debug it?

Answer:
First check service logs for Hibernate validation errors, then verify whether Flyway ran by checking `flyway_schema_history`. In this project, the issue was that Spring Boot 4 needed `spring-boot-starter-flyway`; after adding it, migrations ran before Hibernate validation and the containers started correctly.

### Q2. The SLA service says `KafkaTemplate` is missing. What does that tell you?

Answer:
It means the Kafka library may be present, but Boot did not auto-configure Kafka infrastructure. In Spring Boot 4, the fix is to use the Kafka starter so the focused auto-configuration module is available.

### Q3. How did you validate the distributed flow locally?

Answer:
I ran the Compose stack, logged in with the seeded service-desk user, created a HIGH incident, verified the outbox row became `PUBLISHED`, consumed the Kafka `incident-events` message, and checked reporting/SLA projection tables plus gateway read endpoints.

### Q4. Why does the monolith health endpoint return `403` while other services return `200`?

Answer:
The monolith has Spring Security enabled and currently protects non-auth endpoints except `/auth/**` and `/users/**`. The extracted read services do not yet enforce the same security layer, so their actuator health endpoints are publicly reachable in local Compose.

### Q5. What does this smoke test not prove yet?

Answer:
It does not prove full production readiness. It does not cover load, real email/webhook providers, contract testing with a schema registry, service-to-service authentication, abuse/rate-limit behavior, or Kubernetes/OKD deployment behavior.

### Q6. Why is the current gateway rate limiter not enough for production?

Answer:
It is in-memory per gateway instance. If production runs multiple gateway replicas, each replica has a separate limit counter, so total allowed traffic can exceed the intended limit. Production systems usually use an API gateway product, Redis-backed counters, or another distributed rate-limiting strategy.

### Q7. What does the circuit breaker protect against?

Answer:
It protects the gateway from repeatedly waiting on a dependency that is already failing. After a threshold of failures, the circuit opens and the gateway fails fast for a configured duration instead of consuming threads and increasing pressure on the failing downstream service.

### Q8. Why use an internal service token in addition to JWT?

Answer:
JWT represents the client/user identity at the edge. The internal service token is a simple service-to-service guard so extracted services do not accept direct unauthenticated HTTP calls. In production, I would replace or strengthen this with mTLS, signed service tokens, a service mesh, or an API gateway product.

### Q9. What observability step did you add before full tracing?

Answer:
I exposed Prometheus-compatible actuator metrics on each service and added a Prometheus container to the Compose stack. That gives a concrete, runnable observability story before going deeper into OpenTelemetry-style tracing.
