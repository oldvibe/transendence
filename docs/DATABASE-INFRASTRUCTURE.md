# Database & Infrastructure

> How the AtlasMatch database is wired together — PostgreSQL in Docker, the Spring Boot
> backend, and Flyway migrations. Follow this when the database "is not being created",
> when Flyway fails, or when you set up the project on a new machine.
>
> Related: [`database.md`](database.md) (schema rules & ERD notes) ·
> [`architecture.md`](architecture.md) (module boundaries & deployment) ·
> [`project.md`](project.md) (contracts).

---

## 1. Project database architecture

```
┌──────────────────────────┐        JDBC        ┌─────────────────────────┐
│  Spring Boot atlas-api   │  jdbc:postgresql   │  PostgreSQL 17 (Docker) │
│  port 8080               │ ─────────────────► │  container: atlas-db    │
│  Spring Data JPA         │   host:5432        │  database: atlas        │
│  Hibernate ddl-auto:     │                    │  user/pass: atlas/atlas │
│      validate            │                    │  volume: atlas_pgdata   │
│  Flyway (owns schema)    │ ── migrations ───► │  tables in schema public│
└──────────────────────────┘                    └─────────────────────────┘
```

- **PostgreSQL 17** runs in Docker via the `db` service in [`docker-compose.yml`](../docker-compose.yml).
- **Flyway owns the schema.** The backend runs migrations at startup; JPA only *validates*
  entities against the schema (`spring.jpa.hibernate.ddl-auto: validate`). Nobody edits the
  database by hand.
- **Migration files** live in `atlas-api/src/main/resources/db/migration/` and are applied
  in version order: `V1` → `V2` → `V3` → …
- Tables created by the current migrations:

| Version | Tables |
|---|---|
| `V1__create_core_schema.sql` | `roles`, `users`, `user_roles`, `cities`, `matches` |
| `V2__create_catalog_schema.sql` | `hotels`, `restaurants`, `transport`, `places` |
| `V3__seed_demo_data.sql` | (seed only) roles, 6 host cities, matches, hotels, restaurants, transport, places |

---

## 2. Starting PostgreSQL and the backend

### Prerequisites
Java 21, Docker Desktop (or Docker Engine + Compose), Git.

### Steps

```bash
# 1. Start PostgreSQL (detached, waits for the healthcheck)
docker compose up -d db
docker compose ps          # atlas-db should be "Up ... (healthy)"

# 2. Start the backend (Flyway migrates automatically on startup)
cd atlas-api
./mvnw spring-boot:run          # Windows: mvnw.cmd spring-boot:run

# 3. (optional) Frontend
cd ../frontend && npm install && npm start
```

The backend listens on `http://localhost:8080`. Flyway output appears in the startup log.

> The Compose project is named **`atlasmatch`** (see the top of `docker-compose.yml`), so the
> Docker network is `atlasmatch_default` and the data volume is `atlasmatch_atlas_pgdata`.

---

## 3. Required environment / configuration

Copy [`.env.example`](../.env.example) to `.env` and adjust. **Never commit `.env`.**

| Variable | Default | Meaning |
|---|---|---|
| `SPRING_PROFILES_ACTIVE` | `dev` | Active Spring profile. `dev` = local defaults + env overrides. |
| `SPRING_DATASOURCE_URL` | `jdbc:postgresql://localhost:5432/atlas` | JDBC URL. `localhost` when the API runs on the host; `db` when the API runs inside Compose. |
| `SPRING_DATASOURCE_USERNAME` | `atlas` | Must match `POSTGRES_USER` in `docker-compose.yml`. |
| `SPRING_DATASOURCE_PASSWORD` | `atlas` | Must match `POSTGRES_PASSWORD` in `docker-compose.yml`. |
| `APP_JWT_SECRET` | `change-me-…` | ≥256-bit random string in any real environment. |
| `APP_CORS_ORIGIN` | `http://localhost:4200` | Allowed frontend origin. |

Where these are used:

- `atlas-api/src/main/resources/application.yml` — common config, activates the `dev`
  profile by default (`spring.profiles.active: ${SPRING_PROFILES_ACTIVE:dev}`).
- `atlas-api/src/main/resources/application-dev.yml` — datasource with env-var overrides,
  `ddl-auto: validate`, `flyway.enabled: true`, `flyway.locations: classpath:db/migration`.
- `docker-compose.yml` — the `db` service (`POSTGRES_DB/USER/PASSWORD`, port mapping).

**Host name matters:** from your machine use `localhost:5432`; from another container in the
same Compose network use `db:5432`. Using the wrong one gives "connection refused".

---

## 4. How Flyway migrations work

1. On startup, Flyway looks in `classpath:db/migration` (i.e.
   `atlas-api/src/main/resources/db/migration/`).
2. Files must be named **`V<number>__<snake_description>.sql`** (two underscores).
3. Flyway sorts them by the numeric version (`V1`, `V2`, `V3`, `V10` …) — **not**
   alphabetically — and applies the ones not yet recorded.
4. Each applied migration is recorded in the `flyway_schema_history` table with a
   **checksum** and a `success` flag.
5. Migrations run in a transaction. If one fails, its changes roll back and **Flyway aborts
   startup** — this is why a broken migration can leave you with *no* new tables.

### Rules

- **Append-only.** Never edit or renumber a migration that has been merged/shared: its
  checksum is stored, and changing it triggers `Flyway validate failed: checksum mismatch`.
  Fix a mistake with a **new** `V<n>__…sql`.
- Each file must leave the schema valid (a migration that references a table must run after
  the migration that creates it).
- Seeds are **idempotent**: deterministic UUIDs + `ON CONFLICT DO NOTHING`, so re-running is
  safe.

---

## 5. Verify that all `.sql` files were executed

```bash
# 1. Files on disk
ls atlas-api/src/main/resources/db/migration/

# 2. What Flyway actually applied (every row must show success = t)
docker exec -it atlas-db psql -U atlas -d atlas \
  -c "SELECT version, description, type, success, installed_on FROM flyway_schema_history ORDER BY installed_rank;"
```

Expected after a clean start:

```
 version |      description        | type | success
---------+-------------------------+------+---------
 1       | create core schema      | SQL  | t
 2       | create catalog schema   | SQL  | t
 3       | seed demo data          | SQL  | t
```

The number of rows must equal the number of `V*.sql` files. If a file is missing from the
table, that migration did not run (or failed) — see §9.

You can also confirm from the backend startup log:

```
o.f.c.i.command.DbMigrate : Migrating schema "public" to version "3 - seed demo data"
o.f.c.i.command.DbMigrate : Successfully applied 3 migrations to schema "public", now at version v3
```

---

## 6. How to check the database and tables

```bash
# List tables (\dt)
docker exec -it atlas-db psql -U atlas -d atlas -c "\dt"

# Foreign keys
docker exec -it atlas-db psql -U atlas -d atlas \
  -c "SELECT conrelid::regclass AS table, pg_get_constraintdef(oid) AS def FROM pg_constraint WHERE contype='f' ORDER BY 1;"

# CHECK constraints
docker exec -it atlas-db psql -U atlas -d atlas \
  -c "SELECT conrelid::regclass AS table, conname FROM pg_constraint WHERE contype='c' ORDER BY 1;"

# Seed data row counts
docker exec -it atlas-db psql -U atlas -d atlas -c \
"SELECT 'cities' AS t, count(*) FROM cities
 UNION ALL SELECT 'matches', count(*) FROM matches
 UNION ALL SELECT 'roles', count(*) FROM roles
 UNION ALL SELECT 'hotels', count(*) FROM hotels
 UNION ALL SELECT 'restaurants', count(*) FROM restaurants
 UNION ALL SELECT 'transport', count(*) FROM transport
 UNION ALL SELECT 'places', count(*) FROM places ORDER BY t;"

# Browse data interactively
docker exec -it atlas-db psql -U atlas -d atlas
#   \dt              list tables
#   \d hotels        describe a table
#   SELECT * FROM cities;
#   \q               quit
```

Expected (from `V3`): `roles=2`, `cities=6`, `matches=12`, `hotels=30`,
`restaurants=30`, `transport=18`, `places=24`.

Tables that must exist: `users`, `roles`, `user_roles`, `cities`, `matches`, `hotels`,
`restaurants`, `transport`, `places` (+ `flyway_schema_history`).

---

## 7. How to check the backend → PostgreSQL connection

```bash
# 1. Is PostgreSQL accepting connections?
docker exec -it atlas-db pg_isready -U atlas -d atlas
#   → /var/run/postgresql:5432 - accepting connections

# 2. The backend proves the connection at startup. Look for these lines:
#    org.flywaydb.core.FlywayExecutor : Database: jdbc:postgresql://localhost:5432/atlas (PostgreSQL 17.x)
#    ... Started AtlasApiApplication in X seconds
cd atlas-api && ./mvnw spring-boot:run 2>&1 | grep -Ei "flyway|database:|Started AtlasApiApplication"
```

If Flyway reports `Database: jdbc:postgresql://…` and then `Successfully applied …` (or
`Schema "public" is up to date`), the backend is connected and authenticated.

`/actuator/health` is now exposed and public: `spring-boot-starter-actuator` is on the
classpath and the minimal `config/SecurityConfig.java` permits `/actuator/health` only.
Every other request keeps Spring Security's default behaviour until the auth module
lands its filter chain. `make verify` checks the endpoint automatically.

---

## 8. Reset / recreate the database for development

Use this whenever the schema is in a bad state, after editing a migration, or to reproduce
a clean install.

```bash
# Stop the API first (Ctrl+C), then:
docker compose down -v          # stops the db and DELETES the atlas_pgdata volume
docker compose up -d db         # fresh, empty PostgreSQL
cd atlas-api && ./mvnw spring-boot:run   # Flyway recreates everything from V1
```

`down -v` is the important flag: without `-v`, the volume (and its data) is kept and Flyway
finds an existing schema.

> ⚠️ `down -v` **deletes all data** in the database. Never run it against production.

If a stale container blocks startup (`container name "/atlas-db" is already in use`), remove
it first:

```bash
docker compose down
docker rm -f atlas-db
docker compose up -d db
```

---

## 9. Common problems and fixes

| Symptom | Cause | Fix |
|---|---|---|
| Flyway aborts; some tables missing / DB "empty" | A migration failed → the whole transaction rolled back and startup stopped | Read the startup log for the first `ERROR`. Check `flyway_schema_history` (`success` column). Fix the SQL, then reset (§8). |
| `ERROR: relation "X" does not exist` in a migration | The migration references a table created by a **later** (or missing) migration | Ensure the creating migration has a lower `V<n>` and runs first. Wrong file numbering is the usual culprit. |
| `ERROR: null value in column "id" ... violates not-null constraint` | A seed `INSERT` omits required (NOT NULL) columns | Supply the missing columns (e.g. deterministic UUIDs), or give the column a `DEFAULT`. |
| `Flyway validate failed: checksum mismatch` | A migration that was already applied was edited | Dev: reset (§8) or `flyway repair`. Correct fix: revert the edit and add a **new** migration. |
| `Connection refused` / `could not connect to server` | PostgreSQL not up yet, wrong host, or wrong port | `docker compose ps` (must be healthy); wait for the healthcheck. Use `localhost` on the host, `db` inside Compose. |
| `FATAL: password authentication failed for user "atlas"` | App credentials ≠ `POSTGRES_*` in `docker-compose.yml` | Make `SPRING_DATASOURCE_USERNAME/PASSWORD` match. |
| `container name "/atlas-db" is already in use` | A stale container from a previous run | `docker compose down && docker rm -f atlas-db`, then `docker compose up -d db`. |
| `port is already allocated` / `5432 in use` | Another PostgreSQL (local or container) uses 5432 | Stop it, or change the host port mapping (`"5433:5432"`) and update the JDBC URL. |
| Backend starts but schema looks empty | Connected to a different database/volume than expected | Check `SPRING_DATASOURCE_URL` and that `docker compose up -d db` used the `atlasmatch` project volume. |
| `ddl-auto: validate` failure after adding an entity | Entity does not match the Flyway schema | Add a migration for the change; never let Hibernate create tables. |

---

## 10. Final checklist

Run through this to confirm the infrastructure is healthy.

- [ ] `docker compose ps` shows `atlas-db` as **Up (healthy)**.
- [ ] `docker exec -it atlas-db pg_isready -U atlas -d atlas` → *accepting connections*.
- [ ] Backend starts: `Started AtlasApiApplication` appears in the log.
- [ ] Flyway log shows `Database: jdbc:postgresql://…/atlas` and applies all migrations.
- [ ] `flyway_schema_history` has one `success = t` row per `V*.sql` file (1, 2, 3).
- [ ] `\dt` lists `users`, `roles`, `user_roles`, `cities`, `matches`, `hotels`,
      `restaurants`, `transport`, `places`.
- [ ] Foreign keys and CHECK constraints are present (§6 queries return rows).
- [ ] Seed data matches expectations: roles 2, cities 6, matches 12, hotels 30,
      restaurants 30, transport 18, places 24.
- [ ] Restarting the backend prints `Schema "public" is up to date. No migration necessary.`
- [ ] A clean `docker compose down -v && docker compose up -d db` + backend start recreates
      everything automatically.
- [ ] `.env` is **not** committed (`git check-ignore .env`).
