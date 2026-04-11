# Java Implementation Skill

Use this skill when adding or modifying Java code in this repository.

## Implementation Standard

- follow Java best practices for readability, naming, null safety, exception clarity, and small methods
- favor modular code with clear boundaries between controller, service, repository, event, and configuration concerns
- keep classes cohesive and avoid large god-classes
- write code that is safe to evolve toward microservices and high-volume enterprise usage

## Design Rules

- apply SOLID principles by default
- prefer constructor injection and explicit dependencies
- prefer composition over inheritance
- use Builder when object creation has many optional or context-specific fields
- use Factory or Abstract Factory when behavior or object construction varies by channel, event type, or strategy
- do not introduce patterns as ceremony; use them only when they reduce coupling or branching complexity

## Scalability Rules

- avoid broad `findAll()` on hot paths unless the dataset is clearly bounded
- make scheduler and async code idempotent where practical
- keep transaction boundaries tight
- avoid synchronous coupling to future service boundaries
- prefer event-driven extension points for notification, reporting, SLA, and escalation behavior

## Memory And Runtime Safety

- avoid retaining large payloads or entity graphs longer than needed
- avoid mutable static state
- watch for unbounded collections, retry buffers, or cached objects
- be careful with scheduler loops and async processing so they do not accumulate duplicate work

## Project-Specific Guidance

- incident writes remain the system of record until extraction is complete
- event contracts should stay version-aware and backward-conscious
- extracted services should consume contracts, build projections, and avoid owning incident writes prematurely
- update `README.md` and `.codex/project-context.md` when implementation changes alter architecture or preferred flows
