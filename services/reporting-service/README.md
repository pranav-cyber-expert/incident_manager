# Reporting Service

This is the second extracted microservice scaffold for the Incident Manager platform.

## Purpose

The reporting service is intended to consume incident-domain Kafka events and build read models for dashboards, trend reporting, and operational analytics.

## Responsibilities

- consume incident events from Kafka
- maintain dashboard-oriented projections
- expose summary, high-severity, and filtered reporting endpoints
- evolve toward MTTA, MTTR, breach trends, and team performance metrics

## Current Scope

This scaffold provides:

- Spring Boot service skeleton
- Kafka consumer configuration
- projection model for incident summaries
- REST endpoints for summary, high-severity, filtered incident search, grouped summaries, and analytics trends

## Current Read Endpoints

- `GET /reporting/summary`
- `GET /reporting/analytics/operational`
- `GET /reporting/analytics/trends?days=7`
- `GET /reporting/high-severity`
- `GET /reporting/incidents`
- `GET /reporting/teams/summary`
- `GET /reporting/severity/summary`

It is a read-model service and should not own incident writes.
