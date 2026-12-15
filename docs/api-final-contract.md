# AtlasMatch API Contract: Catalog (Cities and Matches)

> Implemented catalog contract. The canonical endpoint reference is
> [`api-conventions.md`](api-conventions.md), with frontend integration types
> in [`frontend-api-handoff.md`](frontend-api-handoff.md).

Draft for sign-off by the catalog owner. Section 1 holds the global rules and applies to every module; sections 2 to 4 are the cities and matches contract; sections 7 to 9 add the endpoints that stay as they are, the hotels, restaurants, transport and places contract, and every DTO in code; section 6 says how the other modules adopt the rules. Once agreed, this is the content of `docs/api-conventions.md`. Changes after sign-off are announced in the team channel before merging.

## 1. Global rules for every module

These apply to every module: auth, users, cities, matches, hotels, restaurants, transport, places, trips, community and chat. A module whose DTOs differ changes to match these rules, not the other way round.

| Topic | Rule |
| --- | --- |
| Base path | `/api/v1` |
| Ids | Lowercase UUID strings, for every resource |
| JSON | camelCase field names |
| Timestamps | ISO-8601 in UTC, for example `2026-06-14T18:00:00Z` |
| Empty values | A field that can be empty is always present and set to `null`; it is never omitted |
| Enums | Stable uppercase codes such as `QUARTER_FINAL`. The API never returns display text for an enum; the frontend translates the code |
| Money | Moroccan dirhams (MAD). Hotels expose `pricePerNight` and transport exposes `price`; restaurants expose a `priceRange` category |
| Auth | Catalog `GET` requests need no session. Account requests use the HttpOnly `JSESSIONID` cookie; browser calls include credentials. Unsafe methods require the CSRF token from `/api/v1/auth/csrf` in `X-XSRF-TOKEN`. |
| Errors | One error shape for every error, as defined in the project doc (timestamp, status, code, message, path, fieldErrors) |
| Lists | One pagination shape for every list: content, page, size, totalElements, totalPages |
| Sorting | A single \`sort=field\[,asc |

### Language

- Content is available in English (`en`, default), French (`fr`) and Arabic (`ar`).
- The language is chosen with the `Accept-Language` header. The `lang` query parameter is an explicit override and wins over the header.
- Translated fields are names and descriptions only. Enums are never translated by the backend.
- When a translation is missing, the server falls back to English.
- Every response states the language actually used in a `Content-Language` header.

### Media

- Files such as city photos are served by the backend under the `/api/v1` prefix and are public, so they need no token.
- A field that points to a file holds a path starting with a slash, never a host name. The frontend uses the value as received, so an absolute URL can replace it later without a frontend change.
- The description of an image is built from the translated name of the thing it shows; there is no separate translated field.

## 2. Endpoints

All routes are public and accept the optional `lang` parameter.

| Method | URL | Optional query parameters | Success response |
| --- | --- | --- | --- |
| GET | `/api/v1/cities` | `page`, `size`, `sort` = `name`, `slug` or `stadiumName` | Page of City |
| GET | `/api/v1/cities/{cityId}` |  | CityDetail |
| GET | `/api/v1/cities/{cityId}/matches` | `page`, `size` | Page of Match |
| GET | `/api/v1/matches` | `cityId`, `dateFrom`, `dateTo`, `page`, `size`, `sort` = `kickoffAt` or `matchCode` | Page of Match |
| GET | `/api/v1/matches/{matchId}` |  | MatchDetails |
| GET | `/api/v1/teams/{teamId}` | `lang` | Team |
| GET | `/api/v1/teams/{teamId}/squad` |  | Squad |

## 3. Models

### City

| Field | Type | Notes |
| --- | --- | --- |
| `id` | UUID |  |
| `name` | string | Translated |
| `slug` | string | Stable short name, such as `casablanca` |
| `stadiumName` | string | Translated. Single source for every stadium name shown elsewhere |
| `stadiumCapacity` | number or null |  |
| `matchCount` | number | Number of matches the city will host |
| `lat`, `lon` | number |  |
| `imageUrl` | string or null | Path starting with a slash to a photo served by the backend. The frontend uses it as received and shows a fallback look when null |

### CityDetail

Everything in City, plus `description` (translated string or null).

### Match

| Field | Type | Notes |
| --- | --- | --- |
| `id` | UUID |  |
| `matchCode` | string | Stable human-readable key; also a sort field |
| `kickoffAt` | UTC timestamp | Replaces the separate date and time fields |
| `stage` | code | `GROUP_STAGE`, `ROUND_OF_32`, `ROUND_OF_16`, `QUARTER_FINAL`, `SEMI_FINAL`, `THIRD_PLACE`, `FINAL` |
| `group` | string or null | `A` to `H` in the group stage, null in knockout rounds |
| `status` | code | `SCHEDULED`, `ONGOING`, `COMPLETED`, `POSTPONED`, `CANCELLED` |
| `score` | object or null | `home` and `away` numbers. Null until the match has started |
| `homeTeam`, `awayTeam` | TeamSummary or null | Null while a knockout side is not yet decided. Home and away are only names for the two sides, not a claim about who hosts |
| `location` | object | `cityId`, translated `cityName`, translated `stadiumName` |

### TeamSummary

| Field | Type | Notes |
| --- | --- | --- |
| `id` | UUID |  |
| `name` | string | Translated common name |
| `countryCode` | string | FIFA three-letter code. The frontend maps it to a flag asset |

## 4. Team and match details

The catalog detail slice is implemented. Team and match lists remain compact.

- Full **Team**: official name, nickname, and a `GET` endpoint for it.
- **Player**: name, jersey number, position, team, and statistics. Position codes: `FORWARD`, `MIDFIELDER`, `DEFENDER`, `GOALKEEPER`.
- **Squad**: players and manager. The captain is stored only in the match lineup, not on the squad.
- **Goal**: scorer, scoring team, assist (nullable), minute, added time (nullable, always present), and type. Type codes: `NORMAL`, `PENALTY`, `OWN_GOAL`, `FREE_KICK`.
- **Lineup**: team, players and captain for one match.
- **MatchDetails**: the Match plus its goals and lineups, returned by the match detail endpoint.

Team lists must never embed squads, so list responses stay small.

## 5. Decisions taken

1. **Date filters.** `dateFrom` and `dateTo` are inclusive calendar dates interpreted in Morocco time, while `kickoffAt` stays in UTC.
2. **Detail routes.** They use ids only; the slug is a field, not a lookup key.
3. **Country codes.** FIFA three-letter codes.
4. **City image.** A path starting with a slash, served by the backend under the `/api/v1` prefix, public, used by the frontend as received.
5. **Image description.** Built from the translated city name.
6. **Match filters.** City and date range only.

## 6. Applying the rules to the other modules

Each module owner checks the DTOs of their module against section 1 before merging, and announces any difference in the team channel first.

- **Ids:** every resource id (users, hotels, restaurants, transport, places, trips and the rest) is a lowercase UUID string.
- **Enums:** the place `type`, the transport `mode`, the restaurant `priceRange` and any hotel type are stable uppercase codes, never display text.
- **Translated content:** names and descriptions of hotels, restaurants, transport and places follow `Accept-Language`, with the English fallback and the `Content-Language` header.
- **Prices and distances:** prices are in MAD, and a field name carries its unit, as the hotel filter `maxDistanceKm` already does.
- **Timestamps and empty values:** UTC ISO-8601, and a field that can be empty is present and `null`.
- **Lists:** the same pagination shape, and a documented sort whitelist on every list endpoint, hotels included.
- **Files:** any image or file field follows the media rule in section 1.

## 7. Endpoints that stay as they are

These come from the project doc and keep their URLs. Section 1 now applies to them: every one accepts `lang`, every list is paginated, and every list has a documented sort whitelist.

| Method | URL | Session / CSRF | Query parameters or body | Response |
| --- | --- | --- | --- | --- |
| POST | `/api/v1/auth/register` | No | body `{ email, password, displayName }` | `201 RegisterResponse` |
| GET | `/api/v1/auth/csrf` | No | none | `200 { token }` and sets `XSRF-TOKEN` |
| POST | `/api/v1/auth/login` | CSRF token | body `{ email, password }` | `200 {}` or `200 { twoFactorRequired: true }`; sets session on completed login. A refused login is always `401 INVALID_CREDENTIALS`; five wrong passwords for the same email and address give `429 TOO_MANY_LOGIN_ATTEMPTS` for up to five minutes |
| POST | `/api/v1/auth/2fa/verify` | CSRF token | body `{ code }`; uses pending session | `200 {}` and completes session login |
| POST | `/api/v1/auth/logout` | CSRF token | no body | `204`, invalidates session |
| GET | `/api/v1/users/me` | Session cookie | none | `200 User` |
| PATCH | `/api/v1/users/me` | Session cookie + CSRF token | body `{ displayName }`, 3 to 120 characters without surrounding spaces. Email, password and photo have their own endpoints | `200 User` |
| GET | `/api/v1/hotels` | No | `cityId`, `minPrice`, `maxPrice`, `minStars`, `minRating`, `maxDistanceKm`, `page`, `size`, `sort` | Page of Hotel |
| GET | `/api/v1/hotels/{hotelId}` | No | none | HotelDetail |
| GET | `/api/v1/restaurants` | No | `cityId`, `cuisine`, `priceRange`, `minRating`, `page`, `size`, `sort` | Page of Restaurant |
| GET | `/api/v1/restaurants/{restaurantId}` | No | none | RestaurantDetail |
| GET | `/api/v1/transport` | No | `cityId`, `mode`, `page`, `size`, `sort` | Page of TransportOption |
| GET | `/api/v1/places` | No | `cityId`, `type`, `page`, `size`, `sort` | Page of Place |
| GET | `/api/v1/places/{placeId}` | No | none | PlaceDetail |

Sort whitelists: hotels `pricePerNight`, `ratingAvg`, `stars`, `distanceToStadiumKm`, `name`; restaurants `name`, `ratingAvg`, `distanceToStadiumKm`; transport `name`, `price`; places `name`. Each takes `,asc` or `,desc`.

The auth and user shapes come from the implemented backend and are in section 9, under Auth and users.

### Proposed changes to the frozen endpoints

These differ from the project doc and are announced in the team channel before they are merged.

- Hotels carry two distances, so the single `maxDistanceKm` filter is ambiguous. It is replaced by `maxDistanceToStadiumKm` and `maxDistanceToTransportKm`.
- Hotels get a `type` filter, because the project doc lists type among the hotel filters.
- Restaurants get a `maxDistanceToStadiumKm` filter, because the project doc lists distance from the stadium among the restaurant filters.

## 8. Hotels, restaurants, transport and places

The project doc names these modules and their filters but gives no DTOs. The fields below follow the rules of section 1 and cover what the filters and the planned features need. The full types are in section 9.

- **Hotel:** a `type` code, `stars` (null for unrated places), `pricePerNight` in MAD, `ratingAvg` (0 to 5, nullable) with `ratingCount`, `address`, `lat` and `lon`, the two distances `distanceToStadiumKm` and `distanceToTransportKm`, and `imageUrl`. HotelDetail adds `description`.
- **Restaurant:** a `cuisine` code and a `priceRange` code, never a numeric price, plus `ratingAvg`, `ratingCount`, `address`, `lat`, `lon`, `distanceToStadiumKm` and `imageUrl`. RestaurantDetail adds `description`.
- **TransportOption:** a `mode` code, `name`, `description` (how to use it), `price` in MAD (null when free or not applicable), and `lat` and `lon` (null when the option has no single location).
- **Place:** a `type` code, `name`, `address`, `lat`, `lon`, `imageUrl`, and `startsAt` and `endsAt` in UTC, which are set for events and null for everything else. PlaceDetail adds `description`.
- **Lists and details:** as with cities, a list item stays small and the long text arrives only in the detail response.

### Still to settle

1. The cuisine codes, the hotel type codes and the price range codes. Section 9 proposes a first list for each.
2. The rating scale. Section 8 assumes 0 to 5, null when no rating is available.
3. What anonymous on the user means, noted in section 9 under Auth and users.

## 9. DTOs in code

TypeScript form of every model. Every id is a lowercase UUID string, every timestamp is UTC ISO-8601, and every field that can be empty is present and set to `null`. Enum values are codes; the frontend translates them.

### Shared

```ts
export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface ApiError {
  timestamp: string;
  status: number;
  code: string;
  message: string;
  path: string;
  fieldErrors: Record<string, string> | null;
}
```

### Auth and users

These are the shapes the backend implements today, with the two changes agreed below: id on the register response and roles on the user.

```ts
export interface RegisterRequest {
  email: string;
  password: string;
  displayName: string;
}

export interface RegisterResponse {
  id: string;
  email: string;
  displayName: string;
}

export interface LoginRequest {
  email: string;
  password: string;
}

export interface AuthResponse {
  twoFactorRequired?: true;
}

export type UserRole = 'USER' | 'ADMIN';

export interface User {
  id: string;
  email: string;
  displayName: string;
  image: string | null;      // a URL, stored as given
  anonymous: boolean;        // meaning not documented yet
  roles: UserRole[];
}

export interface UpdateUserRequest {   // any supplied fields
  displayName?: string;
  email?: string;
  image?: string | null;
}
```

Decisions against the global rules:

- **Register response id.** It changes from `userId` to `id`, like every other resource.
- **Roles.** `User` gains `roles`, a list of codes. `ADMIN` is the only role the project doc names; `USER` is assumed for everyone else.
- **Image.** The user's `image` is a URL, stored as given. The path form of the media rule covers only files the backend hosts itself.
- **Anonymous.** Left as it is for now; its meaning is not documented yet.

### Admin

All admin routes require a session whose current authorities include `ROLE_ADMIN`.
Unsafe requests require the session's CSRF cookie/header pair described in the
auth handoff. Lists use the shared `PageResponse<T>` shape and default to page
`0`, size `20` (maximum `100`).

| Method | Path | Parameters/body | Response |
| --- | --- | --- | --- |
| GET | `/api/v1/admin/users` | optional `q`, `page`, `size`, `sort=createdAt|email|displayName|enabled|id[,asc|desc]` | `PageResponse<AdminUser>` |
| GET | `/api/v1/admin/users/{userId}` | — | `AdminUser` |
| PATCH | `/api/v1/admin/users/{userId}/status` | `{"enabled": boolean}` | `AdminUser` |
| PATCH | `/api/v1/admin/users/{userId}/roles` | `{"roles": ["USER"|"ADMIN"]}` | `AdminUser` |
| DELETE | `/api/v1/admin/users/{userId}` | — | `204 No Content` |
| GET | `/api/v1/admin/moderation` | required `type`; optional `hidden`, `page`, `size`, `sort=createdAt|id[,asc|desc]` | `PageResponse<ModerationItem>` |
| PATCH | `/api/v1/admin/moderation/{type}/{contentId}` | `{"hidden": boolean}` | `204 No Content` |

Moderation `type` values are `TRIP`, `CHAT_MESSAGE`, `DISCUSSION`, and
`DISCUSSION_REPLY`. Hidden content is omitted from regular user-facing lists
and can be restored. `AdminUser` includes account status, roles, 2FA/password
presence, Google-link status, and creation time; it does not expose credentials.
Self-disable, self-demotion, self-deletion, and disabling/demoting/deleting the
last enabled admin are rejected with `409` and code `ADMIN_SELF_LOCKOUT` or
`LAST_ADMIN_REQUIRED`. Invalid input returns `400`; missing resources return
`404`; anonymous and non-admin access return JSON `401` and `403` respectively.

```ts
export interface AdminUser {
  id: string; email: string; displayName: string; image: string | null;
  anonymous: boolean; enabled: boolean; twoFactorEnabled: boolean;
  hasPassword: boolean; googleLinked: boolean; roles: UserRole[];
  createdAt: string;
}

export type ModerationType = 'TRIP' | 'CHAT_MESSAGE' | 'DISCUSSION' | 'DISCUSSION_REPLY';
export interface ModerationItem {
  id: string; type: ModerationType; title: string | null; content: string;
  authorId: string; authorName: string; createdAt: string; hiddenAt: string | null;
}
```

### Cities

```ts
export interface City {
  id: string;
  name: string;               // translated
  slug: string;
  stadiumName: string;        // translated, single source for stadium names
  stadiumCapacity: number | null;
  matchCount: number;         // number of matches the city will host
  lat: number;
  lon: number;
  imageUrl: string | null;    // path starting with a slash
  isWorldCupHost: boolean;
}

export interface CityDetail extends City {
  description: string | null; // translated
}
```

### Matches

The catalog owner's `cityId` and `cityName` on a match now live inside `location`.

```ts
export type MatchStage =
  | 'GROUP_STAGE'
  | 'ROUND_OF_32'
  | 'ROUND_OF_16'
  | 'QUARTER_FINAL'
  | 'SEMI_FINAL'
  | 'THIRD_PLACE'
  | 'FINAL';

export type MatchStatus =
  | 'SCHEDULED'
  | 'ONGOING'
  | 'COMPLETED'
  | 'POSTPONED'
  | 'CANCELLED';

export interface MatchScore {
  home: number;
  away: number;
}

export interface MatchLocation {
  cityId: string;
  cityName: string;           // translated
  stadiumName: string;        // translated
}

export interface TeamSummary {
  id: string;
  name: string;               // translated common name
  countryCode: string;        // FIFA three-letter code
}

export interface Match {
  id: string;
  matchCode: string;
  kickoffAt: string;          // UTC
  stage: MatchStage;
  group: string | null;       // 'A' to 'H' in the group stage
  status: MatchStatus;
  score: MatchScore | null;   // null until the match has started
  homeTeam: TeamSummary | null; // null while a knockout side is undecided
  awayTeam: TeamSummary | null;
  location: MatchLocation;
}
```

### Hotels

```ts
export type HotelType = 'HOTEL' | 'RIAD' | 'APARTMENT' | 'HOSTEL';

export interface Hotel {
  id: string;
  cityId: string;
  name: string;               // translated
  type: HotelType;
  stars: number | null;       // 1 to 5, null for unrated places
  pricePerNight: number;      // MAD
  ratingAvg: number | null;   // 0 to 5, null when unavailable
  ratingCount: number;
  address: string;
  lat: number;
  lon: number;
  distanceToStadiumKm: number | null;
  distanceToTransportKm: number | null;
  imageUrl: string | null;
}

export interface HotelDetail extends Hotel {
  description: string | null; // translated
}
```

### Restaurants

```ts
export type Cuisine =
  | 'MOROCCAN'
  | 'MEDITERRANEAN'
  | 'SEAFOOD'
  | 'INTERNATIONAL'
  | 'FAST_FOOD'
  | 'CAFE';

export type PriceRange = 'BUDGET' | 'MODERATE' | 'PREMIUM';

export interface Restaurant {
  id: string;
  cityId: string;
  name: string;               // translated
  cuisine: Cuisine;
  priceRange: PriceRange;     // a category, never a numeric price
  ratingAvg: number | null;   // 0 to 5, null when unavailable
  ratingCount: number;
  address: string;
  lat: number;
  lon: number;
  distanceToStadiumKm: number | null;
  imageUrl: string | null;
}

export interface RestaurantDetail extends Restaurant {
  description: string | null; // translated
}
```

### Transport

```ts
export type TransportMode = 'TRAIN' | 'BUS' | 'TRAM' | 'TAXI' | 'WALKING';

export interface TransportOption {
  id: string;
  cityId: string;
  mode: TransportMode;
  name: string;               // translated
  description: string | null; // translated, how to use it
  price: number | null;       // MAD, null when free or not applicable
  lat: number | null;         // null when there is no single location
  lon: number | null;
}
```

### Places

```ts
export type PlaceType = 'ATTRACTION' | 'FAN_ZONE' | 'EVENT' | 'STATION';

export interface Place {
  id: string;
  cityId: string;
  type: PlaceType;
  name: string;               // translated
  address: string | null;
  lat: number;
  lon: number;
  startsAt: string | null;    // UTC, set for events only
  endsAt: string | null;      // UTC, set for events only
  imageUrl: string | null;
}

export interface PlaceDetail extends Place {
  description: string | null; // translated
}
```

### Later phase

Not part of the first delivery. They are written here so that the first types leave room for them.

```ts
export type PlayerPosition = 'FORWARD' | 'MIDFIELDER' | 'DEFENDER' | 'GOALKEEPER';

export type GoalType = 'NORMAL' | 'PENALTY' | 'OWN_GOAL' | 'FREE_KICK';

export interface PlayerStats {
  goals: number;
  assists: number;
  yellowCards: number;
  redCards: number;
  starts: number;
  minutesPlayed: number;
}

export interface Player {
  id: string;
  name: string;
  jerseyNumber: number;
  position: PlayerPosition;
  teamId: string;
  stats: PlayerStats;
}

export interface Team {
  id: string;
  name: string;              // translated common name
  officialName: string;      // translated
  nickname: string | null;
  countryCode: string;       // FIFA three-letter code
}

export interface Squad {      // its own endpoint, never embedded in a team list
  teamId: string;
  manager: string;
  players: Player[];
}

export interface Goal {
  scorerId: string;
  scoringTeamId: string;
  assistId: string | null;
  minute: number;
  addedTime: number | null;
  type: GoalType;
}

export interface MatchLineup {
  teamId: string;
  playerIds: string[];
  captainId: string;         // the only place the captain is stored
}

export interface MatchDetails {
  match: Match;
  goals: Goal[];
  lineups: MatchLineup[];
}
```
