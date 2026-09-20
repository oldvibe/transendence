# AtlasMatch — World Cup 2030 Travel & Community Platform

Choose a match or city → discover the city → plan your trip → connect with other fans.

## Stack

| Layer    | Tech                                                         |
|----------|--------------------------------------------------------------|
| Backend  | Java 21, Spring Boot, Spring Security (JWT), JPA, WebSocket   |
| Frontend | Angular (standalone), TypeScript, SCSS, @stomp/stompjs                        |
| Database | PostgreSQL 17 with Flyway migrations                          |

## Quick start

    docker compose up -d db
    cd atlas-api && ./mvnw spring-boot:run
    cd atlas-web && npm install && npm start

- API:     http://localhost:8080
- Swagger: http://localhost:8080/swagger-ui.html
- Web:     http://localhost:4200

Environment variables: `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`,
`SPRING_DATASOURCE_PASSWORD`, `APP_JWT_SECRET`, `APP_CORS_ORIGIN` (see `.env.example`).

## Structure

- atlas-api/  modular monolith: modules/<feature>/{controller,service,repository,entity,dto,mapper}
- atlas-web/  core/ (auth, interceptors, guards, layout), shared/ (dumb components), features/ (lazy pages)
- docs/       project contracts, architecture, database, UML, per-member docs

## Team & ownership (canonical)

This table is the **single source of truth** for who owns what. If any other doc,
diagram, or old file disagrees, this table and [`docs/team/`](docs/team/00-conventions.md) win.

| # | Owner               | Scope                                                        |
|---|---------------------|--------------------------------------------------------------|
| 1 | Backend lead        | root/config, security, CI, Docker, database                   |
| 2 | Backend auth        | auth, user, JWT, roles                                        |
| 3 | Backend catalog     | cities, matches, hotels, restaurants, transport, places       |
| 4 | Frontend foundation | core/, routing, interceptors, guards, layout                  |
| 5 | Frontend features   | shared/ components, cities and matches pages                  |

Per-member docs: [01-backend-lead](docs/team/01-backend-lead.md) ·
[02-backend-auth](docs/team/02-backend-auth.md) ·
[03-backend-catalog](docs/team/03-backend-catalog.md) ·
[04-frontend-foundation](docs/team/04-frontend-foundation.md) ·
[05-frontend-features](docs/team/05-frontend-features.md)

### Ownership boundaries (where people usually get confused)

- **JWT:** M1 owns the security filter chain and the hook point where the JWT filter is
  registered; **M2 owns the JWT service + filter itself**, plus everything in
  `modules/auth/` and `modules/user/`.
- **Database:** M3 owns catalog migrations (V2, V3); **every migration is co-reviewed by
  M1** (Flyway coordinator). Nobody else creates migration files.
- **Frontend:** M4 owns everything in `atlas-web/src/app/core/` (auth state, interceptor,
  guards, layout, proxy). M5 owns `shared/` components and the `features/cities/` +
  `features/matches/` pages.
- **Later phases** (trips, reviews, community, chat, map, AI): ownership is assigned
  before the phase starts — see the roadmap in [`docs/project.md`](docs/project.md).
  Don't start them on your own.

## Docs

| Doc | What's inside |
|---|---|
| [docs/README.md](docs/README.md) | Docs index — where to find everything |
| [docs/project.md](docs/project.md) | Full contracts: API shapes, DB rules, roadmap, DoD |
| [docs/architecture.md](docs/architecture.md) | Module boundaries, dependency rules, deployment |
| [docs/api-conventions.md](docs/api-conventions.md) | Endpoint catalog, error/pagination shapes |
| [docs/database.md](docs/database.md) | ERD notes, migration rules, seed strategy |
| [docs/uml/](docs/uml/README.md) | PlantUML diagrams (class, use case, sequence, deployment) |
| [docs/team/00-conventions.md](docs/team/00-conventions.md) | Team rules — read this first |

## Rules

- Flyway owns the schema (`ddl-auto: validate`). Never edit the DB by hand.
- The user module owns `User` and `Role`. The auth module owns only login, JWT and
  RefreshToken.
- Business entities live in community. The chat module is only a WebSocket adapter.
- Controllers return DTOs, never JPA entities.
- Git: GitHub Flow — `main` protected, `feature/…` branches, Conventional Commits
  ([CONTRIBUTING.md](CONTRIBUTING.md)).
