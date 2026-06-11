# Deployment Architecture

This folder contains the first deployment-ready manifests for moving the platform beyond Docker Compose.

## Structure

- `k8s/base`: Kubernetes-ready baseline manifests
- `okd`: OpenShift/OKD overlay with Route and deployment instructions

## Deployment Model

The intended enterprise exposure pattern is:

- Ingress or OKD Route exposes only `api-gateway`
- internal services remain private in the cluster
- PostgreSQL, Kafka, and Redis run as internal platform dependencies or are replaced by managed platform services later

## Redis Usage

Redis is introduced as a selective cache layer, not a system of record.

Current cache candidates:

- identity roles
- identity teams
- SLA policy lookups

These are safe because they are read-mostly reference data and can be explicitly evicted on writes.

## Notes

- these manifests are a strong starting point, not the final production GitOps setup
- secrets are currently simplified for local/learning use and should be externalized in a real cluster
- health and readiness probes are already included for core application services
- Kafka topic bootstrap is now part of the Kubernetes base so consumers do not race against topic auto-creation on startup
- initial HPAs are included for `api-gateway` and `reporting-service`
- basic network policies are included to keep internal services reachable only through intended paths
- the OKD overlay removes generic Ingress usage and exposes the platform through an OpenShift Route instead
- the active incident write runtime is now `incident-service`, not the earlier `incident-manager` container name
