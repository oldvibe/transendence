# API Conventions

> The expanded reference for the contract summarized in
> [`project.md`](project.md#9-api-conventions). **The endpoint list is frozen** — announce
> changes in the team channel before merging a PR that touches it.

## General rules

- Base path: `/api/v1` (dev proxy sends `/api/**` to `localhost:8080`).
- Ids: UUID v4, serialized lowercase.
- JSON: camelCase fields, ISO-8601 timestamps in UTC (`2026-06-14T18:00:00Z`).
- Dates: `yyyy-MM-dd`; times include timezone offset when relevant.
- Enums: UPPER_SNAKE_CASE strings (`ATTRACTION`, `FAN_ZONE`, `TRAIN`…).
- No JPA entities over the wire — controllers return DTO records only.
- List endpoints are paginated by default (shape below). Transport and places
  are explicitly unpaginated exceptions in the endpoint catalog.

## Catalog language selection

All M3 catalog reads (`cities`, `matches`, `hotels`, `restaurants`, `transport`,
and `places`) accept localized display content without changing their JSON field
names or pagination/filter/sort behaviour.

- Supported languages: `en` (default), `fr`, and `ar`.
- Selection priority: `?lang=` query parameter, then `Accept-Language`, then
  English. Regional forms select their base language: `fr-MA` → `fr`, `ar-MA`
  → `ar`.
- `?lang=fr` therefore takes precedence over `Accept-Language: ar`. A blank or
  unsupported explicit language is `400 VALIDATION_ERROR`; unsupported/missing
  request headers fall back to English.
- Localized fields are catalog display text only: city name/stadium/description;
  hotel, restaurant and place name/description (plus restaurant cuisine);
  transport name/description/line/from/to; and flattened `cityName` in catalog
  and match DTOs. IDs, slugs, enum/technical keys, numeric values, URLs, and
  stable JSON property names are never translated.
- A translation row or field may be absent. That field falls back to its English
  primary-table value; no synthetic production translations are generated.
- Selected standard 404/type-mismatch/internal error messages are localized as
  well. The response `code`, `status`, `path`, and field names remain stable;
  clients must continue to branch on `code`, never on translated `message`.

Examples:

```http
GET /api/v1/restaurants?lang=ar
GET /api/v1/cities/00000000-0000-4000-8000-101000100000
Accept-Language: fr-MA
```

## Authentication

- Header on protected routes: `Authorization: Bearer <accessToken>`.
- Access token TTL ~15 min; refresh token ~7 days (`POST /api/v1/auth/refresh`).
- Token payload (unverified claims for reference): `sub` (userId), `role`, `iat`, `exp`.
- Refresh tokens are single-use: refresh revokes the submitted token and returns a replacement; replay returns 401. Logout revokes its submitted refresh token. Clients should coalesce concurrent refresh attempts.

### Public (no token)

- `GET` on `cities`, `matches`, `hotels`, `restaurants`, `transport`, `places`
- `POST /api/v1/auth/register`, `POST /api/v1/auth/login`, `POST /api/v1/auth/refresh`
- Swagger UI: `/swagger-ui.html`, docs: `/v3/api-docs`
- Health: `/actuator/health`

### Protected (any authenticated user)

- `/api/v1/users/me`, `/api/v1/trips/**`, `/api/v1/reviews/**`,
  `/api/v1/community/**`, `/api/v1/chat/**`

### Admin only (`ROLE_ADMIN`)

- `/api/v1/admin/**`

## Endpoint catalog

### Auth — M2
```
POST /api/v1/auth/register    { email, password, displayName }        → 201 { userId, email, displayName }
POST /api/v1/auth/login       { email, password }                     → 200 { accessToken, refreshToken, expiresIn }
POST /api/v1/auth/refresh     { refreshToken }                        → 200 { accessToken, refreshToken, expiresIn }
POST /api/v1/auth/logout      { refreshToken }                        → 204
```

### Users — M2
```
GET   /api/v1/users/me                                                → 200 UserDto
PATCH /api/v1/users/me          { displayName?, email?, ... }          → 200 UserDto
```

### Cities & matches — M3
```
GET  /api/v1/cities                     ?page=&size=&sort=            → 200 Page<CityDto>
GET  /api/v1/cities/{cityId}                                          → 200 CityDetailDto
GET  /api/v1/cities/{cityId}/matches    ?page=&size=                  → 200 Page<MatchDto>
GET  /api/v1/matches                    ?cityId=&dateFrom=&dateTo=&page=&size= → 200 Page<MatchDto>
GET  /api/v1/matches/{matchId}                                        → 200 MatchDetailDto
```

#### Match v1 data model

- `MatchDetailDto` intentionally has the same shape as `MatchDto`. The detail
  route provides a stable deep-link; match-detail pages compose city/stadium and
  nearby catalog data through the returned `cityId`.
- `homeTeam` and `awayTeam` are resolved, non-empty display strings in v1.
  There is no team entity, team identifier, code, flag, squad, lineup, score,
  result, or live status endpoint yet. The frontend must not infer a match
  status from `kickoffAt`.
- `stage` is one of `GROUP_STAGE`, `ROUND_OF_32`, `ROUND_OF_16`,
  `QUARTER_FINAL`, `SEMI_FINAL`, `THIRD_PLACE`, or `FINAL`.
- A city has exactly one canonical primary stadium in v1 (`stadiumName` and
  `stadiumCapacity`). A match belongs to a city and has no separate stadium
  reference, so every match in that city uses its primary stadium.
- A future live-tournament/bracket feature must be announced before merge. It
  will introduce typed team slots for unresolved fixtures (rather than `null`
  or overloaded strings such as `TBD`), plus any team, lineup, result, and
  status data it needs.

#### Coordinate field names

City DTOs use the frozen `lat`/`lon` keys. Catalog DTOs use
`latitude`/`longitude`. Do not rename existing v1 JSON properties; frontend
code may normalize them at its API boundary. A coordinated future API version
can standardize the names.

### Catalog — M3
```
GET  /api/v1/hotels                     ?cityId=&minPrice=&maxPrice=&minStars=&minRating=&maxDistanceKm=&page=&size=&sort=
GET  /api/v1/hotels/{hotelId}
GET  /api/v1/restaurants                ?cityId=&cuisine=&priceRange=&minRating=&page=&size=&sort=
GET  /api/v1/restaurants/{restaurantId}
GET  /api/v1/transport                  ?cityId=&mode=
GET  /api/v1/places                     ?cityId=&type=ATTRACTION|FAN_ZONE|EVENT|STATION
GET  /api/v1/places/{placeId}
```

Filter semantics agreed with M5:
- `minPrice`/`maxPrice` in MAD; `maxDistanceKm` in km (straight-line, rounded to 1 decimal).
- `HotelDto.pricePerNight` and `TransportOptionDto.price` are amounts in MAD.
  Restaurants deliberately expose `priceRange`, not a numeric price.
- Hotel sort whitelist: `rating_avg`, `price`, `distance_km`; restaurant sort
  whitelist: `rating_avg`, `distance_km` (append `,asc` or `,desc`).
- Unknown filter values → `400 VALIDATION_ERROR`, not empty results.
- `transport` and `places` intentionally return stable, unpaginated arrays.
- Hotel `type` is one of `HOTEL`, `RIAD`, `APARTMENT`, `HOSTEL`; restaurant
  `cuisine` is intentionally free text (the filter performs a case-insensitive
  contains match), not an enum.
- List DTOs intentionally omit `imageUrl`; detail DTOs include it. The current
  seed image values are null, so frontend cards should use a placeholder until
  real image assets and a thumbnail/list-image contract are added.

### Status codes

| Code | When |
|---|---|
| 200 | read/update success |
| 201 | resource created (register) — include `Location` when applicable |
| 204 | success with no body (logout, delete) |
| 400 | validation error (`VALIDATION_ERROR` + `fieldErrors`) |
| 401 | missing/expired/invalid token (`UNAUTHORIZED`) |
| 403 | authenticated but not allowed (`FORBIDDEN`, e.g. non-admin on `/admin/**`) |
| 404 | resource not found (`NOT_FOUND`) |
| 409 | conflict (`CONFLICT`, e.g. email already registered) |

## Error shape (every error, every module)

```json
{
  "timestamp": "2026-06-14T18:00:00Z",
  "status": 400,
  "code": "VALIDATION_ERROR",
  "message": "Invalid request",
  "path": "/api/v1/cities",
  "fieldErrors": { "name": "must not be blank" }
}
```

- Produced only by `GlobalExceptionHandler` (shared) — never hand-rolled in a controller.
- `code` is a stable uppercase machine-readable string: `VALIDATION_ERROR`, `UNAUTHORIZED`,
  `FORBIDDEN`, `NOT_FOUND`, `CONFLICT`, `INTERNAL_ERROR`. Frontend switches on `code`.
- `fieldErrors` present only for `VALIDATION_ERROR`; keys are request field names.

## Pagination shape (every list)

```json
{
  "content": [],
  "page": 0,
  "size": 20,
  "totalElements": 0,
  "totalPages": 0
}
```

- Defaults: `page=0`, `size=20`; size is clamped to the inclusive range 1–100.
- `sort=field,asc|desc` — only whitelisted fields per endpoint; a missing
  direction means ascending, and any other direction is a `400 VALIDATION_ERROR`.

## WebSocket (chat — later phases)

- Endpoint: `/ws` (STOMP over SockJS fallback allowed in dev).
- Server prefix: `/app`; topic prefix: `/topic` (broadcast) and `/queue` (per-user).
- Auth: access token in STOMP `Authorization` header on CONNECT; rejected connections get an error frame.
- Payloads reuse the same error shape inside message-error frames.

## Swagger / OpenAPI

- Every controller annotated so `/swagger-ui.html` reflects reality — checked in review.
- DTO records documented with `@Schema` descriptions for non-obvious fields.
