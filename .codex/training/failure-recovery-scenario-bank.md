# Failure Recovery Scenario Bank

Use this after the event-contract and distributed-reliability banks. These questions focus on how the platform behaves when Kafka, consumers, or downstream services fail.

## Producer And Outbox Recovery

### Q1. What happens if Kafka is unavailable when the outbox publisher tries to publish?

Answer:
The publisher waits for Kafka acknowledgement. If Kafka fails or times out, the event is not marked `PUBLISHED`. Instead, `OutboxEventService.markFailed` keeps it retryable with backoff, or moves it to `DEAD_LETTER` after the retry limit.

### Q2. Why is it important to wait for Kafka acknowledgement before marking an outbox event as published?

Answer:
If the app marked the event published immediately after calling `send`, a network or broker failure could lose the event. Waiting for acknowledgement keeps the database state aligned with actual broker delivery.

### Q3. Does waiting for Kafka acknowledgement make the system fully synchronous?

Answer:
No. The outbox publisher still runs asynchronously from the user request. The user-facing transaction writes the incident and outbox event, while the background publisher waits for broker acknowledgement before updating the outbox status.

### Q4. What is the tradeoff of waiting for acknowledgement in the background publisher?

Answer:
It improves delivery correctness but can reduce publisher throughput if Kafka is slow. This can be managed with batching, concurrency, timeout tuning, and monitoring outbox lag.

## Consumer Recovery

### Q5. What happens if a consumer processes an event and then crashes before committing its Kafka offset?

Answer:
Kafka can redeliver the event. The consumer's processed-event ledger and `eventId` prevent duplicate side effects when that replay happens.

### Q6. What happens if the same event arrives twice with the same `eventId`?

Answer:
The consumer detects the event id in its processed-event table and skips duplicate work.

### Q7. What happens if a late event arrives with a new `eventId` but an older `occurredAt`?

Answer:
The event is not a duplicate, but it is stale. Reporting and SLA projections compare it with the current projection timestamp and avoid overwriting newer state.

## Kafka And Ordering

### Q8. Why are incident events keyed by `caseId`?

Answer:
`caseId` is the aggregate id. Keying by it keeps all events for one incident on the same Kafka partition, which preserves per-incident ordering as much as Kafka can provide.

### Q9. What if one incident becomes a hot key?

Answer:
That is a known tradeoff of aggregate-based partitioning. I would monitor partition lag first, then consider event coalescing, splitting non-critical event streams, or scaling the processing path while preserving ordering for critical lifecycle events.

## Interview Scenarios

### Q10. An interviewer asks, "Your app crashed after writing the incident but before Kafka publish. Is the event lost?"

Answer:
No. The incident write and outbox row are stored in the same database transaction. When the app restarts, the publisher scans pending outbox rows and publishes the event.

### Q11. An interviewer asks, "Kafka acknowledged slowly. What protects the system?"

Answer:
The publisher uses a bounded acknowledgement wait. If the send does not complete in time, it treats the publish attempt as failed and schedules a retry instead of marking the row published.

### Q12. An interviewer asks, "Can this create duplicate Kafka messages?"

Answer:
Yes, retries can produce duplicates in failure edge cases. That is why the downstream services are idempotent using `eventId` and processed-event ledgers.

### Q13. An interviewer asks, "What metric would you monitor first for this pipeline?"

Answer:
I would monitor pending outbox count, dead-letter outbox count, consumer lag, projection update delay, and notification dead-letter count. Those show whether the event pipeline is healthy end to end.
