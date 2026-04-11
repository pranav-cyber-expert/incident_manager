# Distributed Reliability Question Bank

Use this after the basics and SDE1 material. These questions focus on the kinds of reliability and event-driven follow-ups that often appear once you present the project as a distributed incident-management platform.

## Idempotency And Replays

### Q1. Why did you add idempotency to the consumers?

Answer:
Kafka can redeliver messages, and consumers can restart after partial progress. Without idempotency, duplicate deliveries could create duplicate notifications or apply the same projection update multiple times. I added event keys and processed-event ledgers so each service can treat repeated deliveries safely.

### Q2. How did you implement idempotency in this project?

Answer:
Each consumer derives a deterministic event key from the event envelope, mainly using schema version, producer, case id, event type, occurrence time, and correlation id. The service stores that key in a unique processed-event table or ledger. If the same key arrives again, the consumer skips it.

### Q3. Why not rely only on Kafka exactly-once semantics?

Answer:
Exactly-once semantics are helpful but they do not remove the need for application-level idempotency. The business side effects still need safe replay behavior, especially when writes happen in local databases owned by each service.

### Q4. What problem does stale-event handling solve?

Answer:
Even if an event is not a duplicate, it can arrive late. A stale event might otherwise overwrite a newer projection and make the read model move backward. I added checks against the current projection timestamp so older events are ignored for state changes.

### Q5. Why do you still mark stale events as processed in some services?

Answer:
Because stale events can be replayed repeatedly. Marking them as processed prevents repeated work and keeps the consumer behavior stable under retries and rebalances.

## Ordering And Consistency

### Q6. Can Kafka guarantee global ordering for the whole system?

Answer:
No. Kafka guarantees ordering only within a partition. So the design should avoid relying on global ordering across all incidents. The project assumes per-incident ordering is the most important thing, and stale-event checks protect projections from late arrivals.

### Q7. How would you improve ordering guarantees for a single incident?

Answer:
I would partition Kafka messages by case id, so all events for one incident land in the same partition and keep relative order more reliably.

### Q8. Is the system strongly consistent across services?

Answer:
No. The monolith write side is strongly consistent inside its own transaction boundaries, but the distributed projections are eventually consistent. That tradeoff is intentional because reporting, notifications, and SLA views can tolerate slight lag.

### Q9. Why is eventual consistency acceptable here?

Answer:
Because the source of truth is still the incident write service. Read models are derived views. A slight delay in a dashboard or notification projection is usually acceptable as long as the write path remains correct and events are durable.

## Failure Handling

### Q10. What happens if the producer writes to the DB but crashes before publishing to Kafka?

Answer:
The outbox pattern handles that. The business transaction writes both domain state and an outbox record together. A background publisher retries publishing from the outbox later, so the event is not lost.

### Q11. What happens if a consumer crashes after saving the projection but before committing its Kafka offset?

Answer:
Kafka may redeliver the event. That is exactly why consumer idempotency is required. The processed-event key lets the service recognize the replay and skip duplicate work.

### Q12. What happens if a notification delivery keeps failing?

Answer:
The notification service retries with backoff and eventually moves the notification into a dead-letter state. That makes operational failures visible without blocking the whole incident platform.

### Q13. How do you reason about dead-letter queues versus dead-letter tables?

Answer:
A dead-letter topic is useful for broker-level replay pipelines, while a dead-letter table or status is useful for product-level operations and dashboards. In this project, I use dead-letter visibility in service storage because operators need to inspect delivery failures directly.

## Design Tradeoffs

### Q14. Why did you extract reporting and notification before the incident write service itself?

Answer:
Because projection services are safer first extractions. They depend on events and local read models, but they do not own the main transactional write path. That gives microservice benefits without immediately introducing distributed write complexity.

### Q15. Why is SLA a good bounded context to extract after that?

Answer:
SLA has its own policies, timers, pause/resume state, and breach evaluation logic. It is a natural domain boundary and does not need to own the main incident creation transaction to provide value.

### Q16. What would make you extract identity/auth into a separate service later?

Answer:
Only if the platform had enough scale, multiple products, or stronger central auth requirements like SSO federation and cross-product authorization. Until then, keeping auth closer to the core system is simpler.

## Scenario Questions

### Q17. An interviewer says, "Your reporting service gets an old `CASE_UPDATED` after a new `CASE_CLOSED`. What happens?"

Answer:
The reporting service compares the incoming event time with the projection's last processed event time. If the incoming event is older, it is treated as stale and ignored so the projection stays closed.

### Q18. An interviewer says, "Kafka redelivered the same major-incident event three times. What happens?"

Answer:
The consumer derives the same event key all three times. The first delivery is processed, and the next two are skipped as duplicates. That avoids duplicate notifications or repeated projection updates.

### Q19. How would you explain this reliability work to an SDE1 interviewer versus an SDE3 interviewer?

Answer:
For SDE1, I would say I added duplicate protection so the same message does not create the same side effect twice. For SDE3, I would frame it as consumer idempotency, replay safety, per-aggregate ordering assumptions, and eventual consistency protections across independently scaling services.

## Deeper Reliability Follow-Ups

### Q20. What is the difference between retry and replay?

Answer:
A retry is usually the same operation attempted again after failure, such as publishing an outbox event again. A replay is reprocessing previously delivered historical events, often to rebuild a projection or recover from consumer failure.

### Q21. Why can retry create duplicates?

Answer:
If the producer does not know whether Kafka accepted a previous attempt, it may publish again. This is why consumers should treat messages as at-least-once and protect side effects using idempotency.

### Q22. What does at-least-once delivery mean?

Answer:
It means a message should be delivered one or more times, but duplicates are possible. The system must be designed so duplicate delivery does not corrupt state.

### Q23. What does exactly-once mean in practice?

Answer:
Exactly-once is not magic across every external side effect. Kafka can provide strong guarantees in specific producer/consumer setups, but application databases and external APIs still need idempotent handling.

### Q24. Why is `eventId` better than only using `caseId` for idempotency?

Answer:
`caseId` identifies the incident, not one specific event. A case can have many valid events. `eventId` identifies the event instance, so it is safer for duplicate detection.

### Q25. Why is `caseId` still used as the Kafka key?

Answer:
Because `caseId` is the aggregate key. It keeps all events for one incident on the same Kafka partition, which supports per-incident ordering.

### Q26. How do you handle poison messages?

Answer:
A poison message repeatedly fails processing because of bad data, unsupported schema, or a code bug. The system should retry only when useful, then move it to a dead-letter path with enough metadata for debugging.

### Q27. What is consumer lag?

Answer:
Consumer lag is how far behind a consumer group is from the latest Kafka messages. High lag means projections or notifications may be stale.

### Q28. What are the first metrics you would monitor?

Answer:
Outbox pending count, outbox dead-letter count, Kafka publish failures, consumer lag, projection update delay, notification retry count, and notification dead-letter count.

### Q29. How would you rebuild reporting projections?

Answer:
Stop writes to the projection table or write to a new table, reset/replay from Kafka or a durable event store, rebuild the projection deterministically, validate counts, and then switch reads to the rebuilt model.

### Q30. What makes replay difficult?

Answer:
Schema evolution, missing historical events, side effects like notifications, and non-deterministic logic based on current time can make replay unsafe unless carefully designed.

### Q31. Should notification side effects be replayed?

Answer:
Usually no. Replaying old notification events could send duplicate user-facing messages. The service should distinguish projection rebuilds from real delivery side effects.

### Q32. Why are projection updates safer to replay than notifications?

Answer:
Projection updates usually rewrite derived database state, while notifications interact with users or external systems. User-facing side effects require stricter idempotency and suppression rules.

### Q33. What is backpressure in this architecture?

Answer:
Backpressure means downstream services cannot keep up with the event rate. It appears as consumer lag, growing outbox backlog, slow projection updates, or increasing retry queues.

### Q34. How would you handle backpressure?

Answer:
Scale consumers, increase partitions where appropriate, optimize database writes, batch projection updates, add indexes, reduce unnecessary events, and alert on lag before it becomes operationally critical.

### Q35. What is the biggest reliability risk still left?

Answer:
The architecture still needs deeper full-stack integration testing, stronger schema governance, production-grade observability, and clearer ownership transfer from monolith logic to extracted services.

### Q36. Why should notification-service consume `sla-events` instead of reading the SLA database?

Answer:
Reading another service's database breaks service ownership and creates tight coupling. Consuming `sla-events` lets notification-service react to SLA facts while keeping each service's storage private.

### Q37. What happens if notification-service is down when `sla-service` publishes a breach event?

Answer:
Kafka retains the event based on topic retention, and the notification consumer group catches up when the service restarts. The notification service also deduplicates by event key so reprocessing does not create duplicate records.

### Q38. Why not make SLA service send emails directly?

Answer:
That would mix SLA evaluation with delivery-channel concerns. Keeping email/webhook logic in notification-service allows SLA service to focus on SLA state while notification-service handles retries, channels, and delivery failures.
