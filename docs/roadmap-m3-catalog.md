# M3 Catalog — Completed Delivery Record

> Scope: `modules/{cities,matches,hotels,restaurants,transport,places}` plus
> `V2__create_catalog_schema.sql` and `V3__seed_demo_data.sql`. This document is
> retained as the completion record for `feature/catalog-core`, which was merged
> into `main` on 2026-10-03.

---

## 0. Completion status

| Item | Status |
|---|---|
| Catalog entities, DTOs, mappers, repositories, services, filters, and read endpoints | ✅ Complete |
| V2 catalog schema, indexes, and idempotent V3 demo seed | ✅ Complete |
| Repository, web-slice, and PostgreSQL-backed catalog journey tests | ✅ Complete |
| OpenAPI annotations, public catalog reads, and M5 API handoff | ✅ Complete |
| Branch merged to `main` | ✅ Complete |

## 1. Runtime baseline

- Java 17 and Spring Boot 4.1.1 are the project baseline; `pom.xml`, Docker,
  CI, README, and project documentation agree.
- Flyway V1–V3 own the schema and Hibernate validates the entity mappings.
- OpenAPI/Swagger is available at `/v3/api-docs` and `/swagger-ui.html`.
- Catalog/match GET endpoints are public; catalog write operations do not exist.

## 2. Integrated dependencies

| Dependency | Owner | Final state |
|---|---|---|
| `AuditableEntity`, `PageResponse`, exceptions, `GlobalExceptionHandler` | M1/M2 | Canonical shared implementation on `main` |
| V1 cities and matches schema | M1 | Landed and verified against M3 entities |
| Public GET security whitelist | M1 | Landed for all catalog endpoints |
| springdoc Swagger UI | M1 | Landed; M3 endpoint annotations are published |

## 3. Completed phase record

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

## 5. Coordination checklist — resolved

- [x] V1 city and match table/column names aligned with M3 entities.
- [x] M3 stubs replaced by the canonical shared kernel.
- [x] Java 17 / Spring Boot 4.1.1 baseline documented consistently.
- [x] springdoc dependency and Swagger UI landed.
- [x] Public GET whitelist landed for catalog endpoints.
- [x] `rating_avg` precision frozen at two decimal places.

## 6. Status

M3 catalog scope is complete. New catalog work should start from a new focused
branch, with an announced API/migration contract change where applicable.

## 7. Command cheatsheet

```bash
docker compose up -d db                 # start atlas-db (needs port 5432 free)
cd backend && ./mvnw spring-boot:run  # boot :8080
./mvnw test                             # Phase 7 gate

# Fresh DB after a local migration experiment:
make db-reset
```
