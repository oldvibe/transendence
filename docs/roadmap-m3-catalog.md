# M3 Catalog — Personal Roadmap (branch: `feature/catalog-core`)

> My scope and only my scope: `modules/{cities,matches,hotels,restaurants,transport,places}`,
> `V2__create_catalog_schema.sql`, `V3__seed_demo_data.sql`.
> Everything else = "dependency — coordinate, don't build."
> Team guides live in `docs/team/`; my role doc is `docs/team/03-backend-catalog.md`.

---

## 0. Where I am right now

| Item | Status |
|---|---|
| Branch `feature/catalog-core` created from `main` (`ffb7a85`) and pushed | ✅ |
| T0.1 Shared kernel verified — **all missing**; 5 marked stubs committed (`bfeb5d2`) | ✅ |
| T0.3 DB up (`atlas-db`, port 5432) + app boots + Flyway validates 3 migrations | ✅ |
| T0.2 V1 columns for cities/matches | ⛔ Blocked — V1 is a placeholder on main |
| T1.1 Enums | ⏭️ Next — the ONLY task not blocked by V1 coordination |

## 1. Environment facts I must remember

- **Scaffold is Spring Boot 4.1.1**, not the 3.4.x written in the project brief (Hibernate 7.4, Boot-4 starter names like `spring-boot-starter-webmvc`). Team decision pending; my code targets whatever main uses — test annotations may differ from classic 3.x examples.
- **Java 17** in `atlas-api/pom.xml` (was downgraded from 21 by a team commit).
- **No springdoc/OpenAPI dependency yet** → T8.1 Swagger annotations can't be verified until the team adds it (M1's call).
- **SecurityConfig is empty** → app runs with Spring's generated password; all my GETs will 401 under default security until M1 lands the whitelist. Not my bug.
- **Local DB:** docker compose service `db`, container `atlas-db`, `atlas/atlas@localhost:5432/atlas`. On this machine another project's postgres (`postgres_db`) normally occupies 5432 — it is currently STOPPED. Restart it when done with catalog work: `docker start postgres_db`.
- **Flyway trap:** `flyway_schema_history` already recorded V1/V2/V3 (placeholder versions). When the V1 owner fills V1 with real SQL, my local DB will fail checksum validation → fix by dropping and recreating the DB (see §7). Never edit a merged migration.
- `ddl-auto: validate` — entities and migrations must agree exactly, every time.

## 2. What I consume but do NOT build (status)

| Dependency | Owner | Status | My plan |
|---|---|---|---|
| `AuditableEntity`, `PageResponse`, exceptions, `GlobalExceptionHandler` | M1/M2 | Missing → my marked stubs in `shared/` (commit `bfeb5d2`) | Replace with canonical versions when they land |
| V1 migration: `cities` + `matches` columns | M1 | Placeholder | **Blocker for T1.3, T2, T3, T4** — send my required columns now |
| SecurityConfig whitelist (public GETs on my endpoints) | M1 | Empty file | Coordinate; don't build |
| springdoc for Swagger UI | M1 | Absent | Coordinate; don't build |

## 3. Phase plan (one mini-task at a time, one commit per task)

### Phase 1 — Enums and entities → commit prefix `feat(catalog): …`
| Task | What | Blocked by | Acceptance |
|---|---|---|---|
| T1.1 | Enums `MatchStage`, `PriceRange`, `TransportMode`, `PlaceType` (STRING values frozen in contract) | — | compiles; values match contract exactly |
| T1.2 | `CatalogItem` `@MappedSuperclass`: name, description, imageUrl, latitude, longitude, `@ManyToOne LAZY` city | V1 columns (city FK) | compiles; no `@OneToMany` anywhere |
| T1.3 | `City`, `Match` entities matching V1 column names | V1 columns | entity↔V1 names align |
| T1.4 | `Hotel`, `Restaurant`, `TransportOption`, `Place` extend `CatalogItem`; BigDecimal fields with contract scales | T1.2 | compiles; enums `STRING`; money/coords/ratings/distance scales right |

### Phase 2 — V2 migration → `feat(db): create catalog schema`
- T2.1 4 tables, FK → `cities(id)`, CHECKs (stars 1–5, rating_avg 0–5, enum whitelists), `created_at/updated_at TIMESTAMPTZ`
- T2.2 Indexes: `(city_id)` ×4; `(city_id, rating_avg)` on hotels+restaurants; `(city_id, type)` on places
- Acceptance: boot applies V2 on a fresh DB; `ddl-auto: validate` passes with entities

### Phase 3 — V3 seed → `feat(db): seed host cities and demo data`
- T3.1 6 cities, **fixed UUIDs**, `ON CONFLICT (id) DO NOTHING`; coordinates per contract (Casablanca 33.5731/-7.5898, Rabat 34.0209/-6.8416, Marrakech 31.6295/-7.9811, Fes 34.0331/-5.0003, Tangier 35.7595/-5.8340, Agadir 30.4278/-9.5981)
- T3.2 per city: ~2 matches, 5 hotels, 5 restaurants, 3 transport options, 4 places
- Acceptance: run seed twice → zero changes; row counts correct

### Phase 4 — Cities & matches endpoints → `feat(cities): add City and Match endpoints`
- T4.1 CityService/Controller: list, detail, `/cities/{id}/matches`
- T4.2 MatchService/Controller: list, detail
- T4.3 DTOs + mappers; verify JSON = `PageResponse` shape
- Acceptance: 200s, unknown id → 404 in standard error shape

### Phase 5 — Hotels (hardest, go slow) → `feat(hotels): add hotel search with filters`
- T5.1 `HotelQuery` record + validation (minStars 1–5, minRating 0–5, maxPrice ≥ minPrice, no negatives)
- T5.2 `HotelSpecifications`: cityId, minPrice, maxPrice, minStars, minRating, maxDistanceKm — all optional, null = no predicate
- T5.3 Service (Pageable, size cap 100, sort whitelist: name, pricePerNightFrom, stars, ratingAvg, distanceToStadiumKm) + Controller
- Acceptance: each filter alone + combined; `?sort=ratingAvg,desc` works; unknown sort → 400; `size>100` → capped

### Phase 6 — Restaurants, transport, places → one commit per module
- T6.1 Restaurants `?cityId=&cuisine=&priceRange=&minRating=` + detail
- T6.2 Transport `?cityId=&mode=` (list only)
- T6.3 Places `?cityId=&type=` + detail
- Acceptance: same patterns as hotels; 404s correct

### Phase 7 — Tests → `test(catalog): …`
- T7.1 `@DataJpaTest` per repository (each filter alone, combined, all-nulls, pagination, sort, empty)
- T7.2 `@WebMvcTest` per controller (200 list w/ pagination JSON, 200 detail, 404, 400)
- T7.3 Integration: `/cities` → `/cities/{id}/matches` → `/hotels?cityId=&minRating=4`
- Acceptance: `./mvnw test` green

### Phase 8 — Handoff → `docs(catalog): add API handoff note` + PR
- T8.1 Swagger annotations (needs springdoc — see §2)
- T8.2 Handoff note for M5: per endpoint — path, params, one sample response
- T8.3 PR to main, 1 approval + green CI; never renumber a merged migration

## 4. Technical rules I code by (frozen)

1. Enums via `@Enumerated(EnumType.STRING)`; never ORDINAL.
2. BigDecimal everywhere: coords `NUMERIC(9,6)`, rating `(3,2)`, price `(12,2)`, distance km `(7,2)`.
3. All `@ManyToOne` LAZY; DTOs over the wire, never entities.
4. Filtering via `JpaSpecificationExecutor`; every filter optional.
5. `distanceToStadiumKm` = distance to the city's **primary stadium** — document this in the handoff.
6. List endpoints: `page` default 0, `size` default 20 max 100, sort whitelist only → unknown field = 400.
7. Seed is idempotent: fixed UUIDs + `ON CONFLICT (id) DO NOTHING`.
8. Never touch: auth, user, trips, reviews, community, chat, admin, ai, bookings, favorites, SecurityConfig, CORS, Docker, CI, frontend, any migration but V2/V3.

## 5. Coordination checklist — send BEFORE starting T1.3

- [ ] V1 owner (M1): exact `cities` + `matches` table/column names I must match (my blocker)
- [ ] M1: keep my `shared/` stubs until the real kernel lands — who replaces them?
- [ ] M1/team: Boot 4.1.1 vs project brief's 3.4.x — which is canonical?
- [ ] M1: add springdoc dependency for Swagger (T8.1)
- [ ] M1: SecurityConfig whitelist for public catalog GETs (my endpoints 401 until then)
- [ ] M5: agree `rating_avg` decimal formatting (precision is mine: 2)

## 6. Status protocol

Say **"status"** → I report: % phases complete, current task, blockers, next up.
Order of work after unblock: T1.1 → (V1 unblocked?) → T1.2 → T1.3 → T1.4 → Phase 2 → …

## 7. Command cheatsheet

```bash
docker compose up -d db                 # start atlas-db (needs port 5432 free)
cd atlas-api && ./mvnw spring-boot:run  # boot :8080
./mvnw test                             # Phase 7 gate

# Flyway checksum trap after V1 changes:
docker compose down -v && docker compose up -d db   # fresh DB, re-runs all migrations

# restore this machine's other postgres when done for the day:
docker stop atlas-db && docker start postgres_db
```
