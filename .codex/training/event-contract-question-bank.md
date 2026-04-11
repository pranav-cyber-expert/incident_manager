# Event Contract Question Bank

This bank focuses on the Kafka contract, partitioning strategy, and producer-consumer design choices in the final distributed-system version of the project.

## Basics

### Q1. Why did you introduce a first-class `eventId` in the contract?

Answer:
It gives every event a stable identity independent of transport retries. That makes consumer idempotency simpler and cleaner than relying only on composite keys from business fields.

### Q2. What is the difference between `eventId` and `correlationId`?

Answer:
`eventId` identifies one specific event instance. `correlationId` links related work across services and logs for the same request or workflow. Many events can share one correlation id, but each event should have its own event id.

### Q3. Why keep `caseId` as the Kafka message key?

Answer:
Because it is the aggregate identifier for incident workflows. Using it as the Kafka key keeps all events for one incident on the same partition, which improves per-incident ordering.

## Ordering And Partitioning

### Q4. Does using `caseId` as the Kafka key guarantee perfect ordering?

Answer:
It improves ordering for one incident because Kafka preserves order within a partition, but global ordering across all incidents still does not exist. Consumers still need stale-event protection.

### Q5. Why is per-incident ordering more important than global ordering here?

Answer:
Because incident state transitions are aggregate-local. What matters most is that updates for one case are applied in the right relative order, not that all incidents across the company are globally ordered.

## Producer Questions

### Q6. Why generate `eventId` in the producer factory instead of later?

Answer:
The event should get its identity at creation time, before it is written to the outbox and published. That way retries or republishes keep the same event identity.

### Q7. Why does the outbox publisher send Kafka messages with the aggregate id as the key?

Answer:
It is an intentional partitioning strategy. The write side knows the aggregate id already, and using it as the key makes downstream ordering behavior more reliable for that aggregate.

## Consumer Questions

### Q8. How do consumers use `eventId`?

Answer:
They treat `eventId` as the preferred idempotency key. If the same event is delivered again, they detect the existing event id and skip duplicate side effects.

### Q9. Why still keep stale-event checks even with `eventId`?

Answer:
Because stale events and duplicate events are different problems. A late event can be unique and still be older than the current projection, so the consumer still needs ordering-aware protection.

## Interview Scenario Questions

### Q10. An interviewer asks, "Why not use database auto-generated ids for event identity?"

Answer:
Because the event id should be part of the distributed contract, not just local database storage. A consumer in another service needs the same identity, and local DB ids do not travel well across services.

### Q11. An interviewer asks, "How would you evolve the event contract without breaking consumers?"

Answer:
I would version the schema, keep backward compatibility where possible, add fields in an additive way first, and validate consumer support before enforcing new required fields.

### Q12. An interviewer asks, "What would you do if one hot incident generated too many events and overloaded one partition?"

Answer:
That is a tradeoff of aggregate-based partitioning. I would first check whether the traffic is truly a bottleneck, then consider compaction, event coalescing, or separating some event streams by purpose while preserving core incident ordering where it matters.
