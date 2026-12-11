# Frontend API handoff

> Implemented catalog contract. This replaces the earlier M3 handoff. All IDs
> are lowercase UUID strings, timestamps are UTC ISO-8601 strings, and nullable
> fields are present as `null` rather than omitted.

## Shared rules

- Base path: `/api/v1`.
- Public catalog reads require no session.
- Lists return `PageResponse<T>` and accept `page` (default `0`) and `size`
  (default `20`, maximum `100`).
- `lang=en|fr|ar` overrides `Accept-Language`; English is the fallback.
- Every `/api/v1` response includes `Content-Language` with the language used.
- Names and descriptions are translated. Enum values are stable English codes
  and must be translated by the frontend.
- Prices are MAD. `imageUrl` values are backend paths (or `null`), never a
  frontend-relative asset name.
- Public backend-hosted media is served below `/api/v1/media/**`.

## Auth and account

```ts
export interface RegisterResponse { id: string; email: string; displayName: string; }
export interface LoginResponse { twoFactorRequired?: true; }
export type UserRole = 'USER' | 'ADMIN';
export interface User {
  id: string; email: string; displayName: string; image: string | null;
  anonymous: boolean; roles: UserRole[];
}
```

Login no longer returns application tokens. Send browser requests with
`credentials: 'include'` (or Axios `withCredentials: true`). Before the first
unsafe request, call `GET /api/v1/auth/csrf` with credentials; the server sets
`XSRF-TOKEN` and returns `{ token }`. Send that value as `X-XSRF-TOKEN` on every
`POST`, `PUT`, `PATCH`, and `DELETE`. After login, use the session cookie for
protected routes such as `/api/v1/users/me`; logout is a bodyless
`POST /api/v1/auth/logout` and invalidates the session.

The backend has been migrated, but this handoff does not imply a frontend code
change. Existing frontend token storage/interceptors must be migrated before
they can use the new auth flow.

## Admin

Every `/api/v1/admin/**` endpoint requires an authenticated session with the
`ADMIN` role. Send credentials on requests. Mutating requests also require the
`X-XSRF-TOKEN` header obtained from `/api/v1/auth/csrf`. Anonymous requests
receive `401`; authenticated non-admin users receive `403`.

| Method | URL | Query/body | Response |
| --- | --- | --- | --- |
| GET | `/api/v1/admin/users` | `q`, `page`, `size`, `sort=createdAt|email|displayName|enabled|id[,asc|desc]` | `PageResponse<AdminUser>` |
| GET | `/api/v1/admin/users/{userId}` | — | `AdminUser` |
| PATCH | `/api/v1/admin/users/{userId}/status` | `{"enabled": boolean}` | `AdminUser` |
| PATCH | `/api/v1/admin/users/{userId}/roles` | `{"roles": ["USER"|"ADMIN"]}` | `AdminUser` |
| DELETE | `/api/v1/admin/users/{userId}` | — | `204 No Content` |
| GET | `/api/v1/admin/moderation` | required `type`, optional `hidden`, `page`, `size`, `sort=createdAt|id[,asc|desc]` | `PageResponse<ModerationItem>` |
| PATCH | `/api/v1/admin/moderation/{type}/{contentId}` | `{"hidden": boolean}` | `204 No Content` |

`q` searches user email and display name. Page size defaults to `20` and is
capped at `100`. Moderation `type` is one of `TRIP`, `CHAT_MESSAGE`,
`DISCUSSION`, or `DISCUSSION_REPLY`. Hiding is reversible; hidden content is
excluded from regular user-facing lists. An administrator cannot disable,
demote, or delete themself, nor remove the last enabled administrator. Those
conflicts return `409` (`ADMIN_SELF_LOCKOUT` or `LAST_ADMIN_REQUIRED`).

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

```ts
export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}
```

## Cities and matches

| Method | URL | Query | Response |
| --- | --- | --- | --- |
| GET | `/api/v1/cities` | `page`, `size`, `sort=name|slug|stadiumName[,asc|desc]`, `lang` | `PageResponse<City>` |
| GET | `/api/v1/cities/{cityId}` | `lang` | `CityDetail` |
| GET | `/api/v1/cities/{cityId}/matches` | `page`, `size`, `lang` | `PageResponse<Match>` |
| GET | `/api/v1/matches` | `cityId`, inclusive Morocco-calendar `dateFrom`, `dateTo` (`yyyy-MM-dd`), `page`, `size`, `sort=kickoffAt|matchCode[,asc|desc]`, `lang` | `PageResponse<Match>` |
| GET | `/api/v1/matches/{matchId}` | `lang` | `MatchDetails` |
| GET | `/api/v1/teams/{teamId}` | `lang` | `Team` |
| GET | `/api/v1/teams/{teamId}/squad` | — | `Squad` |

```ts
export interface City {
  id: string;
  name: string;
  slug: string;
  stadiumName: string;
  stadiumCapacity: number | null;
  matchCount: number;
  lat: number;
  lon: number;
  imageUrl: string | null;
}
export interface CityDetail extends City { description: string | null; }

export type MatchStage = 'GROUP_STAGE' | 'ROUND_OF_32' | 'ROUND_OF_16'
  | 'QUARTER_FINAL' | 'SEMI_FINAL' | 'THIRD_PLACE' | 'FINAL';
export type MatchStatus = 'SCHEDULED' | 'ONGOING' | 'COMPLETED' | 'POSTPONED' | 'CANCELLED';
export interface TeamSummary { id: string; name: string; countryCode: string; }
export interface MatchScore { home: number; away: number; }
export interface MatchLocation { cityId: string; cityName: string; stadiumName: string; }
export interface Match {
  id: string; matchCode: string; kickoffAt: string; stage: MatchStage;
  group: string | null; status: MatchStatus; score: MatchScore | null;
  homeTeam: TeamSummary | null; awayTeam: TeamSummary | null;
  location: MatchLocation;
}
```

`group` is `A`–`H` for group-stage fixtures and otherwise `null`. A knockout
side not yet determined is `null`, not `TBD`. A city has one canonical stadium;
`location.stadiumName`, city distances, and hotel/restaurant proximity all use
that stadium.

```ts
export type PlayerPosition = 'FORWARD' | 'MIDFIELDER' | 'DEFENDER' | 'GOALKEEPER';
export type GoalType = 'NORMAL' | 'PENALTY' | 'OWN_GOAL' | 'FREE_KICK';
export interface PlayerStats { goals: number; assists: number; yellowCards: number; redCards: number; starts: number; minutesPlayed: number; }
export interface Player { id: string; name: string; jerseyNumber: number; position: PlayerPosition; teamId: string; stats: PlayerStats; }
export interface Team { id: string; name: string; officialName: string; nickname: string | null; countryCode: string; }
export interface Squad { teamId: string; manager: string; players: Player[]; }
export interface Goal { scorerId: string; scoringTeamId: string; assistId: string | null; minute: number; addedTime: number | null; type: GoalType; }
export interface MatchLineup { teamId: string; playerIds: string[]; captainId: string; }
export interface MatchDetails { match: Match; goals: Goal[]; lineups: MatchLineup[]; }
```

## Accommodation and discovery

| Method | URL | Query | Response |
| --- | --- | --- | --- |
| GET | `/api/v1/hotels` | `cityId`, `minPrice`, `maxPrice`, `minStars`, `minRating`, `maxDistanceToStadiumKm`, `maxDistanceToTransportKm`, `type`, `page`, `size`, `sort=pricePerNight|ratingAvg|stars|distanceToStadiumKm|name[,asc|desc]`, `lang` | `PageResponse<Hotel>` |
| GET | `/api/v1/hotels/{hotelId}` | `lang` | `HotelDetail` |
| GET | `/api/v1/restaurants` | `cityId`, `cuisine`, `priceRange`, `minRating`, `maxDistanceToStadiumKm`, `page`, `size`, `sort=name|ratingAvg|distanceToStadiumKm[,asc|desc]`, `lang` | `PageResponse<Restaurant>` |
| GET | `/api/v1/restaurants/{restaurantId}` | `lang` | `RestaurantDetail` |
| GET | `/api/v1/transport` | `cityId`, `mode`, `page`, `size`, `sort=name|price[,asc|desc]`, `lang` | `PageResponse<TransportOption>` |
| GET | `/api/v1/places` | `cityId`, `type`, `page`, `size`, `sort=name[,asc|desc]`, `lang` | `PageResponse<Place>` |
| GET | `/api/v1/places/{placeId}` | `lang` | `PlaceDetail` |

```ts
export type HotelType = 'HOTEL' | 'RIAD' | 'APARTMENT' | 'HOSTEL';
export interface Hotel {
  id: string; cityId: string; name: string; type: HotelType; stars: number | null;
  pricePerNight: number; ratingAvg: number | null; ratingCount: number; address: string;
  lat: number; lon: number; distanceToStadiumKm: number | null;
  distanceToTransportKm: number | null; imageUrl: string | null;
}
export interface HotelDetail extends Hotel { description: string | null; }

export type Cuisine = 'MOROCCAN' | 'MEDITERRANEAN' | 'SEAFOOD' | 'INTERNATIONAL' | 'FAST_FOOD' | 'CAFE';
export type PriceRange = 'BUDGET' | 'MODERATE' | 'PREMIUM';
export interface Restaurant {
  id: string; cityId: string; name: string; cuisine: Cuisine; priceRange: PriceRange;
  ratingAvg: number | null; ratingCount: number; address: string; lat: number; lon: number;
  distanceToStadiumKm: number | null; imageUrl: string | null;
}
export interface RestaurantDetail extends Restaurant { description: string | null; }

export type TransportMode = 'TRAIN' | 'BUS' | 'TRAM' | 'TAXI' | 'WALKING';
export interface TransportOption {
  id: string; cityId: string; mode: TransportMode; name: string;
  description: string | null; price: number | null; lat: number | null; lon: number | null;
}

export type PlaceType = 'ATTRACTION' | 'FAN_ZONE' | 'EVENT' | 'STATION';
export interface Place {
  id: string; cityId: string; type: PlaceType; name: string; address: string | null;
  lat: number; lon: number; startsAt: string | null; endsAt: string | null; imageUrl: string | null;
}
export interface PlaceDetail extends Place { description: string | null; }
```

Invalid filters and sort fields return `400 VALIDATION_ERROR`; unknown resources
and an unknown `cityId` filter return `404 NOT_FOUND`.

