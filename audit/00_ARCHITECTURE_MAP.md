# Architecture and review scope

Snapshot: 2026-12-15, local `dev` HEAD `786f6cc`, plus uncommitted fixes in this audit. Earlier audit: `docs/audit-2026-12-15/`. This report covers reviewed paths and executed checks, not every line or threat.

Angular 21 → Caddy HTTPS/reverse proxy → Spring Boot 4.1.1 MVC and Spring Security → services → Spring Data JPA/Hibernate → PostgreSQL 17. Flyway migrations currently run through V32. WebSocket/STOMP uses `/ws` and session authentication. See `docker-compose.yml`, `Caddyfile`, `backend/pom.xml`, `frontend/package.json`, `WebSocketConfig.java`, and `SecurityConfig.java`.

Backend modules: admin, auth, catalog, chat, cities, community, friend, hotels, matches, media, places, restaurants, transport, trips and user. Frontend routes are in `frontend/src/app/app.routes.ts`; catalog, trips, account, community, chat and admin have dedicated features. The attached older prompt's JWT-first architecture does not describe current session-cookie and CSRF flow; Google identity verification uses JWT separately.

This pass examined request security configuration, registration and validation, current routes and selected catalog/trip/database code, running HTTP endpoints, prior audit reports, dependencies and automated suites. A detailed line-by-line review of every module and exact runtime filter ordering were not completed.
