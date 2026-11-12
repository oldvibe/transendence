# Frontend API handoff

This is the frontend contract for the endpoints implemented on `dev`. Use the
Angular development proxy and call relative URLs such as `/api/v1/cities`;
do not hard-code `http://localhost:8080` in application code.

## At a glance

- Product API base: `/api/v1`
- IDs: lowercase UUID strings.
- JSON fields: camelCase.
- Timestamps: ISO-8601 UTC strings, for example `2026-06-14T18:00:00Z`.
- Public catalog content is available in English (`en`, default), French
  (`fr`), and Arabic (`ar`). Add `?lang=en|fr|ar`, or send
  `Accept-Language: fr-MA`. The `lang` query parameter wins over the header.
- Catalog `GET` requests need no token. Account requests need
  `Authorization: Bearer <accessToken>`.
- `Hotel.pricePerNight` and `TransportOption.price` are Moroccan dirhams
  (MAD). Restaurants expose a `priceRange`, not a numeric price.

There are **18 implemented product endpoints**: 4 auth, 2 profile, 5
city/match, and 7 catalog endpoints. Trips, reviews, community, chat, and
admin screens do **not** have controller endpoints yet; do not build API calls
for those routes as if they already existed.

## Shared TypeScript contracts

```ts
export interface PageResponse<T> {
  content: T[];
  page: number;           // zero-based
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface ApiError {
  timestamp: string;
  status: number;
  code:
    | 'VALIDATION_ERROR'
    | 'UNAUTHORIZED'
    | 'FORBIDDEN'
    | 'NOT_FOUND'
    | 'CONFLICT'
    | 'INTERNAL_ERROR'
    | 'METHOD_NOT_ALLOWED'
    | 'UNSUPPORTED_MEDIA_TYPE';
  message: string;
  path: string;
  fieldErrors?: Record<string, string>;
}

export type MatchStage =
  | 'GROUP_STAGE'
  | 'ROUND_OF_32'
  | 'ROUND_OF_16'
  | 'QUARTER_FINAL'
  | 'SEMI_FINAL'
  | 'THIRD_PLACE'
  | 'FINAL';

export type HotelType = 'HOTEL' | 'RIAD' | 'APARTMENT' | 'HOSTEL';
```

All paginated endpoints return `PageResponse<T>`. Defaults are `page=0` and
`size=20`; the server clamps size to the range 1–100. `transport` and `places`
are deliberately unpaginated and return a plain JSON array.

For every non-2xx response, read `ApiError.code` rather than parsing the
human-readable `message`, because some messages are localized. Show
`fieldErrors` next to the corresponding form controls for
`VALIDATION_ERROR`. `CONFLICT` is used for an email that is already registered.

## Authentication and profile

| Method | URL | Token | Request body | Success response |
|---|---|---:|---|---|
| `POST` | `/api/v1/auth/register` | No | `{ email, password, displayName }` | `201 { userId, email, displayName }` |
| `POST` | `/api/v1/auth/login` | No | `{ email, password }` | `200 TokenResponse` |
| `POST` | `/api/v1/auth/refresh` | No | `{ refreshToken }` | `200 TokenResponse` |
| `POST` | `/api/v1/auth/logout` | No | `{ refreshToken }` | `204`, no body |
| `GET` | `/api/v1/users/me` | Yes | — | `200 User` |
| `PATCH` | `/api/v1/users/me` | Yes | any supplied fields of `{ displayName, email, image }` | `200 User` |

```ts
export interface TokenResponse {
  accessToken: string;
  refreshToken: string;
  expiresIn: number; // seconds; currently 900 (15 minutes)
}

export interface User {
  id: string;
  email: string;
  displayName: string;
  image: string | null;
  anonymous: boolean;
}
```

Validation: `email` and `displayName` are required on registration; password
is 8–128 characters. Registration intentionally does **not** return tokens:
after a successful registration, direct the user to login (or call login with
the submitted credentials). On logout, clear the client’s saved tokens after
the `204` response. If an authenticated call returns `401`, attempt one refresh
then retry the original request; if refresh fails, clear auth state and route to
login.

## Cities and matches

All routes below are public. They all accept optional `lang=en|fr|ar`.

| Method | URL | Optional query parameters | Success response |
|---|---|---|---|
| `GET` | `/api/v1/cities` | `page`, `size`, `sort=name|slug|stadiumName[,asc|desc]` | `PageResponse<City>` |
| `GET` | `/api/v1/cities/{cityId}` | `lang` | `CityDetail` |
| `GET` | `/api/v1/cities/{cityId}/matches` | `page`, `size`, `lang` | `PageResponse<Match>` |
| `GET` | `/api/v1/matches` | `cityId`, `dateFrom`, `dateTo`, `page`, `size`, `sort=kickoffAt|matchCode[,asc|desc]`, `lang` | `PageResponse<Match>` |
| `GET` | `/api/v1/matches/{matchId}` | `lang` | `Match` |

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
}

export interface CityDetail extends City {
  description: string | null;
}

export interface Match {
  id: string;
  matchCode: string;
  homeTeam: string;
  awayTeam: string;
  kickoffAt: string;
  stage: MatchStage;
  cityId: string;
  cityName: string;
}
```

`GET /matches/{matchId}` deliberately returns this same `Match` shape in v1.
Use `cityId` to load `GET /cities/{cityId}` and the nearby catalog data for a
match-detail page. Every city has one canonical primary stadium; matches have
no separate stadium reference, and hotel/restaurant `distanceKm` is the
straight-line distance to that stadium. `City.matchCount` is the current number
of fixtures assigned to that city.

`homeTeam` and `awayTeam` are resolved display strings in v1. There are no
team IDs/codes, unresolved bracket slots, lineups, scores, or live-status
fields. Do not infer a match status from `kickoffAt`; those need a future,
announced match-data contract. City coordinates keep the frozen `lat`/`lon`
keys; catalog DTOs use `latitude`/`longitude`.

`dateFrom` and `dateTo` are inclusive ISO-8601 instants (for example
`2026-06-14T18:00:00Z`). Invalid UUIDs, dates, filter values, or sort keys are
`400 VALIDATION_ERROR`. An unknown requested resource or `cityId` filter is
`404 NOT_FOUND`, not an empty result.

## Accommodation and discovery catalog

All routes below are public and accept optional `lang=en|fr|ar`.

| Method | URL | Optional query parameters | Success response |
|---|---|---|---|
| `GET` | `/api/v1/hotels` | `cityId`, `minPrice`, `maxPrice`, `minStars`, `minRating`, `maxDistanceKm`, `page`, `size`, `sort=price|rating_avg|distance_km[,asc|desc]`, `lang` | `PageResponse<Hotel>` |
| `GET` | `/api/v1/hotels/{hotelId}` | `lang` | `HotelDetail` |
| `GET` | `/api/v1/restaurants` | `cityId`, `cuisine`, `priceRange=BUDGET|MID|PREMIUM`, `minRating`, `page`, `size`, `sort=rating_avg|distance_km[,asc|desc]`, `lang` | `PageResponse<Restaurant>` |
| `GET` | `/api/v1/restaurants/{restaurantId}` | `lang` | `RestaurantDetail` |
| `GET` | `/api/v1/transport` | `cityId`, `mode=TRAM|BUS|TRAIN|TAXI|WALK`, `lang` | `TransportOption[]` |
| `GET` | `/api/v1/places` | `cityId`, `type=ATTRACTION|FAN_ZONE|EVENT|STATION`, `lang` | `Place[]` |
| `GET` | `/api/v1/places/{placeId}` | `lang` | `PlaceDetail` |

```ts
export interface Hotel {
  id: string;
  name: string;
  type: HotelType;
  stars: number | null;
  pricePerNight: number;
  ratingAvg: number | null;
  distanceKm: number | null;
  latitude: number;
  longitude: number;
  cityId: string;
  cityName: string;
}
export interface HotelDetail extends Hotel {
  description: string | null;
  imageUrl: string | null;
}

export interface Restaurant {
  id: string;
  name: string;
  cuisine: string;
  priceRange: 'BUDGET' | 'MID' | 'PREMIUM';
  ratingAvg: number | null;
  distanceKm: number | null;
  latitude: number;
  longitude: number;
  cityId: string;
  cityName: string;
}
export interface RestaurantDetail extends Restaurant {
  description: string | null;
  imageUrl: string | null;
}

export interface TransportOption {
  id: string;
  name: string;
  mode: 'TRAM' | 'BUS' | 'TRAIN' | 'TAXI' | 'WALK';
  lineName: string | null;
  fromArea: string;
  toArea: string;
  price: number;
  durationMin: number;
  latitude: number;
  longitude: number;
  cityId: string;
  cityName: string;
}

export interface Place {
  id: string;
  name: string;
  type: 'ATTRACTION' | 'FAN_ZONE' | 'EVENT' | 'STATION';
  latitude: number;
  longitude: number;
  cityId: string;
  cityName: string;
}
export interface PlaceDetail extends Place {
  description: string | null;
  imageUrl: string | null;
}
```

Prices are MAD. `maxDistanceKm` is the straight-line distance to the selected
city’s primary stadium. Hotel limits: `minStars` is 1–5, `minRating` is 0–5,
all price/distance values are non-negative, and `maxPrice >= minPrice`.
Restaurant `cuisine` is a case-insensitive contains search and `minRating` is
0–5. Unknown filter/enum/sort values are `400`, while an unknown `cityId` is
`404`.

List DTOs intentionally omit `imageUrl`; detail DTOs include it. Current seed
image values are null, so use a frontend placeholder for cards until real image
data and a thumbnail/list-image contract are added.

## Development and verification links

- Interactive endpoint reference: `http://localhost:8080/swagger-ui.html`
- OpenAPI JSON: `http://localhost:8080/v3/api-docs`
- Backend health: `http://localhost:8080/actuator/health`
- Browser application: `http://localhost:4200`

When the full Docker stack is used, `/api/**` from the Angular app proxies to
the Compose service `api`. Start it from the repository root with `make up`,
not from inside `backend/`.
