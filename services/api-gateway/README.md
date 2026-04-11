# API Gateway

This is a lightweight BFF/API gateway for the Incident Manager platform.

## Purpose

The gateway provides a single HTTP entry point for clients while the platform continues to evolve from monolith-plus-services into a fuller microservice architecture.

## Current Responsibilities

- expose client-friendly `/gateway/**` read endpoints
- proxy reporting reads to `reporting-service`
- proxy notification reads/retry operations to `notification-service`
- proxy SLA reads/policy upserts to `sla-service`
- proxy selected incident read/search operations to the current incident write owner
- propagate `X-Correlation-Id` to downstream services
- validate JWTs for `/gateway/**` routes
- enforce route-level authorization for sensitive actions
- forward incoming `Authorization` headers to downstream services during migration
- apply downstream HTTP connect/read timeouts
- apply lightweight per-client rate limiting for `/gateway/**`
- apply lightweight downstream circuit breaker protection for proxied service calls
- send `X-Internal-Service-Token` on downstream service calls
- normalize downstream failures into gateway error responses
- expose Prometheus-compatible metrics at `/actuator/prometheus`

## Current Endpoints

- `GET /gateway/reporting/summary`
- `GET /gateway/reporting/analytics/operational`
- `GET /gateway/reporting/high-severity`
- `GET /gateway/reporting/incidents`
- `GET /gateway/reporting/teams/summary`
- `GET /gateway/reporting/severity/summary`
- `GET /gateway/notifications`
- `GET /gateway/notifications/summary`
- `GET /gateway/notifications/cases/{caseId}`
- `POST /gateway/notifications/{id}/retry`
- `GET /gateway/sla/summary`
- `GET /gateway/sla/incidents`
- `GET /gateway/sla/incidents/{caseId}`
- `GET /gateway/sla/incidents/at-risk`
- `GET /gateway/sla/incidents/paused`
- `GET /gateway/sla/incidents/breached`
- `GET /gateway/sla/severity-summary`
- `GET /gateway/sla/policies`
- `POST /gateway/sla/policies`
- `GET /gateway/incidents/search`

## Resilience Defaults

The gateway uses environment-driven timeout settings:

- `GATEWAY_CONNECT_TIMEOUT_MS`
- `GATEWAY_READ_TIMEOUT_MS`
- `GATEWAY_RATE_LIMIT_ENABLED`
- `GATEWAY_RATE_LIMIT_REQUESTS_PER_MINUTE`
- `GATEWAY_CIRCUIT_BREAKER_FAILURE_THRESHOLD`
- `GATEWAY_CIRCUIT_BREAKER_OPEN_DURATION_MS`
- `GATEWAY_INTERNAL_SERVICE_TOKEN`

Downstream errors are normalized as `502 Bad Gateway` responses with a consistent payload containing error code, message, downstream status when available, correlation ID, and timestamp.

This is intentionally simple for now. The current rate limiter and circuit breaker are in-memory protections intended for local/demo hardening. A production gateway could later use distributed rate limiting, richer circuit breaker policies, OpenAPI aggregation, identity-provider integration, and service-to-service authentication.

## Security Direction

The gateway validates JWTs with the shared local Compose secret and protects `/gateway/**` routes. It also restricts sensitive routes such as notification retry and SLA policy upsert to manager/admin-style authorities.

It still forwards the incoming `Authorization` header so downstream services that already validate JWTs can continue enforcing access control during migration. It also sends `X-Internal-Service-Token` to extracted services. Future hardening should replace the local demo secrets with token introspection or JWKS support plus stronger service-to-service authentication such as mTLS, a service mesh, or signed internal tokens.

For local observability, Prometheus scrapes the gateway actuator metrics endpoint from Compose.
