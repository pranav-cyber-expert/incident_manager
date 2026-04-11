# Code Reviewer Skill

Use this skill when reviewing or changing Java code in this repository.

## Core Review Standard

- follow Java best practices for naming, null handling, exceptions, immutability, and collection usage
- prefer clear, small, single-purpose classes and methods
- keep code modular and scalable so features can evolve toward service extraction cleanly
- enforce SOLID principles, especially:
  - single responsibility
  - dependency inversion
  - open/closed design for extension-heavy areas
- watch for hidden memory risks such as:
  - unbounded in-memory collections
  - long-lived object references
  - unnecessary object retention in caches, schedulers, async flows, or static fields
  - loading more DB data than needed for operational paths
- check concurrency-sensitive code carefully:
  - optimistic locking
  - retry loops
  - scheduler behavior
  - async event processing

## Java Design Guidance

- use Builder when object construction is large, optional-field-heavy, or hard to read safely
- use Factory or Abstract Factory when object creation varies by event type, channel, severity, or strategy
- avoid introducing patterns as ceremony; use them only when they simplify change and scale
- prefer composition over inheritance unless inheritance is genuinely the cleaner model

## Scalability And Maintainability Checks

- avoid tight coupling between controllers, persistence, and downstream integrations
- keep transaction boundaries explicit and small
- avoid synchronous cross-service style coupling inside the monolith
- prefer event-driven or strategy-based extension points for notification, reporting, SLA, and escalation logic
- check repository usage for N+1 or broad `findAll()` patterns on paths that may grow large
- make sure APIs and services can support higher incident volume without large refactors

## Review Output Priorities

When reviewing, prioritize findings in this order:

1. correctness and production risk
2. scalability and performance risk
3. memory and lifecycle risk
4. maintainability and SOLID violations
5. pattern/design improvements that materially improve extensibility

## Project-Specific Focus

- preserve the incident write path as the system of record
- keep extracted services aligned through versioned event contracts
- prefer changes that support cleaner boundaries between incident, SLA, notification, and reporting domains
- when adding new logic, consider whether it belongs in the monolith, an extracted service, or the edge/gateway layer
