# Team Conventions — read this first (everyone)

> Start here on day one, before touching any code. Then read your own doc (`01`–`05`)
> and [`../project.md`](../project.md).

## First-day setup

```bash
git clone <repo-url> && cd <repo>
docker compose up -d db          # PostgreSQL
cd atlas-api && ./mvnw spring-boot:run      # backend  :8080 (Swagger: /swagger-ui.html)
cd ../atlas-web && npm install && ng serve --proxy-config proxy.conf.json   # frontend :4200
```

- Backend boots against seeded demo data (6 host cities) — if you see an empty database, check `.env` then re-run Flyway.
- Verify: `http://localhost:8080/actuator/health` returns `UP`, and `http://localhost:4200` shows the Angular shell.

## Rules that apply to everyone

1. **Contracts are frozen.** The endpoints, error shape and pagination shape in [`../project.md`](../project.md#9-api-conventions) are the contract. Announce any change in the team channel **before** merging.
2. **Controllers never return JPA entities.** Always DTOs via the module's `mapper/`.
3. **Flyway owns the schema.** `ddl-auto: validate`. Never hand-edit the DB; never edit or renumber a merged migration.
4. **`User`/`Role` live only in `modules/user`.** Other modules reference them via repositories, never redefine them.
5. **Branch naming:** `feature/…`, `fix/…`, `chore/…`, `docs/…` — one branch per feature, PR into `main`.
6. **Commits:** Conventional Commits (`feat(auth): add refresh token endpoint`).
7. **PR = 1 approving review + green CI.** Keep PRs small; review within a day.
8. **Never commit:** `.env`, secrets, `node_modules/`, `target/`, `dist/`, `.angular/`, IDE folders.
9. **Definition of Done** applies to every feature, for every member (see [`../project.md`](../project.md#14-definition-of-done)): tests, validation, Swagger accuracy, loading/empty/error states on the frontend, works against seeded data.

## Daily ritual (10 min, whole team)

Yesterday / today / blockers / contract changes. Post in the team channel if you miss it.

## Where to ask

| Topic | Go to |
|---|---|
| Security config, CORS, Docker, CI, DB access | M1 — [01-backend-lead.md](01-backend-lead.md) |
| Login, tokens, roles, `/users/me` | M2 — [02-backend-auth.md](02-backend-auth.md) |
| Cities/matches/hotels/restaurants/transport/places APIs & data | M3 — [03-backend-catalog.md](03-backend-catalog.md) |
| Angular bootstrap, interceptors, guards, routing, environments | M4 — [04-frontend-foundation.md](04-frontend-foundation.md) |
| Shared UI components, cities & matches pages | M5 — [05-frontend-features.md](05-frontend-features.md) |

## Testing expectations (all members)

| Layer | Tools | Minimum |
|---|---|---|
| Service units | JUnit 5 + Mockito | per service method with branching |
| Web slice | `@WebMvcTest` | per controller: 200 / 404 / 400 paths |
| Repository | `@DataJpaTest` | per repository: filters + pagination |
| Integration | Testcontainers / compose DB | auth flow + one catalog flow |
| Frontend components | TestBed | shared components with inputs/outputs |
| E2E | Playwright | home → cities → city detail → matches |
