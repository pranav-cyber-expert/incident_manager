# OKD Deployment Guide

This folder prepares the IMS platform for OKD/OpenShift-style deployment.

## What This Overlay Does

- reuses the shared Kubernetes base manifests
- removes the generic Kubernetes `Ingress`
- adds an OpenShift `Route` for `api-gateway`
- keeps internal services private inside the cluster

## What You Will See In The OKD Console

After deployment into the `ims` project/namespace, the OKD console should show:

- Deployments:
  - `postgres`
  - `redis`
  - `kafka`
  - `incident-service`
  - `identity-service`
  - `notification-service`
  - `reporting-service`
  - `sla-service`
  - `api-gateway`
- Services:
  - one service for each deployment above
- Route:
  - `ims-api-gateway`
- Config:
  - `ims-platform-config`
  - `ims-platform-secret`
- Autoscalers:
  - `api-gateway`
  - `reporting-service`
- Network policies:
  - baseline internal access restrictions from the shared base

## Apply Commands

```bash
oc apply -k deploy/okd
```

If your cluster must pull images from a registry instead of using local names, copy the example overlay and replace image paths with your registry values:

```bash
cp deploy/okd/kustomization.registry-example.yaml deploy/okd/kustomization.yaml
oc apply -k deploy/okd
```

For local image tagging and pushing from this workstation, use:

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\push-okd-images.ps1 -Registry image-registry.openshift-image-registry.svc:5000 -Push
```

For a step-by-step operational flow, see:

- [`rollout-checklist.md`](/C:/Pranav/incidentmanager/deploy/okd/rollout-checklist.md)

## Verify Commands

```bash
oc get project
oc get all -n ims
oc get route -n ims
oc get pods -n ims
oc describe pod <pod-name> -n ims
oc logs deployment/api-gateway -n ims
```

## Console Checks

In the OKD web console, open the `ims` project and verify:

- pods move to `Running`
- services are created for each backend component
- the route points to `api-gateway`
- pod logs show Spring Boot services starting successfully
- readiness/liveness probes turn green after startup

## Current Limitation

This repo currently provides the backend platform and observability tooling, not a separate business frontend UI.

That means in OKD you will mainly inspect:

- pods
- deployments
- services
- route
- logs
- resource health

The public entry point is the gateway/backend API, not a React or Angular frontend.
