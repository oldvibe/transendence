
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
- Every list endpoint is paginated with the common shape below.

## Catalog language selection

All M3 catalog reads (`cities`, `matches`, `hotels`, `restaurants`, `transport`,
and `places`) accept localized display content without changing their JSON field
names or pagination/filter/sort behaviour. Every `/api/v1` response includes
the resolved language in `Content-Language`.

- Supported languages: `en` (default), `fr`, and `ar`.
- Selection priority: `?lang=` query parameter, then `Accept-Language`, then
  English. Regional forms select their base language: `fr-MA` → `fr`, `ar-MA`
  → `ar`.
- `?lang=fr` therefore takes precedence over `Accept-Language: ar`. A blank or
  unsupported explicit language is `400 VALIDATION_ERROR`; unsupported/missing
  request headers fall back to English.
- Localized fields are catalog display text only: city name/stadium/description;
  hotel, restaurant, transport and place name/description; and city/stadium
  fields within a match location. IDs, slugs, enum/technical keys, numeric
  values, URLs, and stable JSON property names are never translated.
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

## Media

- Public backend-hosted media is available below `/api/v1/media/**`; no access
  token is required.
- Media fields contain a path beginning with `/`, not an environment-specific
  host name. The client uses that value unchanged.
- A missing image is represented as `null`; it is never omitted.
- `POST /api/v1/users/me/avatar` uploads the signed-in user's image using a
  `multipart/form-data` part named `file`; it returns `UserDto` with an `image`
  path. `DELETE /api/v1/users/me/avatar` removes the current image and returns
  the updated `UserDto`.
- Uploads accept JPEG or PNG up to 5 MiB, at most 4096 pixels per side and 16
  million pixels total. The server checks the image contents and decodes it;
  the filename and claimed MIME type are not trusted. Invalid images return
  400; requests over the configured multipart limit return 413.
- The upload is the only way to set a profile image: `PATCH /api/v1/users/me` ignores
  `image`, so a profile cannot point other visitors' browsers at an outside site.
- Uploaded images are stored in PostgreSQL and served publicly by their opaque
  URLs. Replacing or deleting an uploaded image invalidates its former URL.
  Profile images are removed when their owning account is deleted.

## Authentication

- Protected routes use the `JSESSIONID` HTTP session cookie. Login, Google
  login, and successful 2FA verification establish the session; logout
  invalidates it.
- The session expires after 30 minutes of inactivity. The cookie is HttpOnly,
  SameSite=Lax, and Secure is configurable (enabled by default in production).
- CSRF protection uses the `XSRF-TOKEN` cookie. Call `GET /api/v1/auth/csrf`
  first, then send its `token` value in the `X-XSRF-TOKEN` header on unsafe
  requests (`POST`, `PUT`, `PATCH`, `DELETE`). Browser requests must include
  credentials (`credentials: 'include'`).
- Credentialed CORS uses the explicit `APP_CORS_ORIGIN` allow-list; wildcard
  origins are rejected.

### Public (no authenticated session required)

- `GET` on `cities`, `matches`, `hotels`, `restaurants`, `transport`, `places`
- `GET /api/v1/auth/csrf`
- `POST /api/v1/auth/register`, `POST /api/v1/auth/login`,
  `POST /api/v1/auth/google`, `POST /api/v1/auth/2fa/verify`,
  `POST /api/v1/auth/logout`

### Protected (any authenticated session)

- `/api/v1/users/me`, `/api/v1/trips/**`,
  `/api/v1/community/**`, `/api/v1/chat/**`

### Admin only (`ROLE_ADMIN`)

- `/api/v1/admin/**`

## Endpoint catalog

### Auth — M2
```
POST /api/v1/auth/register    { email, password, displayName }        → 201 { id, email, displayName }
POST /api/v1/auth/login       { email, password }                     → 200 {} (sets JSESSIONID)
POST /api/v1/auth/logout                                             → 204 (invalidates session)
GET  /api/v1/auth/csrf                                               → 200 { token } (sets XSRF-TOKEN)
```

Login on an account with 2FA enabled returns `{ "twoFactorRequired": true }`.
The pending challenge is bound to the server session; complete it with
`POST /api/v1/auth/2fa/verify { "code": "123456" }`. Success establishes the
authenticated session and returns `{}`. There is no refresh endpoint.

### Users — M2
```
GET   /api/v1/users/me                                                → 200 UserDto
PATCH /api/v1/users/me          { displayName }  (3–120, trimmed)      → 200 UserDto
PATCH /api/v1/users/me/email    { email, currentPassword }            → 200 UserDto
PATCH /api/v1/users/me/password { currentPassword, newPassword }      → 204 (other sessions end)
DELETE /api/v1/users/me         { password }                          → 204
```

`UserDto` contains `id`, `email`, `displayName`, nullable `image`,
`anonymous`, and `roles` (uppercase role codes).

### Cities & matches — M3
```
GET  /api/v1/cities                     ?page=&size=&sort=            → 200 Page<CityDto>
GET  /api/v1/cities/{cityId}                                          → 200 CityDetailDto
GET  /api/v1/cities/{cityId}/matches    ?page=&size=                  → 200 Page<MatchDto>
GET  /api/v1/matches                    ?cityId=&dateFrom=&dateTo=&page=&size= → 200 Page<MatchDto>
GET  /api/v1/matches/{matchId}                                        → 200 MatchDetailsDto
```

#### Match data model

- `Match` and match detail use the same shape: `group`, `status`, nullable
  `score`, nullable `TeamSummary` home/away slots, and a nested `location`
  (`cityId`, translated `cityName`, translated `stadiumName`).
- Stages are `GROUP_STAGE`, `ROUND_OF_32`, `ROUND_OF_16`, `QUARTER_FINAL`,
  `SEMI_FINAL`, `THIRD_PLACE`, and `FINAL`. Statuses are `SCHEDULED`,
  `ONGOING`, `COMPLETED`, `POSTPONED`, and `CANCELLED`.
- A still-undecided knockout side is `null`, not a placeholder string.
- `GET /matches/{matchId}` returns `MatchDetailsDto`: `{ match, goals,
  lineups }`. Goal and lineup arrays are empty until match data is published;
  every nullable `assistId` and `addedTime` is present as `null`.
- Teams have no endpoint of their own: the match detail carries their squads.
  Match lists never embed a squad.
- A city has one canonical stadium, which is the source for match location and
  hotel/restaurant stadium distances.
- `dateFrom` and `dateTo` are inclusive `yyyy-MM-dd` calendar dates interpreted
  in `Africa/Casablanca`; fixture `kickoffAt` remains a UTC timestamp.

#### Coordinate field names

All catalog DTOs use `lat`/`lon`.

### Catalog — M3
```
GET  /api/v1/hotels                     ?cityId=&minPrice=&maxPrice=&minStars=&minRating=&maxDistanceToStadiumKm=&maxDistanceToTransportKm=&type=&page=&size=&sort=
GET  /api/v1/hotels/{hotelId}
GET  /api/v1/restaurants                ?cityId=&cuisine=&priceRange=&minRating=&maxDistanceToStadiumKm=&search=&page=&size=&sort=
GET  /api/v1/restaurants/{restaurantId}
GET  /api/v1/transport                  ?cityId=&mode=&page=&size=&sort=
GET  /api/v1/places                     ?cityId=&type=ATTRACTION|FAN_ZONE|EVENT|STATION&page=&size=&sort=
GET  /api/v1/places/{placeId}
```

Filter semantics agreed with M5:
- Restaurant `search` is an optional, trimmed, case-insensitive literal substring of the
  original name or its translation for the selected language. Blank values are ignored;
  the maximum is 120 characters. `%`, `_` and `\` are literal characters, not wildcards.
  The filter combines with city, cuisine, rating, sorting and pagination.
- `minPrice`/`maxPrice` in MAD; distance filters are km to the city's primary stadium or transport option.
- `HotelDto.pricePerNight` and `TransportOptionDto.price` are amounts in MAD.
  Restaurants deliberately expose `priceRange`, not a numeric price.
- Since V30, unknown values are null, never guessed: `pricePerNight`, `priceRange`, `address`,
  `ratingAvg`, transport `price` and `durationMin`. Price and rating filters skip these rows.
- Lists leave out rows that could not be verified (`listed = false`). They still answer by id.
- City detail has `stadiumLat`, `stadiumLon` and `stadiumStatus` (`OPERATIONAL`, `UNDER_CONSTRUCTION`
  or null). `lat`/`lon` stay the city centre. `MatchDto.demo` marks an invented sample fixture.
- Hotel sort whitelist: `pricePerNight`, `ratingAvg`, `stars`, `distanceToStadiumKm`, `name`; restaurant sort whitelist: `name`, `ratingAvg`, `distanceToStadiumKm`.
- Unknown filter values → `400 VALIDATION_ERROR`, not empty results.
- Transport and places use the shared pagination envelope. Their sort fields are
  respectively `name`, `price` and `name`.
- Hotel type codes are `HOTEL`, `RIAD`, `APARTMENT`, `HOSTEL`; restaurant
  cuisine codes are `MOROCCAN`, `MEDITERRANEAN`, `SEAFOOD`, `INTERNATIONAL`,
  `FAST_FOOD`, `CAFE`; price ranges are `BUDGET`, `MODERATE`, `PREMIUM`.
- List items include `imageUrl` where the resource has media.

### Trips — phase 4

All trip routes require an authenticated session and are strictly owner-scoped: another
user's trip or item is returned as `404 NOT_FOUND`.

```
POST   /api/v1/trips                         { title, cityId, startDate, endDate } → 201 TripDetail
GET    /api/v1/trips                         ?cityId=&page=&size=                 → Page<TripSummary>
GET    /api/v1/trips/{tripId}                                                          → TripDetail
PATCH  /api/v1/trips/{tripId}                { title?, startDate?, endDate? }       → TripDetail
DELETE /api/v1/trips/{tripId}                                                          → 204
POST   /api/v1/trips/{tripId}/items          { type, refId?, date, time?, note? }    → 201 TripItem
PATCH  /api/v1/trips/{tripId}/items/{itemId} { date?, time?, note?, position? }      → TripItem
DELETE /api/v1/trips/{tripId}/items/{itemId}                                           → 204
```

`type` is one of `MATCH`, `HOTEL`, `RESTAURANT`, `PLACE`, `NOTE`. `NOTE` has a
null `refId`; every other type must reference an existing resource in the
trip's city. The detail has every day in the inclusive date range, ordered
items and resolved card display data. Moving dates or positions renumbers that
day; changing a trip range that would exclude an item is rejected with 400.
A trip ends at most 7 days after its start (`TRIP_TOO_LONG`) and starts today
or later in Morocco's time zone (`TRIP_START_IN_PAST`). A PATCH only checks these
rules for dates that change.

### Community and chat — phase 4

```
POST   /api/v1/community/channels                              { name, description?, cityId? } → 201 Channel
GET    /api/v1/community/channels                              ?page=&size=                     → Page<Channel>
POST   /api/v1/community/channels/{channelId}/members                                            → 204
DELETE /api/v1/community/channels/{channelId}/members/me                                         → 204
POST   /api/v1/community/channels/{channelId}/discussions { title, body }                        → 201 Discussion
GET    /api/v1/community/channels/{channelId}/discussions ?page=&size=                           → Page<Discussion>
GET    /api/v1/community/discussions/{discussionId}                                               → DiscussionDetail
POST   /api/v1/community/discussions/{discussionId}/replies { body }                              → 201 Reply
GET    /api/v1/chat/channels/{channelId}/messages          ?page=&size=                           → Page<ChatMessage>
POST   /api/v1/chat/channels/{channelId}/messages          { body }                               → 201 ChatMessage
```

Users are automatically joined when they create a channel; joining is required
before reading/posting discussions or chat. Chat is also available through
STOMP: connect to `/ws` with the authenticated HTTP session cookie, send to
`/app/channels/{channelId}/messages`, and subscribe to
`/topic/channels/{channelId}`. The server persists, authorizes, then broadcasts
the same `ChatMessage` returned by REST.

### Status codes

| Code | When |
|---|---|
| 200 | read/update success |
| 201 | resource created (register) — include `Location` when applicable |
| 204 | success with no body (logout, delete) |
| 400 | validation error (`VALIDATION_ERROR` + `fieldErrors`) |
| 401 | missing or invalid session (`AUTH_REQUIRED`) |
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
- `code` is a stable uppercase machine-readable string: `VALIDATION_ERROR`, `UNAUTHORIZED`,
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

- Defaults: `page=0`, `size=20`; size is clamped to the inclusive range 1–100.
- `sort=field,asc|desc` — only whitelisted fields per endpoint; a missing
  direction means ascending, and any other direction is a `400 VALIDATION_ERROR`.
- Catalog and trip lists have a stable order: equal values are ordered by `id`, and
  without `sort` rows come in creation order. Missing values (e.g. a hotel without
  stars) come last in both directions.
- A page whose row offset exceeds 2147483647 is a `400 INVALID_PAGE`; a normal page
  past the end is an empty page.

## WebSocket (chat — later phases)

- Endpoint: `/ws` (STOMP over SockJS fallback allowed in dev).
- Server prefix: `/app`; topic prefix: `/topic` (broadcast) and `/queue` (per-user).
- Auth: authenticated HTTP session cookie on the WebSocket handshake; anonymous connections are rejected.
  Open connections close when the account is disabled or deleted, or its password changes.
- Payloads reuse the same error shape inside message-error frames.
