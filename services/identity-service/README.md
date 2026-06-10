# Identity Service

`identity-service` owns authentication and access-management concerns for the Incident Manager platform.

## Current Responsibilities

- authenticate users and issue JWTs
- manage roles
- manage teams
- manage users and their assigned role
- expose Prometheus-compatible actuator metrics

## Current Endpoints

- `POST /auth/login`
- `POST /users/{roleName}`
- `POST /roles`
- `GET /roles`
- `POST /teams`
- `GET /teams`
- `GET /teams/{id}`

## Notes

- `POST /auth/login` and `POST /users/{roleName}` are public for the current local demo flow
- `/teams/**` remains admin-only
- the service uses the same local JWT secret pattern as the rest of the platform so gateway and downstream validation remain compatible
