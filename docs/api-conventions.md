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
- Every list endpoint is paginated (shape below), even if it currently fits one page.

## Authentication

- Header on protected routes: `Authorization: Bearer <accessToken>`.
- Access token TTL ~15 min; refresh token ~7 days (`POST /api/v1/auth/refresh`).
- Token payload (unverified claims for reference): `sub` (userId), `role`, `iat`, `exp`.
- Refresh tokens are single-use: refresh revokes the submitted token and returns a replacement; replay returns `401 INVALID_TOKEN`. Logout revokes its submitted refresh token. Clients should coalesce concurrent refresh attempts.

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
DELETE /api/v1/users/me                                               → 204
```

### Cities & matches — M3
```
GET  /api/v1/cities                     ?page=&size=&sort=            → 200 Page<CityDto>
GET  /api/v1/cities/{cityId}                                          → 200 CityDetailDto
GET  /api/v1/cities/{cityId}/matches    ?page=&size=                  → 200 Page<MatchDto>
GET  /api/v1/matches                    ?cityId=&dateFrom=&dateTo=&page=&size= → 200 Page<MatchDto>
GET  /api/v1/matches/{matchId}                                        → 200 MatchDetailDto
```

### Catalog — M3
```
GET  /api/v1/hotels                     ?cityId=&minPrice=&maxPrice=&minStars=&minRating=&maxDistanceKm=&page=&size=&sort=
GET  /api/v1/hotels/{hotelId}
GET  /api/v1/restaurants                ?cityId=&cuisine=&priceRange=&minRating=&page=&size=
GET  /api/v1/restaurants/{restaurantId}
GET  /api/v1/transport                  ?cityId=&mode=
GET  /api/v1/places                     ?cityId=&type=ATTRACTION|FAN_ZONE|EVENT|STATION
GET  /api/v1/places/{placeId}
```

Filter semantics agreed with M5:
- `minPrice`/`maxPrice` in MAD; `maxDistanceKm` in km (straight-line, rounded to 1 decimal).
- `minRating`/`minStars` inclusive; `sort` whitelist: `rating_avg`, `price`, `distance_km` (append `,asc`/`,desc`).
- Unknown filter values → `400 VALIDATION_ERROR`, not empty results.

### Status codes

| Code | When |
|---|---|
| 200 | read/update success |
| 201 | resource created (register) — include `Location` when applicable |
| 204 | success with no body (logout, delete) |
| 400 | validation error (`VALIDATION_ERROR` + `fieldErrors`) |
| 401 | missing credentials (`UNAUTHORIZED`); invalid, expired, wrong-type, or replayed token (`INVALID_TOKEN`) |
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

- Produced by the shared exception handler and Spring Security handlers using the same shape — never hand-rolled in a controller.
- `code` is a stable uppercase machine-readable string: `VALIDATION_ERROR`, `UNAUTHORIZED`, `INVALID_TOKEN`,
  `FORBIDDEN`, `NOT_FOUND`, `CONFLICT`, `INTERNAL_ERROR`. Frontend switches on `code`.
- `fieldErrors` present only for `VALIDATION_ERROR`; keys are request field names.
- Error `message` and `fieldErrors` values follow the `Accept-Language` request header for English (`en`),
  French (`fr`), and Arabic (`ar`). English is the default when the header is missing or unsupported;
  machine-readable error codes and field names do not change.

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

- Defaults: `page=0`, `size=20`, max `size=100` (silently clamped).
- `sort=field,asc|desc` — only whitelisted fields per endpoint.

## WebSocket (chat — later phases)

- Endpoint: `/ws` (STOMP over SockJS fallback allowed in dev).
- Server prefix: `/app`; topic prefix: `/topic` (broadcast) and `/queue` (per-user).
- Auth: access token in STOMP `Authorization` header on CONNECT; rejected connections get an error frame.
- Payloads reuse the same error shape inside message-error frames.

## Swagger / OpenAPI

- Every controller annotated so `/swagger-ui.html` reflects reality — checked in review.
- DTO records documented with `@Schema` descriptions for non-obvious fields.
