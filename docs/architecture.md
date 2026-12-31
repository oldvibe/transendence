# Architecture — AtlasMatch

> Deep-dive on module boundaries and deployment. High-level overview lives in
> [`project.md`](project.md#5-architecture).

## Style: modular monolith

One Spring Boot application (`backend`) is split into feature modules. The five-person team uses a **modular monolith**, not a microservice architecture. The modules provide clear responsibility boundaries while the backend deploys as one service.

```mermaid
flowchart TD
    Browser[Browser] -->|HTTPS :4200| Caddy[Caddy]
    Caddy -->|Pages| Web[Angular :4200]
    Caddy -->|REST /api + WebSocket /ws| API[Spring Boot :8080]
    API -->|JPA + Hibernate| DB[(PostgreSQL :5432)]
    API -->|Flyway migrations| DB
```

Caddy routes browser requests to the web or API container. The API talks to PostgreSQL on the internal Compose network. The database also exposes an optional host-local port for tooling.

## Module map

| Module | Owns | Depends on |
|---|---|---|
| `auth` | login, register, session/logout | `user` (repos only) |
| `user` | `User`, `Role`, user_roles, `/users/me` profile | — (nothing) |
| `cities`, `matches` | World Cup context: host cities, stadiums, fixtures | — |
| `hotels`, `restaurants`, `transport`, `places` | catalog + list filters | — |
| `trips` | personal day-by-day planner | `user`, catalog (read-only) |
| `community` | channels, discussions, reactions, reports | `user` |
| `chat` | WebSocket adapter (STOMP topics, presence) | `community`, `auth` |
| `admin` | admin operations on any resource | everything (read) |
| `ai` (later) | itinerary generation from platform data | catalog, trips (read-only) |

## Module layout (enforced for every module)

```
modules/<name>/
├── controller/   REST endpoints — thin, no business logic
├── service/      business logic + transactions
├── repository/   Spring Data JPA interfaces
├── entity/       JPA entities
├── dto/          request/response records
└── mapper/       entity ↔ DTO
```

## Dependency rules

1. **`User`/`Role` live only in `modules/user`.** `auth` uses `UserRepository`; nothing
   ever redefines them. Other modules take `userId: UUID` — they never join to the user
   table in JPQL, only by id.
2. **Controllers never return JPA entities** — always DTOs from `mapper/`.
3. **Cross-module reads go through services or repositories of the owning module**, not
   by copying entities. A "later" refactor to services-per-module must stay possible:
   no module reaches into another module's entities directly.
4. **Catalog is read-only from other modules' perspective** (trips reference
   hotel/restaurant/match ids; they don't modify catalog rows).
5. **`shared/` has no dependencies on any module** — it is the bottom layer:
   `AuditableEntity`, `PageResponse`, `GlobalExceptionHandler`, error codes.
6. **Flyway owns the schema.** Entities are validated against it
   (`spring.jpa.hibernate.ddl-auto: validate`), never generated from.

## Request flow (backend)

```
FilterChain (SecurityConfig)
  → HttpSessionSecurityContextRepository — restores the session SecurityContext
  → Controller                     (module) — validates @Valid DTOs
  → Service                        (module) — @Transactional business logic
  → Repository                     (module) — Spring Data JPA
  → Mapper → DTO → JSON
  ↘ on any exception: GlobalExceptionHandler (shared) → standard error shape
```

## Frontend structure (frontend)

```
src/app/
├── core/        auth state, authInterceptor, guards, global services, layout (M4 — frontend foundation)
├── shared/      dumb/reusable components: place-card, match-card, filters, paginator (M5 — frontend features)
└── features/    lazy-loaded pages: cities & matches (M5); trips, community… assigned when their phase starts
```

- Standalone components + signals, no NgModules.
- In the default Compose setup, Caddy routes `/api/*` and `/ws*` to the backend and other requests to Angular. For standalone frontend development, `proxy.conf.json` provides the local API proxy.
- Feature pages may use `core/` and `shared/`; they never import each other.

## Deployment and configuration

### Current local/demo setup

| Service | Role | Interface |
| --- | --- | --- |
| `caddy` | HTTPS reverse proxy with local CA | Host `HTTPS_PORT` (default 4200), HTTP redirect on 8081 |
| `web` | Angular development server | Internal :4200 |
| `api` | Spring Boot backend and Flyway startup | Internal :8080 |
| `db` | PostgreSQL 17, named data volume | Internal :5432; host-local :5431 by default |

Run `make` from the repository root, then open `https://localhost:4200`. Configuration comes from `.env` (ignored by Git); see the [root setup instructions](../README.md#instructions) and [infrastructure guide](DATABASE-INFRASTRUCTURE.md).

### Future production deployment

The default Compose setup uses the development frontend server and locally issued TLS. A production release needs an appropriate static frontend deployment, trusted public TLS, a managed or backed-up database, secret management, monitoring, and verification that REST and WebSocket routing work under production settings. Those are deployment considerations, not claims about the current demo.

## Related docs
- API contract details: [`api-conventions.md`](api-conventions.md)
- Schema & migrations: [`database.md`](database.md)
- Diagrams: [`uml/`](uml/) (class, use case, sequence, deployment)
