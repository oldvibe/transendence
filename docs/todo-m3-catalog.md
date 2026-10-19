# M3 Backend Catalog — TODO List

> Personal task log for **Person 3 (Backend Catalog)** on branch `feature/catalog-core`.
> Full plan: [`roadmap-m3-catalog.md`](roadmap-m3-catalog.md) · Role: [`team/03-backend-catalog.md`](team/03-backend-catalog.md)
> Scope: `modules/{cities,matches,hotels,restaurants,transport,places}`, `V2__create_catalog_schema.sql`, `V3__seed_demo_data.sql` — nothing else.
>
> Legend: ✅ done · 🔄 in progress · ⏭️ next up · ⛔ blocked · ⬜ todo

---

## Release check — 2026-10-19

- Fixed restaurant cuisine filtering to treat SQL LIKE metacharacters as literal text,
  and made restaurant, transport, and place enum filters independent of server locale.
- The backend compiled and 55 catalog controller/unit tests passed, including regression
  tests for the changes above.
- The PostgreSQL restaurant repository tests could not start locally because Docker was
  unavailable. Run the full backend suite with Docker and require green CI and review
  before merging to `main`.
- Places and transport still return arrays under the existing M5 contract. Bounding
  these endpoints requires an agreed frontend/API change; it is not included here.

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

### [x] T2.1 — V2 migration `V2__create_catalog_schema.sql` — **DONE**
- **When:** 2026-09-22 · **Commit:** `a3e0ffa` · `feat(db): create catalog schema (T2.1)`
- **What was done:** 4 tables (`hotels`, `restaurants`, `transport`, `places`) per
  `docs/database.md`: UUID PKs (`gen_random_uuid()`), `city_id UUID NOT NULL REFERENCES
  cities(id)`, enums as TEXT + CHECK whitelists (hotel type, price_level, mode, place
  type — matching the T1.1 enums), CHECKs stars 1–5 and rating_avg 0–5,
  `created_at/updated_at TIMESTAMPTZ`. Scales: coords (9,6), rating (3,2), price (12,2),
  distance (7,2). Column-for-column aligned with T1.4 entities for `ddl-auto: validate`.
- **Verified on real Postgres 17** in a rolled-back transaction (T2 probe pattern):
  valid insert per table; all 6 CHECK probes correctly rejected (stars 6, rating 5.5,
  bad types VILLA/LUXE/SCOOTER/MUSEUM); scale rounding exact (99.999→100.00,
  4.005→4.01, 1.005→1.01, 0.1234567→0.123457); local DB left untouched.
- ⛔ Fresh-DB Flyway boot verification pending M1's real V1 (FK target `cities(id)`).

### [x] T2.2 — Catalog indexes — **DONE**
- **When:** 2026-09-22 · **Commit:** `7de9ff6` · `feat(db): add catalog filter indexes (T2.2)`
- **What was done:** 7 indexes in V2: `idx_<table>_city_id` ×4 (every FK per
  docs/database.md) + composites `idx_hotels_city_rating (city_id, rating_avg)`,
  `idx_restaurants_city_rating (city_id, rating_avg)`, `idx_places_city_type (city_id, type)`.
- **Verified:** `pg_indexes` shows all 7 (rolled-back probe).

### [x] T3.1 — V3 seed: cities + matches — **DONE**
- **When:** 2026-09-22 · **Commit:** `509c377` · `feat(db): seed host cities and matches (T3.1)`
- **What was done:** 6 host cities with contract-frozen coordinates and fixed UUIDs
  (scheme documented in the V3 header: `00000000-0000-4000-8000-<T><CC><NNNN>00000`,
  T=entity type, CC=city number); 12 matches (2/city) covering all 7 MatchStage
  values; stable `WC30-M01..M12` codes.
- **Verified on Postgres 17:** seeded twice in-transaction → 6/12 rows then zero;
  rolled back.

### [x] T3.2 — V3 seed: catalog demo rows — **DONE**
- **When:** 2026-09-22 · **Commit:** `b5610ad` · `feat(db): seed catalog demo data (T3.2)`
- **What was done:** per city 5 hotels (all 4 types incl. unrated apartment), 5
  restaurants (all 3 price levels), 3 transport options (5 modes used, WALK = 0 MAD),
  4 places (all 4 types, FAN_ZONE in every city) → totals 30/30/18/24.
- **Verified on Postgres 17:** exact counts 6/12/30/30/18/24; second run inserts zero
  rows; uniform per-city distribution (join fan-out 300/city = 5×5×3×4); rolled back.

### [x] T4.1–T4.3 — Cities & matches endpoints — **DONE**
- **When:** 2026-09-25 · **Commit:** `1f43651` · `feat(cities): add City and Match endpoints (T4.1-T4.3)`
- **What was done:**
  - `cities/`: `CityRepository`, `CityService` (paginated list, detail 404 via shared
    handler), `CityController` (`GET /api/v1/cities`, `GET /api/v1/cities/{id}`,
    `GET /api/v1/cities/{id}/matches` → 404 for unknown city), DTOs + `CityMapper`.
  - `matches/`: `MatchRepository` (+`findByCityId`, `JpaSpecificationExecutor`),
    `MatchSpecifications` (optional cityId/dateFrom/dateTo — null = no predicate),
    `MatchService` (list filters, city fixtures, detail 404), `MatchController`
    (`GET /api/v1/matches?cityId=&dateFrom=&dateTo=`, `GET /api/v1/matches/{id}`),
    DTOs (city flattened to id+name) + `MatchMapper`.
  - `modules/pagination/WebPageables`: contract list params — page default 0,
    size default 20 **max 100 silently clamped**, sort whitelist per endpoint →
    unknown field = 400 (`UnknownSortFieldException` → shared handler, standard shape).
  - Bad `dateFrom`/`dateTo` → 400 via `BusinessException` (shared handler only —
    no hand-rolled errors in controllers).
- **Acceptance met:** `./mvnw compile` green; JSON = frozen `PageResponse` shape;
  DTOs over the wire, entities never; unknown id → 404.
- ⚠️ Same caveat as planned: E2E 200s need M1's real V1 + SecurityConfig whitelist;
  `@WebMvcTest` slices in Phase 7.

### [x] T5.1–T5.3 — Hotels + filters — **DONE**
- **When:** 2026-09-25 · **Commit:** `6386533` · `feat(hotels): add hotel search with filters (T5.1-T5.3)`
- **What was done:**
  - T5.1 `hotels/dto/HotelQuery` — record + `of()` factory enforcing roadmap rules:
    minStars 1–5, minRating 0–5, maxPrice ≥ minPrice, no negatives → violations =
    `BusinessException` → 400 VALIDATION_ERROR in standard shape.
  - T5.2 `HotelSpecifications` — cityId, minPrice, maxPrice, minStars, minRating,
    maxDistanceKm all optional (null = no predicate), inclusive bounds; over
    `HotelRepository extends JpaSpecificationExecutor` (rule 4).
  - T5.3 `HotelService` (unknown cityId → 404; detail 404) + `HotelController`
    (`GET /api/v1/hotels?…`, `GET /api/v1/hotels/{id}`), DTOs + mapper.
  - Sort: frozen **contract keys** `price`, `rating_avg`, `distance_km` (snake_case
    per api-conventions.md) translated to entity properties via new
    `WebPageables.ofAliased`; unknown key → 400. Size cap 100 clamped (Phase 4 helper).
  - Shared stub `GlobalExceptionHandler` + new case: unparseable UUID/number params →
    400 in standard shape (was Spring's default body — wrong shape).
- **Acceptance met:** `./mvnw compile` green; every filter optional; validation +
  sort-whitelist 400s; 404s via shared handler. Per-filter behavior tests land in
  Phase 7 (`@DataJpaTest` T7.1).
- ⚠️ M5 note for handoff: `distance_km` = straight-line to the city's PRIMARY stadium.

### [x] T6.1–T6.3 — Restaurants, transport, places endpoints — **DONE**
- **When:** 2026-09-26 · **Commits:** `5bb2204` (T6.1) · `a8d4f36` (T6.2) · `f801ca6` (T6.3) — one commit per module
- **What was done** (hotels pattern reused end-to-end):
  - T6.1 `restaurants/`: `RestaurantQuery` (minRating 0–5 validated; cuisine = case-insensitive
    contains, blank → no filter), `PriceRangeParam` wrapper → unknown priceRange value = 400
    VALIDATION_ERROR; `RestaurantSpecifications` (cityId/cuisine/priceRange/minRating, all
    optional); service (unknown cityId → 404; detail 404); controller (`GET /api/v1/restaurants?…`,
    `GET /api/v1/restaurants/{id}`); DTOs + mapper; aliased sort whitelist `rating_avg`,
    `distance_km` (no `price` key — restaurants have no numeric price field, decided 2026-09-26).
  - T6.2 `transport/`: list-only per frozen contract — `GET /api/v1/transport?cityId=&mode=`
    (no page/size/sort params, no detail route); `ModeParam` wrapper → unknown mode = 400;
    result sorted by city + name for a stable browsing order.
  - T6.3 `places/`: `GET /api/v1/places?cityId=&type=` (unpaginated per contract) +
    `GET /api/v1/places/{id}` detail; `TypeParam` wrapper → unknown type = 400; DTOs + mapper.
- **Acceptance met:** `./mvnw compile` green after each module; every filter optional
  (null = no predicate); 404s via shared handler; enum params never silently dropped;
  DTOs over the wire, entities never.
- ⚠️ Same caveats as Phase 5: E2E 200s need M1's V1 + SecurityConfig whitelist;
  per-filter behavior tests land in Phase 7 (`@DataJpaTest` T7.1 / `@WebMvcTest` T7.2).

### [x] T7.1–T7.3 — Tests — **DONE**
- **When:** 2026-09-27 · **Commits:** `f148ec5` (infra) · `aac9ae9` (T7.1+T7.2) · `e269544` (T7.3) — one commit per task
- **What was done:**
  - Infra: shared singleton `postgres:17` Testcontainers container (`TestPostgres`) + datasource wiring via a
    `DynamicPropertyRegistrar` bean (`PostgresProperties`) — bean-based registrar works from a base class,
    unlike `@DynamicPropertySource`, which Framework 7 does not pick up on abstract superclasses.
    `CatalogDataJpaTest` base with FK-safe table cleanup; `TestData` fixture factory (every NOT NULL column,
    BigDecimal via String constructor → frozen scales hold). Repository and web-slice fixtures intentionally
    keep Flyway off, so Hibernate `create-drop` owns their isolated test schema
    (`src/test/resources/application.yml`); Docker integration verification exercises the real V1–V3 path.
  - T7.1 `@DataJpaTest` per repository (hotels, restaurants, matches, transport, places, cities): each filter
    alone, combined, all-nulls, inclusive bounds, pagination + totals, sort, empty → **44 tests**.
  - T7.2 `@WebMvcTest` per controller: 200 list with the frozen PageResponse JSON, 200 detail, 404 in the
    standard error shape (`status/error/message/path`), 400s — unknown sort key, unknown enum value
    (priceRange/mode/type), invalid ranges (minStars/minRating/maxPrice<minPrice), unparseable UUID/number/date
    → **48 tests**. Slice = controller + real service over `@MockitoBean` repositories (real DTO mapping +
    query validation; fixtures get synthetic ids via `TestData.withId`).
  - T7.3 `CatalogJourneyTest` full `@SpringBootTest`: `/cities` → `/cities/{id}/matches` →
    `/hotels?cityId=&minRating=4` over one real Postgres, plus 404 shapes and cross-connection visibility
    → **4 tests**.
  - **Bug found & fixed by T7.1:** transport/places "stable browsing order" sorted on `city` (the city_id FK →
    random UUID order across cities) — now `city.name` (`TransportOptionService`, `PlaceService`).
  - Scaffold `AtlasApiApplicationTests` repointed to the shared container → `./mvnw test` needs no local
    atlas-db on 5432 (the other project's postgres can keep the port).
- **Acceptance met:** `./mvnw test` green with the shared PostgreSQL Testcontainers setup.
- ⚠️ Test-stack notes for the team (Boot 4.1.1): slice annotations live in module packages
  (`org.springframework.boot.{data.jpa,webmvc,jdbc}.test.autoconfigure`); `@WebMvcTest` is meta-`@SpringBootTest`
  (adding an explicit one breaks the bootstrapper); `@MockitoBean` replaces `@MockBean`; Testcontainers is
  2.0.5 with the 2.x artifact names (`org.testcontainers:testcontainers-postgresql`, not `postgresql`).
- ✅ Fresh-DB Flyway boot parity was closed when the real V1 and Docker integration verification landed.

### [x] T8.2 — API handoff note for M5 — **DONE**
- **When:** 2026-09-27 · **Commit:** this one · [`docs(api-handoff-m5.md`](api-handoff-m5.md)
- **What was done:** per-endpoint reference for M5 covering all 11 M3 routes: paths, full param
  tables (types, defaults, clamping, inclusivity), per-endpoint sort whitelists (incl. the
  snake_case hotels/restaurants vs camelCase cities/matches asymmetry and the no-`price` restaurant
  key), **sample payloads built from V3 seed rows** (fixed UUID scheme → reproducible against any
  seeded dev DB), the current stub-era error shape + stable 400 message table, the `distance_km`
  = straight-line-to-primary-stadium note (rule 5), and the three stub-era caveats (SecurityConfig
  401s, error `code` field arriving with M1/M2's canonical handler, T8.1 blocked on springdoc).
- **Acceptance met:** every shape/behaviour in the note is test-asserted by the backend suite — no
  hand-written JSON that isn't covered by a test.

### [x] T8.3 (part 1) — Sync with main: real V1 landed, both standing verifications closed — **DONE**
- **When:** 2026-09-30 · **Commit:** `2371a84` (merge of `origin/main` — M1 infra PRs #1–#5)
- **What was done:** merged main into `feature/catalog-core`. V2/V3 conflicts resolved in favour of
  main (its versions are supersets: identical catalog SQL + the auth `roles` seed; the obsolete
  "⛔ Depends on V1" note goes with it). pom auto-merged: Testcontainers BOM + 2.x test deps kept,
  main's `spring-boot-starter-actuator` added. `shared/`: kept OUR stub `GlobalExceptionHandler` —
  main's copy lacks the M3 type-mismatch→400 case; ours is the superset until the canonical kernel
  lands (do not regress it in the kernel swap).
- **V1 confirmed:** main's `V1__create_core_schema.sql` has the real cities/matches columns exactly
  per `docs/database.md`, incl. `ck_matches_stage` CHECK whitelist = the 7 `MatchStage` values —
  T1.3 caveat closed with zero entity changes.
- **Verification 1:** `./mvnw test` after the merge — green.
- **Verification 2 (standing since T2.1):** fresh-DB Flyway boot parity — throwaway `postgres:17`
  on a random port, real boot with Flyway ON + `ddl-auto: validate`: "Successfully validated 3
  migrations", V1→V2→V3 applied, app started, `/actuator/health` UP (DB indicator), seed counts
  exact 6/12/30/30/18/24. Throwaway container — no repo changes, no local DB touched.
- **Acceptance met:** both ⚠️ pending-verification items from T2.1/T7 closed; branch is PR-ready.

---

## 📊 Status report — session 2026-09-30

- **Phases:** 1–7 ✅ · Phase 8: T8.2 ✅ · T8.3 part 1 ✅ (sync + verification), part 2 (PR) next · T8.1 ⛔ blocked
- **Headline:** M1's real V1 landed on main → the two long-standing pending items are CLOSED:
  fresh-DB Flyway boot with `ddl-auto: validate` over the real migrations, and V1 column
  confirmation (`ck_matches_stage` = our `MatchStage` whitelist, exactly as sent to M1).
- **Coordination updates:** SecurityConfig landed but `anyRequest().authenticated()` remains —
  the public-GET whitelist is still missing, so catalog GETs still 401 at runtime (still not my
  bug); springdoc still absent from main's pom → T8.1 stays blocked; the canonical `code`-field
  error handler is still pending — the stub swap must keep the type-mismatch→400 case.
- **Next:** push branch → open PR to main (T8.3 part 2) → hand approver the green 97-test run +
  fresh-boot evidence.

---

## 📊 Status report — session 2026-10-03

- **Phases:** 1–8 ✅ including T8.1 — M3 fully complete, nothing blocked anymore.
- **Headline:** stopped waiting on M1. On the user's explicit decision ("do those that block me
  by myself"), M3 landed the two M1 blockers plus the kernel swap itself:
  1. **springdoc 3.1.1** in `backend/pom.xml` (3.x = the Boot 4–compatible line) → T8.1 unblocked
     and done: `OpenApiConfig` info bean + `@Tag`/`@Operation`/`@Parameter` on all six controllers.
  2. **SecurityConfig public-GET whitelist** — GET on the six catalog module paths (+ subpaths),
     Swagger paths, `/actuator/health`; writes stay authenticated (401 until M2). Runtime 401s gone.
  3. **Kernel swap done by M3, carry-over constraints respected:** canonical `GlobalExceptionHandler`
     with the contract `code` field (+ `fieldErrors` for validation, per api-conventions.md) — the
     **type-mismatch→400 case survived intact**; `WebPageables` + `UnknownSortFieldException` moved
     `modules/pagination` → `shared/pagination` via `git mv`; test infra untouched — **still the
     shared Testcontainers `postgres:17`, never H2**.
  4. **`rating_avg` precision frozen at 2 decimals** — already `NUMERIC(3,2)` in V2, the entities
     and docs/database.md; M5 unassigned at 0%, so documented as the decision in api-handoff-m5.md.
- **Tests:** `./mvnw test` — **99/99 green** (97 + 2 new journey tests: public reads / swagger /
  health open, writes → 401). The journey now runs with security filters ON (was `addFilters=false`).
  Stub-era `$.error` assertions → `$.code` in 8 test files.
- **Note for M1:** pom, SecurityConfig and `shared/` now carry this session's versions — rebase the
  kernel PR on this branch instead of re-implementing; the handler contract is exactly
  api-conventions.md's shape.

---

## 📊 Status report — session 2026-09-27

- **Phases:** Phase 1 ✅ · Phase 2 ✅ · Phase 3 ✅ · Phase 4 ✅ · Phase 5 ✅ · Phase 6 ✅ · **Phase 7 ✅ (T7.1–T7.3)** · Phase 8: 0%
- **Commits:** … → `f801ca6` (T6.3) → `f148ec5` (test infra) → `aac9ae9` (T7.1+T7.2) →
  `e269544` (T7.3) — one task = one commit, each compile/test-verified
- **Current task:** T8.2 done — T8.1 gated on M1's springdoc; T8.3 (PR) next
- **Contract decisions this session:** tests run on a shared `postgres:17` Testcontainers container with
  Flyway off + Hibernate `create-drop` (V1 placeholder makes Flyway un-runnable on any DB); transport &
  places list order is now city **name** then name (was city_id FK — unstable); test slices use real
  services over mocked repositories so DTO mapping and query validation are exercised
- **Carry-over (must survive the M1 kernel swap):** `modules/pagination/WebPageables`
  (+ `ofAliased`) and the stub `GlobalExceptionHandler` type-mismatch case now serve
  hotels, restaurants, transport and places alike; test infra (`TestPostgres`, `PostgresProperties`,
  `CatalogDataJpaTest`, `TestData`) is M3-local and container-based — a canonical kernel datasource
  helper must not re-point tests at H2
- **Pending verification (needs M1's V1):** fresh-DB Flyway boot + `ddl-auto: validate`;
  E2E 200s on new endpoints (401 until SecurityConfig whitelist lands); Flyway-vs-Hibernate schema parity
  (add a temporary Flyway-on smoke test when V1 lands)
- **Send to M1 (coordination):** (1) confirm V1 column names match docs/database.md
  (City/Match entities map them); (2) `matches.stage` CHECK whitelist = MatchStage
  values (GROUP_STAGE, ROUND_OF_32, ROUND_OF_16, QUARTER_FINAL, SEMI_FINAL,
  THIRD_PLACE, FINAL — TEXT, add-only); (3) confirm who replaces my `shared/` stubs
  + ships a canonical pagination helper; (4) fresh-DB boot test together once V1 lands

---

## ⬜ Todo (in order)

### [x] T8.3 (part 2) — merged to main — **DONE**
- **When:** 2026-09-30. `origin/main` had nothing new after the sync merge (branch already
  contained all of main); merged `--no-ff` per the team's merge-commit convention and pushed.
  Gate evidence: backend test suite + fresh-DB Flyway/validate boot (part 1). Direct-to-main merge on
  the user's explicit instruction — no approver/CI exists in-repo yet.
### [x] T8.1 — Swagger annotations — **DONE** (2026-10-03, unblocked by M3 itself — see 10-03 session report)
- springdoc `springdoc-openapi-starter-webmvc-ui` **3.1.1** in the pom (3.x = Boot 4 line);
  `OpenApiConfig` filled with the API info bean; `@Tag` + `@Operation` (+ `@Parameter` where the
  contract is non-obvious: enum params, sort whitelists, ISO-8601 instants) on all six controllers.
  Asserted by `journey_publicReadsAndSwaggerAndHealthAreOpen`: `/v3/api-docs` → 200 with the
  catalog paths present; UI at `/swagger-ui.html`, both public GETs via the whitelist.

---

**M3 scope complete as of 2026-10-03** — Phases 1–8 fully done, including T8.1 and the two M1
blockers (landed by M3 on the user's explicit decision). Nothing left waiting on M1.

---

## ⛔ Blockers & coordination (who I'm waiting on)

| Blocker | Owner | Status | Impact |
|---|---|---|---|
| V1 migration real columns (cities + matches) | M1 | ✅ Confirmed 2026-09-30 (`ck_matches_stage` = MatchStage) | Closed — T1.3 caveat resolved |
| Shared kernel canonical versions (replace my stubs) | M1/M2 | ✅ **Landed by M3 2026-10-03** (code-field handler + `shared/pagination`) | Closed — M1 rebase, don't re-implement |
| SecurityConfig whitelist (public GETs) | M1 | ✅ **Landed by M3 2026-10-03** (GET-only; Swagger + health included) | Closed — runtime 401s gone |
| springdoc dependency (Swagger, T8.1) | M1 | ✅ **Landed by M3 2026-10-03** (3.1.1) | Closed — T8.1 done |
| Boot 4.1.1 vs brief's 3.4.x decision | Team | Pending | My code targets whatever main uses |
| `rating_avg` decimal precision (mine: 2) | M5 | ✅ **Frozen: 2 decimals** — `NUMERIC(3,2)` already in V2/entities/database.md; M5 unassigned → documented in api-handoff-m5.md | Closed for backend; M5 formats from the frozen scale |

**Sent to M1 (V1 requirements):** `matches.stage` CHECK whitelist must match
`MatchStage`: GROUP_STAGE, ROUND_OF_32, ROUND_OF_16, QUARTER_FINAL, SEMI_FINAL,
THIRD_PLACE, FINAL (TEXT, add-only).

---

## Rules I work by (frozen)

1. One mini-task at a time → verify (`./mvnw compile`, later `./mvnw test`) → one commit per task → mark done here.
2. Never touch: auth, user, trips, reviews, community, chat, admin, ai, bookings, favorites, SecurityConfig, CORS, Docker, CI, frontend, any migration but V2/V3.
3. Conventional commits with the prefixes from the roadmap (`feat(catalog)`, `feat(db)`, `feat(cities)`, `feat(hotels)`, `test(catalog)`, `docs(catalog)`).
