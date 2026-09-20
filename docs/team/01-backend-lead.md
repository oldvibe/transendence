# M1 — Backend lead & infrastructure

> Owner of everything the other four members build **on top of**. You unblock the team.
> Read [`00-conventions.md`](00-conventions.md) and [`../project.md`](../project.md) first.

## You own

| Area | Paths |
|---|---|
| App wiring | `atlas-api/src/main/java/ma/wcupatlas/config/` (Security, CORS, WebSocket, OpenAPI, Jackson) |
| Shared kernel | `atlas-api/…/shared/` — `AuditableEntity`, `PageResponse`, exceptions, `GlobalExceptionHandler`, JWT filter **hook point** in the security chain (the filter itself belongs to M2) |
| Build & config | `atlas-api/pom.xml`, `application.yml`, `application-dev.yml` |
| DevOps | `docker-compose.yml`, `.env.example`, `.github/workflows/ci.yml` |
| Database | Flyway coordination, `V1__create_core_schema.sql` (users, roles, user_roles, cities, matches) |

## Your phase-1 deliverables (days 1–2)

- [ ] Backend boots with PostgreSQL via `docker compose up -d db`
- [ ] Flyway V1 applied; `ddl-auto: validate` passes
- [ ] Security wiring with public routes open (`GET` catalog endpoints, Swagger, `/actuator/health`)
- [ ] Error shape (`GlobalExceptionHandler`) + pagination shape (`PageResponse`) match the contract
- [ ] CI green: build + tests on every PR; `main` protected
- [ ] `.env.example` up to date

## What others depend on you for

- **M2** owns and plugs the JWT filter into the security chain you configure — keep the hook point obvious and documented. You own the chain, not the filter.
- **M3** coordinates every migration with you — you approve V2/V3 numbering and review migration PRs.
- **M4/M5** rely on the error and pagination shapes; changing them is a contract change — announce first.

## Interfaces you expose

- `GlobalExceptionHandler` → error JSON: `{ timestamp, status, code, message, path, fieldErrors }`
- `PageResponse<T>` → `{ content, page, size, totalElements, totalPages }`
- Spring profiles: `dev` (local defaults) / `prod` (env-var driven)

## Watch out for

- Checksum mismatches: a merged migration was edited — restore it, or `flyway repair` in dev only.
- CORS: local dev should go through the Angular proxy (`proxy.conf.json`), so CORS config mainly matters for direct calls / prod origins (`APP_CORS_ORIGIN` — matches `app.cors.origin` in `application.yml`).
