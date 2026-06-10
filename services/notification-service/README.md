# Notification Service

This is the first extracted microservice scaffold for the Incident Manager platform.

## Purpose

The notification service is intended to consume incident-domain Kafka events and turn them into delivery actions and notification records.

## Responsibilities

- consume incident events from Kafka
- consume SLA status-change events from Kafka
- store inbound event receipts
- create notification dispatch records
- manage notification delivery state and retry timing
- support future channel integrations:
  - email
  - Slack
  - Teams
  - webhook
- expose operational endpoints for notification state

## Current Scope

This scaffold provides:

- Spring Boot service skeleton
- Kafka consumer configuration
- persistence model for received events and notification records
- delivery lifecycle fields for pending, retry, sent, and dead-letter notifications
- scheduled retry processing with backoff
- REST endpoints to inspect notifications, summaries, case-specific history, and manual retry
- SLA breach and at-risk notification projection from `sla-events`

## Consumed Topics

- `incident-events`: incident lifecycle events from the monolith/current incident write owner
- `sla-events`: SLA status-change events from `sla-service`

## Current Read Endpoints

- `GET /notifications`
- `GET /notifications?status=PENDING`
- `GET /notifications/summary`
- `GET /notifications/retry-queue`
- `GET /notifications/dead-letter`
- `GET /notifications/cases/{caseId}`
- `POST /notifications/{id}/retry`

It is intentionally lightweight so we can evolve it iteratively while keeping the main IMS stable.
