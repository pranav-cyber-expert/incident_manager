# Request Flow Scenarios

## Scenario 1: Create A High-Severity Incident

### What happens

1. `SERVICE_DESK` calls `POST /cases`
2. monolith validates JWT and role
3. `CaseService` creates the incident with:
   - `OPEN`
   - severity
   - SLA target and due time
   - high-severity flag if needed
4. incident is saved in PostgreSQL
5. audit entry is written
6. outbox event `CASE_CREATED` is stored
7. async publisher sends event to Kafka
8. reporting service builds incident projection
9. notification service builds notification projection if applicable
10. SLA service builds incident-SLA projection

### Why this matters

This scenario tests the write-side plus event-driven read-model propagation.

## Scenario 2: Incident Moves To In Progress

### What happens

1. `ENGINEER` calls status update
2. monolith validates `OPEN -> IN_PROGRESS`
3. `acknowledgedAt` may be set
4. SLA status is recalculated
5. audit entry is written
6. `CASE_STATUS_CHANGED` is emitted
7. downstream projections refresh from Kafka

### What to watch for

- role enforcement
- invalid transitions
- optimistic locking conflicts
- eventual consistency lag in projections

## Scenario 3: SLA Becomes At Risk

### What happens

1. incident remains open over time
2. scheduler recomputes SLA state
3. status changes from `ON_TRACK` to `AT_RISK`
4. notification/escalation logic is triggered
5. outbox event `SLA_STATUS_CHANGED` is produced
6. notification service and SLA service update their views

### Why it matters

This is where schedulers, retries, and eventual consistency begin to matter operationally.

## Scenario 4: Pause And Resume SLA

### Pause

1. caller invokes `PUT /cases/{id}/sla/pause`
2. monolith validates case is not closed
3. `slaPausedAt` and `slaPauseReason` are set
4. incident SLA status becomes `PAUSED`
5. event `SLA_PAUSED` is produced

### Resume

1. caller invokes `PUT /cases/{id}/sla/resume`
2. paused duration is calculated
3. `slaDueAt` is extended
4. pause fields are cleared
5. incident returns to computed SLA state
6. event `SLA_RESUMED` is produced

### Why it matters

Pause/resume logic is a classic source of SLA bugs, especially across service boundaries.

## Scenario 5: Major Incident Declaration

### What happens

1. caller declares major incident with a reason
2. monolith validates reason
3. major incident flags are set
4. low or medium severity may be promoted to `HIGH`
5. SLA may be recalculated
6. event `MAJOR_INCIDENT_DECLARED` is emitted
7. downstream projections update

### Why it matters

This scenario shows cross-cutting behavior:

- incident workflow
- severity logic
- SLA recalculation
- notification routing
- reporting visibility

## Scenario 6: Notification Delivery Retry

### What happens

1. notification service consumes event
2. creates a notification record in `PENDING`
3. scheduled processor attempts delivery
4. if delivery fails:
   - retry count increments
   - `nextAttemptAt` is set
   - status becomes `RETRY`
5. after max retries:
   - status becomes `DEAD_LETTER`

### Why it matters

This is a key distributed-systems behavior:

- local failure does not lose the notification record
- operators can inspect and retry stuck work

## Scenario 7: Reporting Read Through Edge Layer

### What happens

1. caller hits `/platform/reporting/summary`
2. monolith edge controller forwards request to reporting service
3. reporting service reads its own projection DB
4. response comes back through monolith edge

### Why it matters

This shows how the system can evolve gradually:

- clients keep one main entry point
- internals become service-oriented over time

## Scenario 8: Concurrent Incident Update

### What happens

1. two users load the same incident
2. both try to update it
3. first save succeeds
4. second save hits optimistic locking conflict
5. API returns `409 Conflict`

### Why it matters

This is core enterprise behavior for avoiding silent lost updates.
