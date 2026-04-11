# Beginner Learning Path

This file is for building understanding gradually. Start here if you want concepts to become clear from zero before jumping into advanced distributed-systems discussion.

## Stage 1: Understand The Product

Questions to answer first:

1. What is an incident?
2. Why does an organization need an Incident Management System?
3. Who creates incidents and who resolves them?
4. What is the difference between status, severity, assignment, SLA, and RCA?

You should be able to explain:

- an incident is an operational issue affecting systems or users
- status tells where the incident is in the workflow
- severity tells how serious the incident is
- assignment tells who owns it
- SLA tells when action or resolution is due
- RCA explains why it happened

## Stage 2: Understand The Core CRUD Flow

Before microservices, master these:

1. create a case
2. update a case
3. assign a case
4. move it from `OPEN` to `IN_PROGRESS`
5. close it

You should be able to explain:

- which API is called
- which service handles it
- which database table changes
- which business rule prevents invalid behavior

## Stage 3: Understand The Main Java Layers

Learn these in order:

1. controller
2. service
3. repository
4. entity
5. DTO

Simple explanation:

- controller receives HTTP request
- service applies business logic
- repository talks to DB
- entity maps DB state
- DTO defines API input/output shape

## Stage 4: Understand Spring Boot In This Repo

You should know:

- why `@RestController` is used
- why `@Service` is used
- why `@Repository` is used indirectly through Spring Data JPA
- why constructor injection is preferred
- why `@Scheduled` is used
- why `@SpringBootApplication` is important

## Stage 5: Understand Security Basics

Know these:

- login returns JWT
- secured endpoints require bearer token
- endpoint auth and service-layer business checks are different

Good beginner explanation:

"Security decides who can call an endpoint. Business logic decides whether that user is allowed to perform that workflow action."

## Stage 6: Understand SLA Basics

You should be able to explain:

- why severity drives SLA
- what `slaDueAt` means
- what `AT_RISK` means
- what `BREACHED` means
- what pause/resume means

## Stage 7: Understand Why Kafka Was Added

Start simple:

- monolith writes incidents
- Kafka spreads incident events to other services
- reporting, SLA, and notification services consume those events

Do not jump into partitioning or schema governance yet. First understand the basic purpose:

"Kafka helps other services know what happened without tightly coupling them to the monolith."

## Stage 8: Understand The Migration Story

This is the easiest clean explanation:

1. we started with a modular monolith
2. stabilized the business workflows
3. added outbox + Kafka
4. extracted reporting reads
5. extracted notification reads/delivery lifecycle
6. extracted SLA projections
7. kept monolith as temporary write truth and edge layer

## Stage 9: When You Are Ready For SDE2

Once the basics are easy, move to:

- `project-question-bank.md`
- `request-flow-scenarios.md`
- `sde2-interview-prep.md`

## Stage 10: Self-Check

If you can answer these clearly, you are no longer at beginner level:

- what happens when a case is created
- what service owns the write
- why Kafka exists
- why reporting can be eventually consistent
- what the outbox pattern solves
- why optimistic locking is useful
