# Guardrails

## Safety

- Do not expose or duplicate secrets from `src/main/resources/application.yaml` in new files, logs, or docs.
- Prefer replacing hard-coded secrets with environment-based configuration if the task involves configuration cleanup.
- Do not commit generated build output changes under `target/` unless the user explicitly asks for that.

## Code Changes

- Preserve the current Spring Boot MVC + JPA architecture.
- Keep REST endpoint paths stable unless the user explicitly requests API changes.
- Respect existing business rules in `CaseService` unless the task is specifically about workflow changes.
- Keep role names consistent with the codebase: `ADMIN`, `MANAGER`, `ENGINEER`, `SERVICE_DESK`.
- Avoid introducing new dependencies unless there is a clear need.

## Security

- Any auth or authorization change should be checked against both `SecurityConfig` and service-layer rules.
- Be careful with JWT behavior because the current signing key is ephemeral.
- Treat `/users/{roleName}` as a sensitive public endpoint when suggesting changes.

## Testing And Verification

- Prefer `.\mvnw.cmd test` for verification on Windows.
- If tests fail due to local environment or Maven cache permissions, report that clearly instead of claiming full verification.
- When changing API contracts, include example requests or docs updates.

## Documentation

- Keep `README.md` aligned with actual endpoints and rules in code.
- Update `.codex/project-context.md` when architecture, setup, or workflow assumptions change.
