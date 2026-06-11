# OKD Rollout Checklist

This is the practical deployment flow for the current IMS microservice platform on OKD/OpenShift.

## Target Runtime

The application runtime is expected to contain these backend services:

- `api-gateway`
- `incident-service`
- `identity-service`
- `notification-service`
- `reporting-service`
- `sla-service`

Internal platform dependencies in the current learning setup:

- `postgres`
- `kafka`
- `redis`

## Before You Apply

1. Make sure you are logged in to the cluster:
   ```bash
   oc whoami
   oc project
   ```
2. Make sure the images you reference in the manifests exist in a registry the cluster can pull from.
3. Decide whether you are using:
   - local/demo images pushed to an internal registry
   - prebuilt images from an external registry

If you are pushing the locally built images from this workstation, use:

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\push-okd-images.ps1 -Registry image-registry.openshift-image-registry.svc:5000 -Push
```

Then update the OKD overlay to point at that registry, using:

- [`kustomization.registry-example.yaml`](/C:/Pranav/incidentmanager/deploy/okd/kustomization.registry-example.yaml)

## Recommended Rollout Order

1. Apply the namespace, config, secrets, and base resources:
   ```bash
   oc apply -k deploy/okd
   ```
2. Wait for infrastructure pods first:
   ```bash
   oc get pods -n ims -w
   ```
   Focus first on:
   - `postgres`
   - `kafka`
   - `redis`
3. Wait for application services next:
   - `identity-service`
   - `incident-service`
   - `notification-service`
   - `reporting-service`
   - `sla-service`
   - `api-gateway`
4. Verify the route last:
   ```bash
   oc get route -n ims
   ```

## Pod Verification

Useful commands:

```bash
oc get pods -n ims
oc get deploy -n ims
oc get svc -n ims
oc describe pod <pod-name> -n ims
oc logs deployment/incident-service -n ims
oc logs deployment/api-gateway -n ims
```

Healthy signs:

- pods reach `Running`
- readiness probe becomes green
- gateway route is created
- Spring Boot startup completes without repeated restart loops

## Service Verification

Inside the cluster, verify service discovery names:

- `api-gateway`
- `incident-service`
- `identity-service`
- `notification-service`
- `reporting-service`
- `sla-service`

That naming should match:

- Kubernetes Services
- ConfigMap base URLs
- gateway downstream routing
- internal network policies

## What To Look For In OKD Console

In the Developer or Administrator view for project `ims`, verify:

- all Deployments are present
- Pods show `Ready`
- Services exist for each deployment
- Route `ims-api-gateway` points to `api-gateway`
- no CrashLoopBackOff on `incident-service` or `api-gateway`
- logs show downstream URLs pointing at cluster service names, not localhost

## Important Current Limitation

These manifests are intentionally good learning/development manifests, not final production GitOps manifests.

Current simplifications:

- PostgreSQL is not yet modeled with persistent volumes in these manifests
- Kafka is single-broker and non-production
- secrets are plain demo values
- image pull strategy is not yet external-registry-driven

That is acceptable for the current learning goal, but the next enterprise-hardening layer should replace those shortcuts.
