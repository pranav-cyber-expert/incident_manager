# Code Review Checklist

Use this alongside `code-reviewer.md` when performing a review or finalizing a non-trivial Java change in this repository.

## Review Flow

1. understand the feature or bug being changed
2. inspect impacted controller, service, entity, repository, and event-contract code
3. check behavior first, then scalability, then design quality
4. verify whether docs or `.codex` context need updates
5. summarize findings in severity order

## Mandatory Checks

### Correctness

- does the change preserve business rules and workflow invariants
- are null, empty, and invalid-input cases handled safely
- are status transitions and permission rules still enforced
- are serialization and DTO changes compatible with callers and consumers

### Java Best Practices

- are names clear and intention-revealing
- are methods small enough to understand and test
- are exceptions meaningful and not overly generic
- are immutable/local variables preferred where practical
- is duplicated logic reduced instead of copied further

### SOLID And Design

- does each class have one clear responsibility
- are abstractions introduced only when they remove coupling or branching complexity
- are dependencies injected instead of hard-wired
- would a strategy, builder, factory, or abstract factory make object creation or behavior selection cleaner
- is inheritance avoided unless it clearly improves the design

### Scalability And Performance

- does the code avoid `findAll()` or full-table scans on likely growth paths unless clearly acceptable
- are queries bounded, filtered, or pageable where needed
- does async, scheduler, or retry logic avoid creating duplicate work
- are event consumers idempotent enough for retries and replay
- does the design keep write paths and read paths cleanly separated

### Memory And Lifecycle Safety

- are there unbounded collections, caches, or retained references
- could scheduled jobs or async flows accumulate stale objects
- does the code avoid keeping large payloads or entities in memory longer than needed
- are long-lived beans free of mutable shared state that could grow unexpectedly

### Transaction And Concurrency

- are transaction boundaries explicit and appropriately small
- is optimistic locking preserved on important write models
- could concurrent requests overwrite, duplicate, or reorder important state
- do retries and schedulers handle race conditions safely

### Microservice Readiness

- does the change respect bounded contexts
- if data is needed elsewhere, is an event or projection a better fit than direct coupling
- are event contracts version-aware and backward-conscious
- does the change make future extraction easier rather than harder

## Review Output Format

When reporting findings:

1. list findings first, ordered by severity
2. include file references for each finding
3. explain the concrete risk, not just the style concern
4. call out missing tests or verification gaps
5. only include a brief summary after findings

## No-Finding Case

If no material issues are found, still state:

- that no findings were identified
- any residual risks
- any testing or scalability gaps that remain unverified
