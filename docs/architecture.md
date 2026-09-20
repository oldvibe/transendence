# Architecture — AtlasMatch

> Deep-dive on module boundaries and deployment. High-level overview lives in
> [`project.md`](project.md#5-architecture).

## Style: modular monolith

One Spring Boot app (`atlas-api`) split into feature modules. **No microservices** — the
team is 5 people and the deployment target is a single container. Modules give us the
boundaries of services with none of the operational cost.

```
Angular SPA (port 4200)
      │  REST /api  +  WebSocket /ws (STOMP)
      ▼                      ▲
   [dev: Angular proxy] ─────┘   (prod: nginx / reverse proxy)
      ▼
Spring Boot modular monolith (port 8080)
      │  JPA (validate only) / Flyway
      ▼
PostgreSQL 17 (port 5432)
```

## Module map

| Module | Owns | Depends on |
|---|---|---|
| `auth` | login, register, refresh/logout, JWT service + filter | `user` (repos only) |
| `user` | `User`, `Role`, user_roles, `/users/me` profile | — (nothing) |
| `cities`, `matches` | World Cup context: host cities, stadiums, fixtures | — |
| `hotels`, `restaurants`, `transport`, `places` | catalog + list filters | — |
| `trips` | personal day-by-day planner | `user`, catalog (read-only) |
| `reviews` | multi-criteria ratings + comments | `user`, catalog (read-only) |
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
4. **Catalog is read-only from other modules' perspective** (trips/reviews reference
   hotel/restaurant/match ids; they don't modify catalog rows).
5. **`shared/` has no dependencies on any module** — it is the bottom layer:
   `AuditableEntity`, `PageResponse`, `GlobalExceptionHandler`, error codes, JWT wiring.
6. **Flyway owns the schema.** Entities are validated against it
   (`spring.jpa.hibernate.ddl-auto: validate`), never generated from.

## Request flow (backend)

```
FilterChain (SecurityConfig)
  → JwtAuthenticationFilter        (M2)  — populates SecurityContext or 401
  → Controller                     (module) — validates @Valid DTOs
  → Service                        (module) — @Transactional business logic
  → Repository                     (module) — Spring Data JPA
  → Mapper → DTO → JSON
  ↘ on any exception: GlobalExceptionHandler (shared) → standard error shape
```

## Frontend structure (atlas-web)

```
src/app/
├── core/        auth state, authInterceptor, guards, global services, layout (M4 — frontend foundation)
├── shared/      dumb/reusable components: place-card, match-card, filters, paginator (M5 — frontend features)
└── features/    lazy-loaded pages: cities & matches (M5); trips, community… assigned when their phase starts
```

- Standalone components + signals, no NgModules.
- All HTTP goes through the dev proxy (`proxy.conf.json`: `/api` and `/ws` → `:8080`);
  environments provide `apiUrl` / `wsUrl`.
- Feature pages may use `core/` and `shared/`; they never import each other.

## Deployment plan

### Now (local dev)
- `docker compose up -d db` → Postgres 17 with healthcheck.
- Backend via `./mvnw spring-boot:run` (profile `dev`), frontend via
  `ng serve --proxy-config proxy.conf.json`.

### Phase: single-server (first demo)
- `docker compose` gains `api` (multi-stage Dockerfile on Java 21) and `web`
  (Angular build served by nginx; nginx proxies `/api` and `/ws` to `api`).
- One Postgres instance + named volume; Flyway migrates on api startup.
- Profile `prod`: all config from env vars (`SPRING_DATASOURCE_*`, `APP_JWT_SECRET`,
  `APP_CORS_ORIGIN` — names match `application.yml` keys).

### Phase: hosted (Render / similar)
- Managed Postgres; api as a web service (Docker); web as static site + reverse proxy
  for `/api` and `/ws` (WebSocket upgrade must be supported).
- Secrets only as platform env vars; `.env` never committed.

## Related docs
- API contract details: [`api-conventions.md`](api-conventions.md)
- Schema & migrations: [`database.md`](database.md)
- Diagrams: [`uml/`](uml/) (class, use case, sequence, deployment)
