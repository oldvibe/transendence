# M3 Backend Catalog — TODO List

> Personal task log for **Person 3 (Backend Catalog)** on branch `feature/catalog-core`.
> Full plan: [`roadmap-m3-catalog.md`](roadmap-m3-catalog.md) · Role: [`team/03-backend-catalog.md`](team/03-backend-catalog.md)
> Scope: `modules/{cities,matches,hotels,restaurants,transport,places}`, `V2__create_catalog_schema.sql`, `V3__seed_demo_data.sql` — nothing else.
>
> Legend: ✅ done · 🔄 in progress · ⏭️ next up · ⛔ blocked · ⬜ todo

---

## ✅ Finished tasks

### [x] T0.1 — Shared kernel verified, stubs committed — **DONE**
- **When:** 2026-09-19 · **Commit:** `bfeb5d2`
- **What was done:** verified M1/M2 shared kernel was missing; committed marked stubs:
  `shared/entity/AuditableEntity.java` (UUID id + createdAt/updatedAt),
  `shared/dto/PageResponse.java` (frozen `{content,page,size,totalElements,totalPages}` shape),
  `shared/exception/{BusinessException,ResourceNotFoundException,GlobalExceptionHandler}.java`.
- **Note:** stubs get replaced by canonical versions when M1 lands them.

### [x] T0.3 — DB up + app boots + Flyway validates — **DONE**
- **When:** 2026-09-20
- **What was done:** `atlas-db` container on 5432 (`atlas/atlas@localhost:5432/atlas`);
  app boots; Flyway validates the 3 placeholder migrations.
- **Remember:** restart the machine's other postgres when done (`docker start postgres_db`).

### [x] T1.1 — Frozen-contract enums — **DONE**
- **When:** 2026-09-22 · **Commit:** `16223c6` · `feat(catalog): add frozen-contract enums (T1.1)`
- **What was done:** created 5 enums, one per module, values exactly per
  `docs/database.md` + `docs/uml/class-diagram.puml`:
  - `modules/matches/entity/MatchStage.java` → GROUP_STAGE, ROUND_OF_32, ROUND_OF_16,
    QUARTER_FINAL, SEMI_FINAL, THIRD_PLACE, FINAL (**full 2030 format, 48 teams / 104 matches — decided today**)
  - `modules/hotels/entity/HotelType.java` → HOTEL, RIAD, APARTMENT, HOSTEL
  - `modules/restaurants/entity/PriceRange.java` → BUDGET, MID, PREMIUM
  - `modules/transport/entity/TransportMode.java` → TRAM, BUS, TRAIN, TAXI, WALK
  - `modules/places/entity/PlaceType.java` → ATTRACTION, FAN_ZONE, EVENT, STATION
- **Acceptance met:** `./mvnw compile` green; values match contract; javadoc says add-only
  (never rename/remove — stored as TEXT + CHECK whitelist).
- **Decision recorded:** MatchStage values were not frozen in any doc; full 2030 format
  chosen (user decision 2026-09-22).

---

### [x] T1.3 — `City` + `Match` entities — **DONE**
- **When:** 2026-09-22 · **Commit:** `1ef84eb` · `feat(catalog): add City and Match entities (T1.3)`
- **What was done:** entities mapped to the documented V1 columns (`docs/database.md`):
  - `modules/cities/entity/City.java` → name, slug UNIQUE, stadium_name, stadium_capacity,
    lat/lon `NUMERIC(9,6)`, description (text).
  - `modules/matches/entity/Match.java` → `@ManyToOne LAZY` city, match_code UNIQUE,
    home_team, away_team, kickoff_at (Instant), stage `@Enumerated(STRING)` + `MatchStage`.
- **Acceptance met:** compiles (`./mvnw compile` green); entity↔V1 names align with the doc.
- ⚠️ Still needs M1's confirmation of exact V1 column names when V1 is filled —
  `ddl-auto: validate` will catch any drift at boot.

### [x] T1.2 — `CatalogItem` `@MappedSuperclass` — **DONE**
- **When:** 2026-09-22 · **Commit:** `a181ef2` · `feat(catalog): add CatalogItem mapped superclass (T1.2)`
- **What was done:** `modules/catalog/entity/CatalogItem.java` — name, description,
  image_url, lat/lon `NUMERIC(9,6)`, `@ManyToOne LAZY` city. Lives in `modules/catalog/`
  (NOT `shared/` — that's M1/M2's kernel). Distance/ratings/prices stay on the concrete
  entities (only hotels/restaurants carry distance, so it is not forced on the base).
- **Acceptance met:** compiles; no `@OneToMany` anywhere.

### [x] T1.4 — Hotel, Restaurant, TransportOption, Place entities — **DONE**
- **When:** 2026-09-22 · **Commit:** `bc36b78` · `feat(catalog): add Hotel, Restaurant, TransportOption, Place entities (T1.4)`
- **What was done:** 4 entities extending `CatalogItem`, one per module:
  - `Hotel` → HotelType STRING, stars (nullable Integer), price_per_night `(12,2)`,
    rating_avg `(3,2)`, distance_km `(7,2)` — distance = to the city's PRIMARY stadium
  - `Restaurant` → cuisine, PriceRange STRING (column stays `price_level`), rating_avg `(3,2)`, distance_km `(7,2)`
  - `TransportOption` → TransportMode STRING, line_name (nullable), from/to_area, price `(12,2)`, duration_min
  - `Place` → PlaceType STRING
- **Acceptance met:** compiles; enums STRING; scales per frozen rule 2. CHECKs + indexes → V2 (Phase 2).

---

## ⏭️ Next up

### [ ] T2.1 — V2 migration `V2__create_catalog_schema.sql` — **CANNOT VERIFY YET**
- 4 tables, FK → `cities(id)`, CHECKs, TIMESTAMPTZ.
- ⛔ **Hard dependency surfaced:** V2's FKs target `cities(id)`, which only exists once
  M1 fills V1. Writing V2 now is possible (schema is fully documented), but a fresh-DB
  boot cannot pass until V1 is real. Decision: write V2 + V3 per docs and verify when
  M1 lands V1, or wait. Same M1 confirmation applies as T1.3.
- ⚠️ **Boot note:** now that entities exist, `./mvnw spring-boot:run` FAILS at
  `ddl-auto: validate` (placeholder V1/V2 create no tables). Expected — entities are
  intentionally ahead of migrations; do not "fix" by editing V1.

---

## 📊 Status report — end of session 2026-09-22

- **Phases:** Phase 1 (enums + entities) **4/4 tasks done — 100%** · Phases 2–8: 0%
- **Commits this session:** `16223c6` (T1.1) → `1ef84eb` (T1.3) → `a181ef2` (T1.2) →
  `bc36b78` (T1.4) — one task = one commit, all `./mvnw compile` green
- **Current task:** none open — Phase 1 closed
- **Next up:** T2.1 (V2) — decision needed: write-per-docs now vs wait for M1's V1
- **Blockers:** see table below — V1 remains the only hard blocker
- **Send to M1 (coordination):** (1) confirm V1 column names match docs/database.md
  (my City/Match entities already map them); (2) `matches.stage` CHECK whitelist =
  MatchStage values: GROUP_STAGE, ROUND_OF_32, ROUND_OF_16, QUARTER_FINAL,
  SEMI_FINAL, THIRD_PLACE, FINAL (TEXT, add-only); (3) my `shared/` stubs stay until
  the canonical kernel lands — confirm who replaces them

---

## ⬜ Todo (in order)

### [ ] T2.1–T2.2 — V2 migration `feat(db): create catalog schema`
- 4 tables, FK → cities(id), CHECKs (stars 1–5, rating 0–5, enum whitelists), TIMESTAMPTZ;
  indexes `(city_id)` ×4, `(city_id, rating_avg)` hotels+restaurants, `(city_id, type)` places.
- Gate: fresh DB boots + `ddl-auto: validate` green.

### [ ] T3.1–T3.2 — V3 seed `feat(db): seed host cities and demo data`
- 6 cities, fixed UUIDs, `ON CONFLICT DO NOTHING`; per contract coordinates
  (Casablanca 33.5731/-7.5898, Rabat 34.0209/-6.8416, Marrakech 31.6295/-7.9811,
  Fes 34.0331/-5.0003, Tangier 35.7595/-5.8340, Agadir 30.4278/-9.5981).
- Per city ~2 matches, 5 hotels, 5 restaurants, 3 transport, 4 places.
- Gate: run seed twice → zero changes.

### [ ] T4.1–T4.3 — Cities & matches endpoints `feat(cities): add City and Match endpoints`
### [ ] T5.1–T5.3 — Hotels + filters `feat(hotels): add hotel search with filters`
### [ ] T6.1–T6.3 — Restaurants, transport, places (one commit per module)
### [ ] T7.1–T7.3 — Tests `test(catalog): …` — gate: `./mvnw test` green
### [ ] T8.1–T8.3 — Swagger annotations (needs springdoc from M1), handoff note, PR

---

## ⛔ Blockers & coordination (who I'm waiting on)

| Blocker | Owner | Status | Impact |
|---|---|---|---|
| V1 migration real columns (cities + matches) | M1 | Placeholder | Blocks V2/V3 correctness; **T1.3 built on documented columns — M1 must confirm names when filling V1** |
| Shared kernel canonical versions (replace my stubs) | M1/M2 | Missing | My stubs stay until then — who replaces them? |
| SecurityConfig whitelist (public GETs) | M1 | Empty file | My endpoints 401 until it lands — not my bug |
| springdoc dependency (Swagger, T8.1) | M1 | Absent | T8.1 unverifiable |
| Boot 4.1.1 vs brief's 3.4.x decision | Team | Pending | My code targets whatever main uses |
| `rating_avg` decimal precision (mine: 2) | M5 | To confirm | Send before Phase 5 |

**Sent to M1 (V1 requirements):** `matches.stage` CHECK whitelist must match
`MatchStage`: GROUP_STAGE, ROUND_OF_32, ROUND_OF_16, QUARTER_FINAL, SEMI_FINAL,
THIRD_PLACE, FINAL (TEXT, add-only).

---

## Rules I work by (frozen)

1. One mini-task at a time → verify (`./mvnw compile`, later `./mvnw test`) → one commit per task → mark done here.
2. Never touch: auth, user, trips, reviews, community, chat, admin, ai, bookings, favorites, SecurityConfig, CORS, Docker, CI, frontend, any migration but V2/V3.
3. Conventional commits with the prefixes from the roadmap (`feat(catalog)`, `feat(db)`, `feat(cities)`, `feat(hotels)`, `test(catalog)`, `docs(catalog)`).
