# M3 Catalog — API Handoff Note for M5

> **Since V30** the sample values below (names, prices, ratings, distances) are no longer in the
> database: they were invented. The formats still apply. See [`data-quality/`](data-quality/).

> From **Person 3 (Backend Catalog)** to **Person 5 (Frontend)** — T8.2.
> Contract source of truth: [`api-conventions.md`](api-conventions.md) ("Cities & matches — M3",
> "Catalog — M3"). This note adds what the frozen contract alone can't tell you: exact param
> behaviour, per-endpoint sort whitelists, **working sample payloads** (values from the V3 seed —
> reproducible against any seeded dev DB), and the launch caveats — **all resolved 2026-10-03**.
> Status: complete — 99/99 tests green (`./mvnw test`), T8.1 + whitelist + canonical handler landed.

---

## 0. Read this first — the three launch caveats (all RESOLVED 2026-10-03)

1. **~~Everything 401s~~ → RESOLVED.** The SecurityConfig public-GET whitelist landed:
   GET on all six catalog module paths (+ Swagger + `/actuator/health`) is public; everything
   else (writes) stays authenticated until M2. Browse the API unauthenticated, exactly like a
   logged-out user will.
2. **~~Error bodies are stub-era~~ → RESOLVED.** The canonical `GlobalExceptionHandler` landed:
   errors now carry the contract **`code`** field (`NOT_FOUND`, `VALIDATION_ERROR`, …) and
   `fieldErrors` for validation failures — see §2. `UNAUTHORIZED`/`FORBIDDEN`/`CONFLICT` codes
   arrive with M2's auth wiring; switch on `code` from day one.
3. **~~Swagger UI not verifiable~~ → RESOLVED.** springdoc 3.1.1 is on the classpath (T8.1 done):
   **`/swagger-ui.html`** is live and public, `/v3/api-docs` serves the OpenAPI 3 document.
   Every param table below is browsable there.

---

## 1. Cross-cutting rules you can rely on (test-asserted)

| Rule | Behaviour |
|---|---|
| Base path | `/api/v1` |
| List pagination | Frozen `PageResponse`: `{ content, page, size, totalElements, totalPages }` — except **transport** and **places** lists, which are **plain JSON arrays** (unpaginated contract) |
| Page defaults | `page=0`, `size=20`, max 100 — `size=500` is **silently clamped to 100** (200, not 400) |
| Sort | `sort=field` (asc default) or `sort=field,desc`; only whitelisted fields per endpoint → unknown field = **400** |
| Every filter optional | Omitted = no predicate = full list |
| Unknown `cityId` | **404** (never an empty page/list) — for hotels, restaurants, transport, places, matches |
| Unknown entity id | **404** on every `{id}` detail route |
| Unknown enum value (`priceRange`, `mode`, `type`) | **400** VALIDATION_ERROR — never silently dropped, never an empty result |
| Unparseable param (UUID, number, date) | **400** in the standard error shape |
| Invalid range (e.g. `minStars=6`, `maxPrice < minPrice`) | **400** |
| Ids | UUID v4, lowercase; `cityId`/`cityName` are flattened into every catalog/match DTO (no nested objects) |
| Numbers | Decimals keep their frozen scales: price `(12,2)`, rating `(3,2)`, distance `(7,2)`, coords `(9,6)` |
| Timestamps | ISO-8601 UTC, e.g. `2030-06-15T18:00:00Z` |
| Display language | `?lang=en|fr|ar` takes precedence over `Accept-Language`; `fr-MA`/`ar-MA` use their base language; missing/unsupported headers fall back to English |

### Language examples and fallback

Every M3 GET route accepts the optional `lang` parameter. It affects display
text only, so the existing response DTO keys and all filters, pagination,
sorting, IDs, enum values, prices, coordinates, and URLs remain unchanged.

```http
GET /api/v1/restaurants?lang=ar&page=0&size=20
GET /api/v1/hotels
Accept-Language: fr-MA
```

When a requested record/field does not have a curated translation, it returns
its original English value. This is expected during translation rollout; do not
infer the selected locale from a single value. An empty or unsupported explicit
`lang` returns `400 VALIDATION_ERROR` (`lang: must not be blank` or
`lang: supported languages are en, fr, ar`).

### Sort key style — one asymmetry to know

- **Hotels / restaurants** use the frozen **snake_case contract keys**: `price`, `rating_avg`, `distance_km`.
- **Cities / matches** use **camelCase** (no keys were frozen for them, so they map directly to DTO properties):
  cities → `name`, `slug`, `stadiumName`; matches → `kickoffAt`, `matchCode`.
- Restaurants deliberately have **no `price` key** (no numeric price field — decided 2026-09-26).

### `rating_avg` formatting — decided 2026-10-03 (M5 was unassigned)

Precision is frozen at **2 decimals**: `NUMERIC(3,2)` in V2, `precision=3, scale=2` on the
entities, rating `(3,2)` in docs/database.md. JSON keeps the scale (e.g. `4.40`). In the UI,
render `4.4/5` or `4.40/5` — your choice — but never display more precision than the API
carries (no `4.433`).

### `distance_km` semantics (the M5 note from roadmap rule 5)

`distance_km` on hotels and restaurants = **straight-line distance to the city's PRIMARY stadium**,
in km. It is NOT a walking/driving distance — label it accordingly in the UI ("2.1 km to stadium",
not "2 min drive").

---

## 2. Error shape (canonical since 2026-10-03)

```json
{
  "timestamp": "2026-10-03T15:04:05.123Z",
  "status": 404,
  "code": "NOT_FOUND",
  "message": "City not found: 00000000-0000-4000-8000-999999999999",
  "path": "/api/v1/hotels?cityId=00000000-0000-4000-8000-999999999999"
}
```

- Stable codes today: `NOT_FOUND` (404) · `VALIDATION_ERROR` (400) · `INTERNAL_ERROR` (500);
  `UNAUTHORIZED`/`FORBIDDEN`/`CONFLICT` come with M2. Switch on `code`, never on `message`.
- `fieldErrors` (object, field name → reason) is present **only** for `VALIDATION_ERROR`
  from bean validation; the 400s below carry their reason in `message`.

400 examples (message strings are stable — asserted in tests):

| Trigger | `message` |
|---|---|
| `?sort=stars` on hotels | `Unknown sort field: stars` |
| `?minStars=6` | `minStars: must be between 1 and 5` |
| `?minRating=5.5` | `minRating: must be between 0 and 5` |
| `?minPrice=500&maxPrice=100` | `maxPrice: must be >= minPrice` |
| `?priceRange=LUXE` | `priceRange: must be one of BUDGET, MID, PREMIUM` |
| `?mode=SCOOTER` | `mode: must be one of TRAM, BUS, TRAIN, TAXI, WALK` |
| `?type=MUSEUM` | `type: must be one of ATTRACTION, FAN_ZONE, EVENT, STATION` |
| `?dateFrom=15/06/2030` | `dateFrom: invalid ISO-8601 instant (expected e.g. 2026-06-14T18:00:00Z)` |

---

## 3. Seed reference ids (V3 — for reproducible samples)

Fixed UUID scheme `00000000-0000-4000-8000-<T><CC><NNNN>00000` (T: 1 city, 2 match, 3 hotel,
4 restaurant, 5 transport, 6 place · CC: city 01–06):

| Entity | Example id | Row |
|---|---|---|
| City Casablanca | `00000000-0000-4000-8000-101000100000` | lat 33.573100, lon −7.589800 |
| Match | `00000000-0000-4000-8000-201000100000` | WC30-M01, Morocco–Netherlands, GROUP_STAGE |
| Hotel | `00000000-0000-4000-8000-310001000000` | Hotel Atlas Al Manzah, HOTEL ★4, 950.00 MAD |
| Restaurant | `00000000-0000-4000-8000-410001000000` | Dar Dada, Moroccan, MID, 4.50 |
| Transport | `00000000-0000-4000-8000-510001000000` | Casablanca Tramway T1, TRAM, 25.00 MAD |
| Place | `00000000-0000-4000-8000-610001000000` | Hassan II Mosque, ATTRACTION |

Seed totals per the V3 gate: 6 cities · 12 matches · 30 hotels · 30 restaurants · 18 transport · 24 places.

---

## 4. Cities & matches

### `GET /api/v1/cities` — `?page=&size=&sort=name|slug|stadiumName`

```json
{
  "content": [
    {
      "id": "00000000-0000-4000-8000-101000100000",
      "name": "Casablanca",
      "slug": "casablanca",
      "stadiumName": "Grand Stade de Casablanca",
      "stadiumCapacity": 115000,
      "matchCount": 2,
      "lat": 33.573100,
      "lon": -7.589800
    }
  ],
  "page": 0, "size": 20, "totalElements": 6, "totalPages": 1
}
```

### `GET /api/v1/cities/{cityId}` — detail adds `description`

```json
{
  "id": "00000000-0000-4000-8000-101000100000",
  "name": "Casablanca",
  "slug": "casablanca",
  "stadiumName": "Grand Stade de Casablanca",
  "stadiumCapacity": 115000,
  "matchCount": 2,
  "lat": 33.573100,
  "lon": -7.589800,
  "description": "Morocco's largest city and economic capital — Atlantic corniche, Art Deco centre and the tournament's biggest stadium."
}
```

### `GET /api/v1/cities/{cityId}/matches` — `?page=&size=` (no sort param)

Unknown city → 404 (shape in §2, `path` = `/api/v1/cities/{id}/matches`).

```json
{
  "content": [
    {
      "id": "00000000-0000-4000-8000-201000100000",
      "matchCode": "WC30-M01",
      "homeTeam": "Morocco",
      "awayTeam": "Netherlands",
      "kickoffAt": "2030-06-15T18:00:00Z",
      "stage": "GROUP_STAGE",
      "cityId": "00000000-0000-4000-8000-101000100000",
      "cityName": "Casablanca"
    }
  ],
  "page": 0, "size": 20, "totalElements": 2, "totalPages": 1
}
```

### `GET /api/v1/matches` — `?cityId=&dateFrom=&dateTo=&page=&size=&sort=kickoffAt|matchCode`

`dateFrom`/`dateTo` are **full ISO-8601 instants** (`2030-06-01T00:00:00Z`), window bounds
inclusive. Same `MatchDto` shape as above. `dateTo` alone = "everything up to"; unknown `cityId`
→ 404.

### `GET /api/v1/matches/{matchId}` — same shape as `MatchDto` (detail ≡ list item).

---

## 5. Catalog — hotels

### `GET /api/v1/hotels`

Params: `cityId` · `minPrice`/`maxPrice` (MAD, inclusive) · `minStars` (1–5; unrated rows have
`stars: null` and are **excluded** by `minStars`) · `minRating` (0–5, inclusive) ·
`maxDistanceKm` (inclusive) · `page` · `size` · `sort=price|rating_avg|distance_km`.

```json
{
  "content": [
    {
      "id": "00000000-0000-4000-8000-310001000000",
      "name": "Hotel Atlas Al Manzah",
      "type": "HOTEL",
      "stars": 4,
      "pricePerNight": 950.00,
      "ratingAvg": 4.40,
      "distanceKm": 2.10,
      "latitude": 33.585200,
      "longitude": -7.601200,
      "cityId": "00000000-0000-4000-8000-101000100000",
      "cityName": "Casablanca"
    }
  ],
  "page": 0, "size": 20, "totalElements": 30, "totalPages": 2
}
```

`type` ∈ `HOTEL | RIAD | APARTMENT | HOSTEL`. `stars` is `null` for unrated apartments/hostels.

### `GET /api/v1/hotels/{hotelId}` — detail adds `description` and `imageUrl`:

```json
{
  "id": "00000000-0000-4000-8000-310001000000",
  "name": "Hotel Atlas Al Manzah",
  "description": "Modern 4-star near the corniche.",
  "imageUrl": null,
  "type": "HOTEL",
  "stars": 4,
  "pricePerNight": 950.00,
  "ratingAvg": 4.40,
  "distanceKm": 2.10,
  "latitude": 33.585200,
  "longitude": -7.601200,
  "cityId": "00000000-0000-4000-8000-101000100000",
  "cityName": "Casablanca"
}
```

---

## 6. Catalog — restaurants

### `GET /api/v1/restaurants`

Params: `cityId` · `cuisine` (**case-insensitive contains** — `cuisine=moroccan` matches
"Moroccan"; `%`, `_`, and `\` are literal characters; blank = no filter) ·
`priceRange=BUDGET|MID|PREMIUM` · `minRating` (inclusive) ·
`page` · `size` · `sort=rating_avg|distance_km` (**no `price` key**).

```json
{
  "content": [
    {
      "id": "00000000-0000-4000-8000-410001000000",
      "name": "Dar Dada",
      "cuisine": "Moroccan",
      "priceRange": "MID",
      "ratingAvg": 4.50,
      "distanceKm": 2.30,
      "latitude": 33.589100,
      "longitude": -7.603100,
      "cityId": "00000000-0000-4000-8000-101000100000",
      "cityName": "Casablanca"
    }
  ],
  "page": 0, "size": 20, "totalElements": 30, "totalPages": 2
}
```

### `GET /api/v1/restaurants/{restaurantId}` — adds `description`, `imageUrl` (same pattern as hotels).

---

## 7. Catalog — transport (list-only, unpaginated)

### `GET /api/v1/transport` — `?cityId=&mode=TRAM|BUS|TRAIN|TAXI|WALK`

**Plain JSON array** — no `PageResponse` wrapper, no `page`/`size`/`sort` params (frozen
contract). Ordered by city **name**, then option name. **No detail route.** WALK rows carry
`price: 0.00`; TAXI/WALK have `lineName: null`.

```json
[
  {
    "id": "00000000-0000-4000-8000-510001000000",
    "name": "Casablanca Tramway T1",
    "mode": "TRAM",
    "lineName": "T1",
    "fromArea": "City Centre",
    "toArea": "Grand Stade",
    "price": 25.00,
    "durationMin": 18,
    "latitude": 33.573900,
    "longitude": -7.590500,
    "cityId": "00000000-0000-4000-8000-101000100000",
    "cityName": "Casablanca"
  }
]
```

---

## 8. Catalog — places (unpaginated list + detail)

### `GET /api/v1/places` — `?cityId=&type=ATTRACTION|FAN_ZONE|EVENT|STATION`

**Plain JSON array**, ordered by city **name**, then place name. Every seed city has a FAN_ZONE.

```json
[
  {
    "id": "00000000-0000-4000-8000-610001000000",
    "name": "Hassan II Mosque",
    "type": "ATTRACTION",
    "latitude": 33.608300,
    "longitude": -7.632500,
    "cityId": "00000000-0000-4000-8000-101000100000",
    "cityName": "Casablanca"
  }
]
```

### `GET /api/v1/places/{placeId}` — adds `description`, `imageUrl`:

```json
{
  "id": "00000000-0000-4000-8000-610001000000",
  "name": "Hassan II Mosque",
  "description": "Ocean-top mosque with the tallest minaret in the world.",
  "imageUrl": null,
  "type": "ATTRACTION",
  "latitude": 33.608300,
  "longitude": -7.632500,
  "cityId": "00000000-0000-4000-8000-101000100000",
  "cityName": "Casablanca"
}
```

---

## 9. Things that changed during M3 (so old assumptions don't bite)

- **Transport/places list order is city NAME, then name** — T7 tests caught that the original
  sort key resolved to the `city_id` UUID (random cross-city order). Fixed in
  `aac9ae9`; don't re-sort client-side to "fix" it.
- **Restaurant filter param is `priceRange`** but the JSON field is also `priceRange`
  (DB column is `price_level` — irrelevant over the wire).
- **`size` is clamped, not rejected** — a UI "500 per page" request quietly returns 100;
  don't rely on `response.size` echoing your request.
- **Empty results are legitimate** for *valid* filters (e.g. `?type=EVENT` in a city without
  events) — only *invalid* filters/values produce 400, only *unknown ids* produce 404.
- **All catalog/match GETs are public** in the final state — no token
  handling needed for this module.

## 10. Where to verify

- Tests: `backend/src/test/java/ma/wcupatlas/modules/**` — every behaviour in this note is
  asserted there (`./mvnw test`).
- Local run: `docker compose up -d db && cd backend && ./mvnw spring-boot:run` →
  `http://localhost:8080/api/v1/...`.
