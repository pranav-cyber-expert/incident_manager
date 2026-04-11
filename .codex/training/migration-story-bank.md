# Migration Story Bank

Use this file to prepare the "why this architecture evolved this way" part of interviews.

## 1. Starting Point

Question:
Why was the project not started as a pure distributed system from day one?

Answer:
Because the domain rules were still evolving. A modular monolith was the fastest and safest way to stabilize incident workflow behavior before introducing distributed complexity.

## 2. First Evolution Step

Question:
What was the first architectural step toward distribution?

Answer:
Adding the outbox pattern and Kafka event publishing. That created a clean boundary between write operations and downstream consumers.

## 3. Why Reporting First?

Question:
Why extract reporting before other services?

Answer:
Because reporting is projection-based, naturally eventual, and low-risk to separate from the write path.

## 4. Why Notification Next?

Question:
Why extract notification early?

Answer:
Because notification delivery has retry and dead-letter concerns that should not be tightly coupled to transactional incident writes.

## 5. Why SLA After That?

Question:
Why extract SLA after reporting and notification?

Answer:
Because SLA is closer to core workflow semantics, so it benefits from stronger event maturity and a more stable contract before deeper extraction.

## 6. Why Keep The Monolith Edge?

Question:
Why keep `/platform/**` in the monolith during migration?

Answer:
Because it gives a single entrypoint for clients while internal service boundaries evolve. That reduces migration friction for consumers.

## 7. What Is Still Missing For Full Migration?

Answer:
- deeper domain ownership transfer from monolith to services
- more robust contract governance
- stronger consumer idempotency and replay handling
- proper gateway/BFF ownership
- possible identity/access extraction

## 8. How To Present This Migration Strongly

Good answer pattern:

1. start with business stability as the reason for the modular monolith
2. explain the outbox as the bridge to event-driven design
3. explain why reporting/notification/SLA were extracted in that order
4. show that the architecture is deliberately evolving, not half-finished by accident
