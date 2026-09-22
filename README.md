# AtlasMatch — World Cup 2030 Travel & Community Platform

Choose a match or city → discover the city → plan your trip → connect with other fans.

## Stack

| Layer     | Tech                                                          |
|-----------|---------------------------------------------------------------|
| Backend   | Java 17, Spring Boot 4, Spring Security (JWT), JPA, WebSocket  |
| Frontend  | Angular (standalone), TypeScript, SCSS, @stomp/stompjs         |
| Database  | PostgreSQL 17 with Flyway migrations (`ddl-auto: validate`)    |
| Dev stack | Docker Compose — PostgreSQL + backend + frontend, via `make`   |

---

## Running the project (Getting Started)

### 1. Prerequisites

* **Docker Desktop** (Windows/macOS) or **Docker Engine + Compose v2** (Linux).
* **GNU Make**
  * Linux / macOS: already installed (`make --version`).
  * Windows: use **WSL2** (recommended), or Git Bash with `choco install make`.
    Without Make, you can run the equivalent `docker compose …` commands listed in
    `make help`.
* **Git**.

You do **not** need Java, Maven, Node.js or PostgreSQL installed — the backend and
the frontend both run inside containers. The database is created automatically.

### 2. Clone

```bash
git clone <repo-url> atlasmatch
cd atlasmatch
```

### 3. Run

```bash
make
```

That is the entire setup. `make` is the same as `make up`. The first run takes a few
minutes (it builds the backend and frontend images); later runs start in seconds.

Open **http://localhost:4200**.

No `.env` file is required: every setting has a working development default. If you
want to override a port or credential, copy the template first — see
[Environment variables](#environment-variables).

### What `make` does automatically

| Step | What happens |
|------|--------------|
| 1 | Checks the host ports are free and fails fast with the exact fix if not. |
| 2 | Starts **PostgreSQL 17** on a persistent named volume (`atlas_pgdata`) — while the two images build in the background. |
| 3 | Builds the backend image (`atlas-api/Dockerfile`: Maven build → JRE 17 runtime; dependencies cached across builds). |
| 4 | Builds the frontend image (`atlas-web/Dockerfile`: Node 22 + `npm ci`). |
| 5 | Creates the **`atlas` database and `atlas` user** on first start — no `psql`, no manual `CREATE DATABASE`. |
| 6 | Waits for the PostgreSQL **healthcheck** (`pg_isready`) to pass. |
| 7 | Starts **Spring Boot**, which runs **Flyway V1 → V2 → V3** automatically, then validates the schema with Hibernate (`ddl-auto: validate`). |
| 8 | Flyway **loads the seed data** (2 roles, 6 host cities, 12 matches, hotels, restaurants, transport lines, places) — idempotently. |
| 9 | Starts the **Angular dev server** on port 4200, proxying `/api` and `/ws` to the backend container. |
| 10 | Waits for the backend container to be healthy and prints the URLs. |

The startup order is enforced by Docker Compose health conditions, not by timing:

```text
make
 └── db  (PostgreSQL) ──► healthcheck: pg_isready ──► healthy
      └── api (Spring Boot) ──► Flyway V1, V2, V3 ──► JPA validate ──► healthy
           └── web (Angular dev server) ──► http://localhost:4200
```

### URLs

| What | URL | Notes |
|------|-----|-------|
| Frontend | http://localhost:4200 | Angular dev server, live reload |
| Backend API | http://localhost:8080 | base path `/api` once the modules land |
| Swagger UI | http://localhost:8080/swagger-ui.html | **not available yet** — see [Known gaps](#known-gaps) |
| Health check | http://localhost:8080/actuator/health | `make verify` checks it automatically |
| PostgreSQL | `localhost:5432` | database `atlas`, user `atlas`, password `atlas` |

### Makefile commands

| Command | What it does |
|---------|--------------|
| `make` | Start the complete project (default target, same as `make up`). |
| `make up` | Start PostgreSQL, backend and frontend in the background. |
| `make down` | Stop the project. **Keeps** the database volume. |
| `make logs` | Follow all service logs (`make logs SERVICE=api` for one service). |
| `make status` | Containers + PostgreSQL health + the Flyway history table. |
| `make verify` | Full acceptance check: containers, migrations, tables, seed data, health endpoint. |
| `make db-reset` | Delete the database volume, recreate it, and re-run Flyway from V1. |
| `make clean` | Remove the containers, network and images built from this repo (sources and data are kept). |
| `make restart` | Restart the running containers. |
| `make build` | Rebuild the backend/frontend images without starting them. |
| `make help` | List every command and the effective ports. |
| `make ps` | `docker compose ps` — containers and their health. |

### Stopping the project

```bash
make down
```

The database is preserved in the `atlasmatch_atlas_pgdata` volume, so `make` brings
the same data back. (`Ctrl+C` is not needed — everything runs detached.)

### Resetting the database

```bash
make db-reset
```

This runs `docker compose down -v` (deletes the volume and all data), starts the stack
again, and lets Flyway rebuild the schema and seed data from `V1`. Use it whenever the
schema is in a bad state, after changing a migration, or to reproduce a clean install.

### Verifying that the database and infrastructure are ready

```bash
make verify
```

Expected output — every migration `success = t`, all 9 tables, and the seeded row counts:

```text
Flyway
 version |      description        | success
---------+-------------------------+---------
 1       | create core schema      | t
 2       | create catalog schema   | t
 3       | seed demo data          | t

Seed data
   roles 2 · cities 6 · matches 12 · hotels 8 · restaurants 7 · transport 7 · places 10
```

To inspect the database directly (credentials and database name live in the container,
so nothing has to be configured locally):

```bash
docker exec -it atlas-db psql -U atlas -d atlas \
  -c "SELECT version, description, success FROM flyway_schema_history ORDER BY installed_rank;"

docker exec -it atlas-db psql -U atlas -d atlas -c "\dt"
docker exec -it atlas-db psql -U atlas -d atlas -c "SELECT name, slug FROM cities ORDER BY name;"
```

`make status` is the quicker version of the first command.

### Environment variables

Running `make` needs **no** configuration. Copy `.env.example` to `.env` only to
override a default:

```bash
cp .env.example .env
```

`docker compose` and the Makefile both read `.env` from the project root. Keep the
format `KEY=value` (no quotes, no inline comments). `.env` is git-ignored — never
commit it.

| Variable | Default | Purpose |
|---|---|---|
| `POSTGRES_DB` | `atlas` | Database name, created automatically. |
| `POSTGRES_USER` | `atlas` | Database user. |
| `POSTGRES_PASSWORD` | `atlas` | Development password — change it for anything shared. |
| `POSTGRES_PORT` | `5432` | Host port mapped to PostgreSQL (change if 5432 is taken). |
| `API_PORT` | `8080` | Host port of the backend. |
| `WEB_PORT` | `4200` | Host port of the frontend. |
| `SPRING_PROFILES_ACTIVE` | `dev` | Active Spring profile. |
| `APP_JWT_SECRET` | `change-me-…` | JWT signing key; ≥256 bits in any real environment. |
| `APP_CORS_ORIGIN` | `http://localhost:4200` | Browser origin allowed to call the API. |

The backend's `SPRING_DATASOURCE_URL` / `_USERNAME` / `_PASSWORD` are derived from the
`POSTGRES_*` values above by `docker-compose.yml`, so the API and the database can never
disagree. They only need to be set manually when you run the backend outside Docker
(commented out at the bottom of `.env.example`).

> Changing `POSTGRES_*` after the volume exists has no effect — PostgreSQL only applies
> them when it initialises an empty data directory. Run `make db-reset` afterwards.

### Troubleshooting

| Symptom | Cause | Fix |
|---|---|---|
| `make: command not found` | GNU Make is not installed | Linux/macOS: install `make`. Windows: use WSL2 or `choco install make`, or run the `docker compose` commands from `make help`. |
| `Cannot connect to the Docker daemon` | Docker Desktop is not running | Start Docker Desktop and re-run `make`. |
| `port is already allocated` / `5432 in use` | Another PostgreSQL (or another project) owns the port | Set `POSTGRES_PORT=5433` (or `API_PORT` / `WEB_PORT`) in `.env`, then `make`. |
| `make` hangs at “waiting for db” | PostgreSQL failed to start, usually a corrupted volume | `make logs SERVICE=db`, then `make db-reset`. |
| Flyway fails on startup and the API restarts in a loop | A migration failed; the whole migration transaction rolled back | `make logs SERVICE=api`, fix the SQL, then `make db-reset`. |
| `FATAL: password authentication failed for user "atlas"` | `.env` credentials no longer match the initialised volume | `make db-reset` (a fresh volume applies the new credentials). |
| `container name "/atlas-db" is already in use` | A stale container from a previous checkout | `make clean && make`. |
| Backend up but `/actuator/health` not reachable yet | Spring Boot is still migrating/starting | Wait for the container to report healthy (`make ps`), then retry. |
| Frontend container keeps restarting | `npm ci` failed while building, or the port is taken | `make logs SERVICE=web`, then `make build`. |

Full infrastructure reference: [`docs/DATABASE-INFRASTRUCTURE.md`](docs/DATABASE-INFRASTRUCTURE.md).

### Known gaps

Infrastructure is complete; some application code is still a scaffold. These are
**not** available until the owning team member lands them:

* `atlas-api/src/main/java/ma/wcupatlas/config/CorsConfig.java`, `OpenApiConfig.java` and
  `WebSocketConfig.java` are still empty files, and `pom.xml` has no
  `springdoc-openapi-starter-webmvc-ui`. Consequences:
  * Swagger UI is not published;
  * public `GET` catalog endpoints cannot be reached unauthenticated yet, because no
    endpoints exist at all — the catalog/auth modules contain only `.gitkeep` files.
  * `ddl-auto: validate` therefore validates an empty entity model. It will become a
    real check as soon as the catalog entities are added (Flyway's schema is ready).
* `config/SecurityConfig.java` is minimal on purpose: `/actuator/health` is public
  (the Docker healthcheck and `make verify` need it) and every other request stays
  authenticated until the auth module lands its filter chain.
* `make verify` checks everything that exists today and labels these items
  explicitly instead of reporting a false pass.

### Optional: running the backend or frontend on the host

Hot reload is faster when the tools run on your machine (Java 17+ / Node 22+ required);
everything talks to the same database because port 5432 is published.

```bash
make up                      # starts PostgreSQL + backend + frontend in Docker
cd atlas-api && ./mvnw spring-boot:run        # backend on the host instead (dev profile)
cd atlas-web && npm install && npm start      # frontend on the host instead
```

---

## Structure

- `atlas-api/`  modular monolith: `modules/<feature>/{controller,service,repository,entity,dto,mapper}`
- `atlas-web/`  `core/` (auth, interceptors, guards, layout), `shared/` (dumb components), `features/` (lazy pages)
- `docs/`       project contracts, architecture, database, UML, per-member docs
- `docker-compose.yml` + `Makefile` — the whole development stack in one command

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
- **Infrastructure:** M1 owns `docker-compose.yml`, the root `Makefile`, `.env.example`
  and the Dockerfiles. Everybody uses them via `make` — don't add machine-specific
  setup steps, and don't commit a `.env`.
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
| [docs/DATABASE-INFRASTRUCTURE.md](docs/DATABASE-INFRASTRUCTURE.md) | Docker/PostgreSQL/Flyway wiring, config, verification, reset, troubleshooting |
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
- Never run `setup-structure.sh` on a populated repository — it is the original
  one-shot scaffold and truncates the Flyway migrations. It now refuses to run unless
  the migrations are empty.
