# SLA Service

This is the extracted SLA microservice scaffold for the Incident Manager platform.

## Purpose

The SLA service is intended to consume incident-domain Kafka events, maintain SLA policy and incident-SLA projections, and expose operational SLA views without owning incident writes.

## Responsibilities

- consume incident events from Kafka
- maintain SLA policy projections by severity
- maintain incident SLA projections with due-time and pause state
- evaluate on-track, at-risk, paused, breached, and met SLA states
- capture SLA status transitions into a local SLA outbox
- publish SLA domain events to Kafka with retry/dead-letter support
- expose operational SLA summary and incident views

## Current Read Endpoints

- `GET /sla/summary`
- `GET /sla/incidents`
- `GET /sla/incidents/{caseId}`
- `GET /sla/incidents/at-risk`
- `GET /sla/incidents/paused`
- `GET /sla/incidents/breached`
- `GET /sla/severity-summary`
- `GET /sla/policies`
- `POST /sla/policies`

It is a projection and policy service for now. Incident writes still belong to the monolith.

## SLA Domain Events

When the computed SLA status changes, the service captures a durable outbox event and publishes it to Kafka topic `sla-events`.

Examples:

- `SLA_AT_RISK`
- `SLA_BREACHED`
- `SLA_PAUSED`
- `SLA_MET`

Events are keyed by `caseId` so consumers preserve per-incident ordering.
