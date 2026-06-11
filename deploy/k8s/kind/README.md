# kind Local Deployment

This overlay is the local-cluster version of the IMS Kubernetes deployment.

It is intentionally lighter than the OKD/base setup:

- application services run with `1` replica each
- HPAs are removed
- it is designed for a single-node `kind` cluster on a developer machine

Apply it with:

```bash
kubectl apply -k deploy/k8s/kind --context kind-ims-local
```

Use `kubectl port-forward` to access the API gateway locally, for example:

```bash
kubectl port-forward -n ims service/api-gateway 18090:8090 --context kind-ims-local
```

After the port-forward is active, you can run the local Kubernetes smoke flow with:

```bash
powershell -ExecutionPolicy Bypass -File .\scripts\k8s-kind-smoke.ps1
```
