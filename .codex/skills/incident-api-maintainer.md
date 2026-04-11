# Skill: Incident API Maintainer

Use this skill when working on API features, bug fixes, or documentation for the incident management backend.

## Focus Areas

- controllers under `src/main/java/com/pranav/incidentmanager/controller`
- services under `src/main/java/com/pranav/incidentmanager/service`
- DTOs under `src/main/java/com/pranav/incidentmanager/dto`
- entities and repositories when data shape changes

## Workflow

1. Inspect the controller endpoint and the linked service method.
2. Check whether the change affects DTOs, entity fields, validation, or authorization.
3. Review `CaseService` business rules if the change touches case workflow.
4. Update `README.md` when request/response contracts or setup expectations change.
5. Verify with Maven where possible.

## Project-Specific Reminders

- `POST /cases` is restricted to `SERVICE_DESK`
- team endpoints are admin-only
- status and reassignment constraints are enforced in service logic
- response mapping for cases is done in `CaseController`
