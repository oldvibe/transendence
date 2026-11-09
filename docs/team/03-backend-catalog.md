# M3 — Backend catalog

> Owner of the World Cup data everyone browses: cities, matches, hotels, restaurants,
> transport, places. Read [`00-conventions.md`](00-conventions.md) first.

## You own

| Area | Paths |
|---|---|
| Modules | `backend/…/modules/{cities,matches,hotels,restaurants,transport,places}/` |
| Migrations | `V2__create_catalog_schema.sql` (hotels, restaurants, transport, places), `V3__seed_demo_data.sql` (6 host cities + demo data, idempotent) |
| Filters | all list-endpoint query params (`?cityId=&minPrice=&maxPrice=&minStars=&minRating=&maxDistanceKm=&page=&size=&sort=`) |
| Read contract | the frozen `GET /api/v1/...` endpoints for catalog resources |

## Your phase-2 deliverables (days 3–5)

- [x] V2 + V3 migrations reviewed and applied by the pipeline; seed is idempotent (`ON CONFLICT DO NOTHING`)
- [x] `GET /api/v1/cities`, `/cities/{cityId}`, `/cities/{cityId}/matches`
- [x] `GET /api/v1/matches`, `/matches/{matchId}`
- [x] `GET /api/v1/hotels` (+detail) with the full filter set
- [x] `GET /api/v1/restaurants` (+detail), `/transport`, `/places` (+detail)
- [x] Indexes on every `city_id` FK, plus `city_id + rating_avg`
- [x] `@DataJpaTest` per repository (filters + pagination), `@WebMvcTest` per controller

## Dependencies

- **From M1:** shared kernel (`PageResponse`, `AuditableEntity`), Flyway coordination — every migration PR is co-reviewed by M1.
- **To M5:** the filter parameter names and list shapes are M5's UI contract — announce changes **before** merging.
- **To M4/M5:** seeded cities/matches are what the UI renders in the vertical slice; keep the seed stable.

## Contract you expose

```
GET    /api/v1/cities                 GET /api/v1/cities/{cityId}
GET    /api/v1/cities/{cityId}/matches
GET    /api/v1/matches                GET /api/v1/matches/{matchId}

GET    /api/v1/hotels                 ?cityId=&minPrice=&maxPrice=&minStars=&minRating=&maxDistanceKm=&page=&size=&sort=
GET    /api/v1/hotels/{hotelId}

GET    /api/v1/restaurants            ?cityId=&cuisine=&priceRange=&minRating=&page=&size=&sort=
GET    /api/v1/restaurants/{restaurantId}

GET    /api/v1/transport              ?cityId=&mode=
GET    /api/v1/places                 ?cityId=&type=ATTRACTION|FAN_ZONE|EVENT|STATION
GET    /api/v1/places/{placeId}
```

Public (no token) for reads; responses in the standard pagination + error shapes.

## Watch out for

- DTOs only over the wire — no JPA entities in responses.
- Distances: keep rounding consistent (`maxDistanceKm` filter) and document the unit (km).
- `rating_avg` decimals: agree precision with M5 before the UI formats it.
