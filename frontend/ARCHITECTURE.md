# AtlasMatch — Frontend Architecture

This document describes **what the frontend is**, **how it is put together**, and **where each kind of code lives**. It is meant as a map for a reader opening the repository for the first time: read the overview, skim the directory tree, then jump to the section you need.

Related documents:

| File | Purpose |
| --- | --- |
| `MIGRATION_PLAN.md` | The redesign task list; the current source of truth for the new design work. |
| `MIGRATION_GUIDE.md` | Long-form guidance for the redesign (tokens, components, patterns). |
| `REDESIGN_SUMMARY.md` | Snapshot of what the redesign changed. |
| `RTL_ARABIC_TODO.md` | Outstanding Arabic/RTL work. |
| `designs/` | The canonical design references (screens and design-system docs). |

---

## 1. What the application is

**AtlasMatch** is a football-tournament companion web app for the 2030 World Cup hosted in Morocco. It is a single-page Angular application that helps a visitor:

- Browse **host cities**, their stadiums, attractions, fan zones, hotels, restaurants and transport.
- Follow the **match centre**: schedule, filters by city and date, match detail with lineups, goals, team history and a city guide for the venue.
- Plan **trips**: create a trip to a host city, build a day-by-day itinerary from matches, hotels, restaurants, places or free-text notes, then reorder, edit and delete items.
- Discover the wider **catalogue**: hotels, restaurants, places and transport, with filtering, sorting and pagination.
- Manage an **account**: profile and display name, profile photo upload, preferences (language, theme, text direction), security (change email/password, two-factor authentication) and account deletion.
- Access **admin**, **community** (placeholder), **legal** pages (terms, privacy) and system error pages.

It ships in three languages — **English, French and Arabic** — with full LTR/RTL switching, and in **light and dark** themes.

### Technology stack

| Area | Choice |
| --- | --- |
| Framework | Angular 21, **standalone components** (no NgModules), **signal-based** state. No `zone.js` dependency — the app is zoneless and relies on signals/events for change detection. |
| Language | TypeScript 5.9, `strict` mode, `strictTemplates`, `noPropertyAccessFromIndexSignature`. |
| Routing | `@angular/router`, eager route imports (no lazy loading), functional guards and resolvers. |
| HTTP | `HttpClient` with functional interceptors (Bearer token injection + 401 recovery). |
| UI primitives | Angular CDK (overlay, portal, a11y, bidi, layout) and Angular Material (mainly `MatIcon` / Material Icons). |
| Styling | SCSS + **Tailwind CSS v4** (PostCSS plugin), CSS custom properties for design tokens, hand-written `am-*` component primitives. |
| i18n | `@jsverse/transloco` with JSON files served from `public/i18n/`. |
| Other libs | `@stomp/stompjs` (WebSocket/STOMP, available but not wired into a feature yet), `qrcode-generator` (2FA setup), `rxjs` 7.8. |
| Testing | Angular's `@angular/build:unit-test` builder with **Vitest** and **jsdom**. |
| Tooling | Angular CLI 21, Prettier, npm. |

---

## 2. Top-level directory map

```
frontend/
├── angular.json              Angular CLI workspace/project configuration
├── package.json              scripts + dependencies
├── package-lock.json         npm lockfile
├── tsconfig.json             base TypeScript config + path aliases
├── tsconfig.app.json         app build config (excludes specs)
├── tsconfig.spec.json        test config (includes specs, vitest globals)
├── .postcssrc.json           registers @tailwindcss/postcss
├── .prettierrc               formatting rules (100 cols, single quotes)
├── .editorconfig             editor whitespace rules
├── proxy.conf.json           dev proxy: /api and /ws → localhost:8080
├── proxy.conf.docker.json    dev proxy used inside Docker
├── transloco.config.ts       Transloco CLI config (translation root, languages)
├── Dockerfile                node:22 dev image for `ng serve`
├── docker-compose.yml        frontend service with bind mount + named node_modules volume
├── start.sh                  `docker compose up --build`
├── run-auth-test.sh          ad-hoc auth test helper
├── designs/                  design references (screens, tokens, typography)
├── mock-api/                 Mockoon environment + documented auth error cases
├── public/                   static assets served at the site root
├── src/                      application source
└── dist/                     build output (generated)
```

### Configuration files explained

**`angular.json`** — one project named `frontend`, `sourceRoot: src`, prefix `app`, SCSS for component styles.

- Build builder: `@angular/build:application` with `src/main.ts` as the browser entry.
- Assets: everything in `public/` is copied to the site root; `src/app/features/legal/content` is copied to `/legal-content` so the legal HTML files can be fetched at runtime.
- Styles: only `src/styles.scss` is global.
- `production`: output hashing on, budgets of 500 kB warning / 1 MB error for the initial bundle, 4 kB / 8 kB for any component style.
- `development`: swaps `environment.ts` for `environment.development.ts`, disables optimization, enables source maps.
- Serve uses `proxy.conf.json`; test uses `@angular/build:unit-test`.

**`package.json`** — scripts: `start` (dev server with proxy), `build`, `watch`, `test`. No custom pre/post hooks.

**`tsconfig.json`** — strict compiler and template settings, `target: ES2022`, `module: preserve`, and the path alias **`@/* → src/app/*`**, which is used for nearly every cross-directory import.

**`tsconfig.app.json` / `tsconfig.spec.json`** — app config excludes `**/*.spec.ts`; spec config adds `vitest/globals` and includes `*.d.ts` and `*.spec.ts`.

**`proxy.conf.json`** — forwards `/api` to `http://localhost:8080` and `/ws` (WebSocket) to `ws://localhost:8080`, so the SPA talks to the backend on the same origin during development. `.docker` variant targets the host from inside the container.

**`transloco.config.ts`** — tells the Transloco tooling that translations live in `public/i18n/` for `en`, `fr`, `ar`.

### Docker

The `Dockerfile` builds a `node:22-bookworm-slim` image, installs dependencies with `npm ci` (with an npm cache mount), and exposes 4200. `docker-compose.yml` runs `ng serve --host 0.0.0.0 --poll 1000` with the source bind-mounted and `node_modules` kept in a named volume, on host networking. This is a development container, not a production image.

### `designs/` and `mock-api/`

`designs/design_system/` and `designs/auth_system/` hold the reference screens (PNG folders such as `s24_d_account_profile_desktop`) and markdown design specs (`atlasmatch_design_system.md`, light/dark token references, typography, component sheet, user journeys). These are reference material only — nothing here is compiled.

`mock-api/mockoon.json` is a Mockoon environment for backend responses; `mock-api/auth-error-cases.md` documents the auth contract and which cases the mock covers.

---

## 3. `public/` — static assets

Served at `/` by the dev server and copied verbatim into the build.

```
public/
├── favicon.ico
├── favicon.svg
├── i18n/                 translation files (en, fr, ar + dar)
└── assets/
    ├── avatars/          user/placeholder avatars
    ├── flags/            country flags (svg/) + codes.json
    ├── images/           hero shots, city photos, discovery imagery, zellige patterns
    ├── logo/             atlasmatch-lion.svg, atlas-lion.jpeg
    └── videos/           welcome-to-morocco.mp4
```

Paths are referenced absolutely (`/assets/logo/atlasmatch-lion.svg`), because `public/` maps to the site root. The legal HTML documents are **not** here — they live in `src/app/features/legal/content/` and are mounted at `/legal-content` by the build config.

`public/i18n/en.json`, `fr.json` and `ar.json` are the live translation bundles loaded over HTTP by `TranslocoHttpLoader`. `dar.json` is present but not part of `availableLangs`, so it is currently unused.

---

## 4. `src/` — application source

```
src/
├── main.ts                 bootstrapApplication(App, appConfig)
├── index.html              host page: fonts, Google Identity script, <app-root>
├── styles.scss             global stylesheet: tokens, Tailwind theme, type scale, primitives
├── environments/           environment.ts (prod) / environment.development.ts
└── app/
    ├── app.ts / app.html   root shell
    ├── app.config.ts       application providers
    ├── app.routes.ts       route table (URL → component)
    ├── app-routes.ts       route path constants + URL builders
    ├── app.models.ts       shared `Role` type
    ├── transloco-loader.ts HTTP loader for translation JSON
    ├── core/               cross-cutting infrastructure, no feature UI
    ├── shared/             reusable, feature-agnostic UI and helpers
    ├── features/           one folder per product area
    ├── errors/             standalone error pages
    └── testing/            test-only helpers
```

### Bootstrapping

`main.ts` calls `bootstrapApplication` with `appConfig` from `app.config.ts`. `appConfig` registers, in order:

1. `provideBrowserGlobalErrorListeners()`.
2. `provideRouter(routes)`.
3. `provideHttpClient(withInterceptors([authErrorInterceptor, authInterceptor]))` — the error/refresh interceptor is registered first so it wraps the token-adding interceptor.
4. `provideTransloco(...)` with `availableLangs: ['en','fr','ar']`, `defaultLang/fallbackLang: 'en'`, `reRenderOnLangChange: true`, and `TranslocoHttpLoader`.
5. `provideAppInitializer(...)` — reads the saved locale, calls `AuthService.init()` to start session resolution, and preloads the active translation file before the first render.

### Root shell (`App`)

`app.html` wraps everything in a `[dir]` container driven by `LanguageService.dir()`, renders `<app-navbar>`, `<app-splash>`, `<app-toast-container>`, `<router-outlet>` and `<app-footer>`. A hard-coded `down` flag on `App` renders a "shut down by authorities" screen instead of the app when set to `true` (a kill switch, currently `false`).

`index.html` loads Google Fonts (Roboto, Cairo, Inter, Space Grotesk, Red Hat Mono, Material Icons/Symbols) and the Google Identity Services script.

### Environments

| Key | Production | Development |
| --- | --- | --- |
| `production` | `true` | `false` |
| `apiUrl` | `/api` | `/api` |
| `wsUrl` | `/ws` | `/ws` |
| `googleClientId` | `''` (empty) | configured client ID |

Both use same-origin paths so the dev proxy and production reverse proxy can route them.

---

## 5. Routing

Two files with confusingly similar names:

- **`app.routes.ts`** — the actual `Routes` array.
- **`app-routes.ts`** — constants only: `ROUTE_PATTERNS` (relative patterns such as `'trips/:tripId'`) and `APP_ROUTES` (absolute URLs and builder functions such as `APP_ROUTES.tripDetail(id)`). Components import this instead of hard-coding strings.

Titles are translated lazily through a small helper: `translatedTitle('key')` returns a resolver that calls `TranslocoService.selectTranslate`.

| URL | Component | Guards / notes |
| --- | --- | --- |
| `/` | `Home` | public landing page |
| `/cities` | `Cities` | host-city grid |
| `/cities/:cityId` | `CityDetail` | city guide, venue info, nearby places |
| `/matches` | `Matches` | schedule, filters via query params |
| `/matches/:matchId` | `MatchDetail` | lineups, goals, venue and other matches |
| `/trips` | `Trips` | `authGuard` |
| `/trips/new` | `TripForm` | `authGuard` |
| `/trips/:tripId` | `TripDetail` | `authGuard` |
| `/trips/:tripId/edit` | `TripForm` | `authGuard`, `data.mode: 'edit'` |
| `/trips/:tripId/items/new` | `TripItemForm` | `authGuard` |
| `/explore/hotels` | `Catalog` | `data.category: 'hotels'` |
| `/explore/places` | `Catalog` | `data.category: 'places'` |
| `/explore/transport` | `Catalog` | `data.category: 'transport'` |
| `/explore/restaurants` | `Restaurants` | dedicated restaurant page |
| `/catalog` | `Catalog` | defaults to hotels; legacy route |
| `/restaurants` | redirect | → `/explore/restaurants` |
| `/community` | `Community` | placeholder |
| `/account` | redirect | → `/account/profile` |
| `/account/profile` | `Account` | `data.section: 'profile'`, `canDeactivate` |
| `/account/photo` | `Account` | `data.section: 'photo'` |
| `/account/preferences` | `Account` | `data.section: 'preferences'` |
| `/account/security` | `Account` | `data.section: 'security'` |
| `/account/delete` | `Account` | `data.section: 'delete'` |
| `/legal/terms` | `LegalDocument` | `data.legalDocument: 'terms'` |
| `/legal/privacy` | `LegalDocument` | `data.legalDocument: 'privacy'` |
| `/login` | `AuthLayout` → `Login` | nested route |
| `/register` | `AuthLayout` → `Register` | nested route |
| `/session-check` | `SessionCheck` | session-unverified recovery page |
| `/forbidden` | `Forbidden` | role failure target |
| `/admin` | `Admin` | `authGuard` + `roleGuard`, `data.roles: ['ADMIN']` |
| `**` | `NotFound` | wildcard |

The five account URLs share one `Account` component; the sidebar navigates with `routerLink`, and the component reads `route.data.section` into a signal to decide which panel to render. Switching sections is a real navigation, so the browser history and deep links work.

---

## 6. `core/` — infrastructure

`core/` contains everything that is not a feature screen: API access, authentication, routing glue, layout chrome, overlays and app-wide services.

```
core/
├── api/
│   ├── api.config.ts        BASE_URL, endpoint constants, public/auth endpoint predicates
│   └── client/api-client.service.ts
├── auth/
│   ├── auth.models.ts       User, tokens, 2FA, error envelope
│   ├── auth.service.ts      session state machine + auth API calls
│   ├── auth-retry.service.ts
│   └── auth-redirect.ts     (empty placeholder)
├── guards/                  auth.guard.ts, guest.guard.ts, role.guard.ts
├── interceptors/            auth.interceptor.ts (token + 401 recovery)
├── layout/                  navbar, footer, auth layout, splash, profile dropdown
├── overlay/                 CDK overlay abstraction (see its README)
├── services/                language, theme, navigation, notification, token storage
└── utils/url.utils.ts       returnUrl sanitisation, reason constants
```

### API layer

**`api.config.ts`** centralises the API surface:

- `BASE_URL = '/api/v1'`.
- `AUTH.*` (`/auth/register`, `/auth/login`, `/auth/google`, `/auth/2fa/setup|enable|disable|verify`, `/auth/logout`, `/auth/refresh`).
- `USERS.ME` (`/users/me`) and `USERS.AVATAR` (`/users/me/avatar`).
- Collection endpoints: `CITIES`, `MATCHES`, `HOTELS`, `RESTAURANTS`, `TRANSPORT`, `PLACES`, `TRIPS`, `COMMUNITY`, `CHAT`, `ADMIN`.
- Helpers: `isPublicEndpoint`, `isAuthEndpoint`, `isApiEndpoint`, `matchesApiRoute`, `joinPaths`. `PUBLIC` is an explicit allow-list of endpoints that never receive a token and are never refreshed on 401.

**`ApiClient`** is a thin typed wrapper over `HttpClient` (`get`, `post`, `patch`, `delete`) that:

- Prefixes nothing itself — callers pass a full path (usually `API_CONFIG.BASE_URL + API_CONFIG.X`).
- Serialises `QueryParams` with `URLSearchParams`, skipping `null`/`undefined`.
- Sends an **`Accept-Language`** header derived from `LanguageService.locale()` (`en-US`, `fr-FR`, `ar-MA`), so the backend can localise content.

### Authentication (`AuthService`)

The session is a small state machine: **`initializing` → `authenticated` | `unauthenticated` | `unverified`**.

- Tokens live in `localStorage` behind `TokenStorage` (access + refresh token; malformed entries behave as "no token").
- `currentUser` is a signal; `isAuthenticated` and `isAdmin` are computed from it.
- `init()` is called by the app initializer. If an access token exists it starts `startupLoad()` (`GET /users/me`); a 401 clears the session, any other failure moves to `unverified` (backend unreachable — "unknown", not "logged out"). A 5-second timer also falls back to `unverified`.
- `login()` / `googleLogin()` store tokens when the response is a token response; a 2FA challenge response is returned untouched so the UI can react.
- `refresh()` is single-flight (`shareReplay`), verifies the refresh token did not change underneath it, and stores the new pair.
- `ready$` waits for a non-`initializing` state; guards use it.
- User operations: `getUser`, `loadCurrentUser`, `patchUser`, `updateCurrentUser`, `deleteUser`, `uploadCurrentUserAvatar` (multipart), `removeCurrentUserAvatar`.
- `logout()` posts the refresh token, then clears local state regardless of the response.
- `TokenStorage.changes$` listens to the `storage` event, so logging out in one tab clears the session in the others.

**`AuthRetryService`** wraps "retry loading the user" with `retrying` / `retryFailed` signals for the session-check screen.

### Interceptors

`auth.interceptor.ts` exports two functional interceptors:

- **`authInterceptor`** — skips non-API and public endpoints; otherwise clones the request with `Authorization: Bearer <accessToken>` when one exists.
- **`authErrorInterceptor`** — handles 401s in a documented decision ladder:
  1. Ignore non-API URLs.
  2. Pass through anything that is not a 401.
  3. If another request already refreshed the token, replay with the new token.
  4. A 401 on `/auth/refresh` proves the session is dead → `clearSession('session-expired')`.
  5. A 401 on logout is passed through (AuthService owns local clearing).
  6. Public endpoints (including login with wrong credentials) pass the 401 to the form.
  7. Protected endpoint with no refresh token → pass through.
  8. Otherwise refresh once and replay; if the refresh fails, the caller receives the **original** 401.

### Guards

| Guard | Behaviour |
| --- | --- |
| `authGuard` | Waits for `auth.ready$`. Authenticated → `true`; unauthenticated → redirect to `/login` with `returnUrl` and `reason=AUTH_REQUIRED`; unverified → `/session-check` with the return URL. |
| `guestGuard` | Currently unused/commented out. If authenticated, redirects to the `returnUrl`; otherwise allows the route. |
| `roleGuard` | Reads `route.data.roles`; allows when the user has one of them, otherwise redirects to `/forbidden`. Used only by `/admin` together with `authGuard`. |

`NavigationService` is the companion to the guards: it builds `UrlTree`s (`to`, `toLogin`, `toSessionCheck`, `toReturnUrl`), performs imperative navigation (`goto`, `goHome`, `goToLogin`), reads the sanitised `returnUrl`, and removes one-time query params.

`url.utils.ts` defines `RETURN_URL_PARAM`, `REASON_PARAM`, the `REASONS` constants and `safeReturnUrl()`, which only accepts same-origin paths starting with a single `/` (rejecting `//evil.com`).

### App-wide services (`core/services/`)

| Service | Responsibility |
| --- | --- |
| `LanguageService` | The single source of truth for locale and direction. Holds `languages` (`en-US`, `fr-FR`, `ar-MA`), a `locale` signal persisted under `locale`, a `directionPreference` (`auto` / `ltr` / `rtl`) persisted separately, and a computed `dir`. Side effects set `<html lang>`, `<html dir>`, persist choices and load/activate the Transloco bundle. |
| `ThemeService` | `light` / `dark` preference signal persisted under `atlasmatch-theme`, applied as `data-theme` and a `.dark` class on `<html>`. Defaults to dark. |
| `NavigationService` | Route building, redirects, `returnUrl` handling (see above). |
| `NotificationService` | Signal-based toast queue with `success` / `error` / `info` / `warning`, auto-dismiss timers, and `dismiss(id)`. Rendered by `ToastContainer`. |
| `TokenStorage` | `localStorage` access-token pair, plus cross-tab `changes$`. |

### Layout (`core/layout/`)

| Piece | Role |
| --- | --- |
| `navbar/` | Sticky top bar: logo, primary links (Cities, Matches, Discover dropdown, Trips, Community), `LanguageSwitcher`, `ThemeToggle`, profile dropdown when authenticated, sign-in/sign-up otherwise, and a mobile menu. Uses CDK `BreakpointObserver` at 1024 px. |
| `navbar/components/profile-dropdown/` | Presentational dropdown showing the avatar, account/trips links and logout. |
| `footer/` | Explore, account and legal link columns, GitHub link, copyright year. |
| `auth-layout/` | Two-column login/register shell: form column + stadium image aside (hidden on mobile), wraps the routed page in `AuthGate`. |
| `auth-layout/splash/` | Full-screen splash while `authState === 'initializing'`. |
| `auth-layout/session-banner.ts` | Empty placeholder file. |

### Overlay system (`core/overlay/`)

A typed abstraction over the Angular CDK overlay, documented in `core/overlay/README.md`. It centralises positioning, dismissal, navigation cleanup and result passing.

- `overlay.types.ts` — contracts: `CloseReason` (`user`, `escape`, `programmatic`, `navigation`, `session`), `Trigger`, `OverlayProfile`, `OverlayContract`, injection tokens.
- `overlay-profiles.ts` — `modalProfile()`, `dropdownProfile(origin)`, `toastProfile()`.
- `overlay-host.ts` — `OverlayHost` maintains the open-overlay stack, creates overlay refs, injects `OVERLAY_HANDLE` / `OVERLAY_DATA`, attaches component or template portals, and closes overlays on `NavigationStart`.
- `overlay-handle.ts` — `OverlayHandle<R>` with `busy` signal, one-shot `close()`, and a `closed` observable carrying result + reason.
- `overlay-inject.ts` — typed `injectOverlayHandle()` / `injectOverlayData()` helpers.
- `directional-overlay.service.ts` — direction-aware positioning wrapper.

`Dropdown` and `Modal` in `shared/` consume this system.

---

## 7. `features/` — product areas

Every feature follows the same shape: **pages** (routed components), **components** (dumb/presentational pieces), optional **services** and **models**, and a flat top level for small features. Most pages use the same data pattern: a `computed` request descriptor → `toObservable` → `switchMap` to the API → `toSignal` with a `loading | success | error` discriminated union, plus a retry counter and skeleton counts. Query-param-driven filters keep list state shareable and back-button friendly.

```
features/
├── home/          landing page
├── auth/          login, register, Google sign-in, auth gate, session check
├── cities/        host-city list, city detail, city card, grid placeholder
├── matches/       match list, match detail, match card, models, service
├── catalog/       unified hotels/places/transport catalogue
├── restaurants/   restaurant directory
├── trips/         trip list/detail/forms + trips API + models + date helpers
├── account/       account shell + profile/security forms
├── admin/         admin console (shell)
├── community/     community hub (placeholder)
├── legal/         terms/privacy documents + metadata
└── explore/       orphaned legacy placeholder pages (not routed)
```

### `home/`

`Home` is a static, data-driven landing page (no API): hero image, host-city chips, featured city cards, matchday teasers, discovery cards (hotels, restaurants, places, transport) and an itinerary illustration. All copy comes from translation keys; image paths are constants.

### `auth/`

| Path | Purpose |
| --- | --- |
| `pages/login/` | Reactive email/password form, Google button, backend error mapping (`UNAUTHORIZED`, `VALIDATION_ERROR` field errors), `returnUrl` handling, "auth required" toast, redirect after success. |
| `pages/register/` | Display name, email, password, terms checkbox, Google sign-up, duplicate-email (`409 CONFLICT`) handling; on success navigates to login with the email prefilled via router state. |
| `pages/auth-gate.ts` | Wraps the auth pages: shows skeleton while initializing, `AlreadySignedIn` if already authenticated, otherwise the projected `<router-outlet>`. |
| `pages/already-signed-in.ts` | Inline component shown to signed-in users visiting login/register, with a continue button. |
| `pages/session-check/` | Recovery screen for the `unverified` auth state; uses `AuthRetryService` to retry `GET /users/me`, then continues to `returnUrl` or offers sign-in. |
| `components/google-auth-button/` | Renders the Google Identity button, re-renders on locale/width change, emits the ID token. |
| `components/google-auth-button/google-identity.service.ts` | Loads the Google GSI script, initialises it once, exposes `credentials$`. |

### `cities/`

- `cities.service.ts` — holds the **shared city list** as a signal (`cities`) with `loadState: loading | loaded | error` and a `reload()` trigger; refetches when the locale changes. Also exposes `getDetail`, `getPlaces`, `getHotels`, `getRestaurants`, `getTransport` for the city page.
- `city.model.ts` — `City`, `CityDetail`, `CityPlace`, `CityHotel`, `CityRestaurant`, `CityTransport`.
- `pages/cities/` — responsive card grid, skeleton placeholder, empty and error states.
- `pages/city-detail/` — loads the city plus matches, places, hotels, restaurants and transport in a `forkJoin`; builds a unified `CityLocation[]` for the map/list, filters by category (stadium, attraction, fan zone, event, station, transport, hotel, restaurant), and links each category to the filtered catalogue. Upcoming matches are filtered and limited to three.
- `components/city-card/`, `components/grid-placeholder/` — presentational card and skeleton grid.

### `matches/`

- `matches.service.ts` — `getPage(params)` and `getDetail(id)`.
- `models/` — `match.model.ts` (`Match`, `MatchDetails`, stages, statuses, goals, lineups, team detail) plus `team.model.ts` and `player.model.ts`.
- `pages/matches/` — city and date-range filters stored in query params, client-side validation of the range, pagination, skeletons, empty/error states, retry.
- `pages/match-detail/` — parallel state for the match, its venue city and other matches in the same city; 404 maps to a dedicated `notFound` state; sets the browser title from the translated team names; formats kickoff in `Africa/Casablanca`.
- `components/match-card/` — reusable match tile: teams, flags with fallback, stage, status badge, score or kickoff, optional location, link to detail.

### `catalog/`

A single `Catalog` component serves three routes through `data.category` (`hotels`, `places`, `transport`). It defines per-category endpoints, valid sort values, type/mode values and icons, keeps filters (`cityId`, `type`/`mode`, `sort`, `page`) in query params, and renders tabs that preserve the selected city. `/catalog` is kept as a legacy alias that defaults to hotels.

### `restaurants/`

A dedicated directory because it has more filters than the generic catalogue: free-text search (debounced 300 ms), city, cuisine, minimum rating and sort, all mirrored in query params, with pagination, skeletons and locale-aware number formatting.

### `trips/`

The richest feature.

| File | Role |
| --- | --- |
| `models/trip.model.ts` | `TripSummary`, `TripDetail` (grouped into `TripDay[]`), `TripItem`, `TripPayload`, `TripItemPayload`, `CatalogChoice`, `ITEM_TYPES`. |
| `trips-api.service.ts` | `list`, `get`, `create`, `update`, `delete`, `addItem`, `updateItem`, `deleteItem`, and `choices(type, cityId, page)` which queries the matching catalogue endpoint for pickable items. |
| `trip-dates.ts` | Locale-aware date/range formatting helpers. |
| `pages/trips/` | Paginated trip cards with date range, next match, hotel and item count; delete with confirmation dialog. |
| `pages/trip-detail/` | Day-by-day timeline; per-item move up/down, inline edit of date/time/note, remove; trip delete; 404 state. |
| `pages/trip-form/` | One component for create and edit (`/trips/new` vs `/trips/:tripId/edit`), with city select, date range validation, load/error/busy states. |
| `pages/trip-item-form/` | Adds an item to a trip: type (note/match/hotel/restaurant/place), date within the trip range, optional time, note, and a paginated picker of catalogue choices for the trip's city. |
| `trips.service.ts` | Empty legacy stub (`trips = []`), not used. |

### `account/`

`Account` is a shell routed at five URLs. It owns:

- The sidebar (`links` + `routerLinkActive`) and the section header derived from `route.data.section`.
- The summary card with avatar, name, email and "change photo" link.
- The profile form (display name), with server error mapping. `canDeactivate()` only blocks navigation while the 2FA panel has unsaved recovery codes; unsaved display-name edits are discarded when switching sections (a `beforeunload` listener covers the same recovery-code case).
- The photo block (file validation, preview, upload/remove, refresh of the current user).
- Preferences (language switcher, theme toggle, direction preference).
- Security and danger-zone entries that open CDK dialogs.

Child components in `account/components/` are the dialog forms:

| Component | Purpose |
| --- | --- |
| `change-email/` | Email + current password form. |
| `change-password/` | Current/new/confirm password with match validation. |
| `delete-account/` | Password confirmation for deletion. |
| `two-factor-settings/` | 2FA setup (QR code from `otpauthUri`), enable with code, disable, recovery codes. |
| `form-styles.scss` | Shared dialog form styling. |

These components are presentational in the sense that each owns its form, validation, translated error messages and state flags; the shell decides when to open them.

### `admin/`, `community/`, `legal/`

- `admin/pages/admin/` — an Admin **shell** only (title/layout); the console is not implemented.
- `community/pages/community/` — a placeholder with two empty fields.
- `legal/legal-document/` — loads `/legal-content/{terms-of-service|privacy-policy}/{lang}.html` as text and renders it, with loading/empty/error states and version metadata from `legal-document.metadata.ts`. The HTML sources live in `legal/content/{document}/{en,fr,ar}.html` and are copied into the build by `angular.json`.

### `explore/` (legacy, unused)

`explore/hotels`, `explore/places`, `explore/restaurants`, `explore/transport` and `explore-placeholder.html` are empty placeholder components from an earlier routing structure. Nothing imports or routes to them; the live routes use `Catalog` and `Restaurants` at `features/` top level. Safe to delete when someone owns the cleanup.

---

## 8. `shared/` — the reusable component library

`shared/` is feature-agnostic: no services or models that know about cities, matches or trips.

```
shared/
├── components/
│   ├── avatar/            initials/photo avatar with size + loading control
│   ├── badge/             status pill / filter chip (variant, size, icon, dot, interactive)
│   ├── confirm-dialogue/  CDK dialog with optional typed confirmation
│   ├── ctx-prompt/        small contextual title block
│   ├── dropdown/          overlay-anchored menu with keyboard navigation
│   ├── empty-message/     icon + title + description empty state
│   ├── error-message/     error block with optional inline mode and retry
│   ├── language-switcher/ EN/FR/AR segmented control
│   ├── modal/             CDK overlay modal with focus trap and Escape/backdrop close
│   ├── placeholder/       shimmering loading block
│   ├── select/            ControlValueAccessor select integrated with `am-field`
│   ├── text-field/        ControlValueAccessor input/textarea/checkbox with errors, hint, icons, password toggle
│   ├── theme-toggle/      light/dark icon button
│   └── toast/             renders `NotificationService` toasts
├── forms/form-error-messages.ts   validator → translation-key maps per form
├── models/                        PageResponse<T>, NavLink, Dismissible directive
└── validators/form.validators.ts  notBlank, notWhitespace, oneWord, validUrl, isHttps, getFormErrorMessage, readBackendError
```

Key behaviours worth knowing:

- **Form controls** (`TextFieldComponent`, `SelectComponent`) implement `ControlValueAccessor` and inject `NgControl` directly, so they work with `formControlName` without a wrapper directive. They generate IDs, wire `aria-describedby`, render translated validation messages, and share the `am-field__*` classes. `TextFieldComponent` supports `text`, `password` (with reveal), `textarea`/`rows`, leading/trailing Material Symbols, and a checkbox mode.
- **`Avatar`** falls back to initials (first letters of the first two words, `AM` when empty) and resets the failure flag whenever `src` changes.
- **`Badge`** renders either a static pill or an `aria-pressed` toggle button when `interactive` is true; its `am-badge` styles are colocated in `badge.scss` rather than global.
- **`Modal`** and **`Dropdown`** use CDK overlays; `Modal` uses `DirectionalOverlayService` and a bottom-sheet position under 640 px; `Dropdown` uses `OverlayHost.openTemplate()` and implements arrow/Home/End/Escape/Tab handling and focus return.
- **`ConfirmDialogue`** takes `DIALOG_DATA` (`prompt`, optional typed confirmation, button labels) and closes with `true` / `false`; it is the standard confirmation used for deletes.
- **`form-error-messages.ts`** centralises the validator→i18n mapping for login, register, account, change-email, change-password and delete-account forms; `translateFormErrorMessages()` resolves them for the active language and each form refreshes them on `langChanges$`.

---

## 9. Styling and the design system

Global CSS lives in one file, `src/styles.scss` (~980 lines), organised in numbered sections:

1. **Light theme tokens** — `--am-*` custom properties on `:root` / `[data-theme="light"]`: brand colours, primary/secondary, surface hierarchy, text, outlines, error, fonts, radii and motion duration. Brand palette: `#366B0B` primary, `#1EC21E` / `#C1272D` accents, `#F7F5EF` warm ivory background, `#040511` stadium midnight.
2. **Dark theme tokens** — the same names under `:root.dark` / `[data-theme="dark"]`, with the midnight background and light text. Because components reference tokens, they do not need theme-specific rules.
3. **Arabic RTL overrides** — swaps display/body fonts to Cairo under `[lang="ar"]` / `[dir="rtl"]`.
4. **Tailwind v4 `@theme inline`** — maps every `--am-*` token to Tailwind utilities (`bg-surface`, `text-on-surface`, `border-outline-variant`, `text-primary`, …), so templates use semantic classes instead of raw hex values.
5. **Angular Material M3 theme and system-token mapping** — keeps Material components and CDK overlays visually aligned.
6. **Base styles, type scale and RTL rules.**
7. **Typography utilities** — `am-display-lg`, `am-headline-lg`, `am-headline-sm`, `am-title-md`, `am-body-lg|md|sm`, `am-label-lg|md|sm`, `am-mono-sm`, `am-wordmark`.
8. **Shared component primitives** — `am-btn` (`primary`, `secondary`, `ghost`, `danger`, sizes, block, busy/disabled), `am-field` (label, control, input, textarea, select, icons, hint, error, RTL padding), `am-check` / `am-radio` / `am-switch`, `am-form-alert-error`, touch targets.

Conventions in migrated UI:

- Use Tailwind semantic colour utilities bound to tokens (`bg-surface-container-lowest`, `text-on-surface-variant`, `border-outline-variant`) — never hard-coded `--atlas-*` variables.
- Use `am-*` classes for typography and controls; component SCSS is for layout or genuinely local styling.
- Light/dark is driven by tokens, not by `dark:` variants everywhere; `dark:` remains available.
- RTL is handled with logical properties, `dir` selectors and Tailwind logical utilities rather than duplicated left/right rules.

The canonical visual reference is `designs/design_system/atlasmatch_design_system.md` plus the light/dark token references and screen folders. `designs/auth_system/` covers the login/register screens.

---

## 10. Internationalisation and RTL

- **Transloco** loads `public/i18n/{lang}.json` over HTTP via `TranslocoHttpLoader`; the active file is preloaded in `provideAppInitializer`.
- Supported locales are `en`, `fr`, `ar`; fallback is `en`; `reRenderOnLangChange` is enabled.
- Templates use `*transloco="let t"` and `t('key')`; pipes are used in a few standalone components.
- `LanguageService` owns the locale signal, persists it, sets `<html lang>`/`<html dir>`, and exposes `dir` (respecting an explicit `ltr`/`rtl` preference or `auto`).
- Arabic uses the Cairo font through the `[lang="ar"]` token overrides; layouts rely on `Dir`/`dir` and logical CSS so the whole shell mirrors.
- Route titles are translated lazily with `selectTranslate`, and forms re-resolve validation messages on language change.

When adding copy: add the key to **all three** of `en.json`, `fr.json`, `ar.json`. Note that `ar.json` is missing some older subtrees and `fr.json` has a duplicate `matchDetailPage` key — edit carefully rather than regenerating the files.

---

## 11. Error pages (`errors/`)

Standalone pages outside `features/`:

- `not-found/` — wildcard `**` route.
- `forbidden/` — target of `roleGuard` when the user lacks the required role.

Both are simple, translated presentational pages on the new design system.

---

## 12. Testing

- **21 spec files** colocated with their subjects (`*.spec.ts`).
- Runner: Angular's `@angular/build:unit-test` builder using **Vitest** with **jsdom** (configured through `tsconfig.spec.json`; there is no separate `vitest.config.ts`).
- Run one file: `npx ng test --watch=false --include=src/app/features/trips/pages/trips/trips.spec.ts`.
- Most component specs are **render-based** (create the component, assert on the DOM) rather than shallow unit tests; service specs use `HttpTestingController`.
- `src/app/testing/transloco-testing.ts` provides `translocoTesting()`, a `TranslocoTestingModule` preloaded with `public/i18n/en.json`. Use it (with the correct relative import depth) plus `provideRouter([])` for components that use `routerLink`.
- `Account` is instantiated directly in its spec and therefore needs an `ActivatedRoute` provider with `data: of({ section: 'profile' })`.

---

## 13. Conventions and how to add a feature

1. Create `features/<name>/` with `pages/`, `components/`, optional `<name>.service.ts` and `models/`.
2. Add the path to `ROUTE_PATTERNS` and the URL to `APP_ROUTES` in `app-routes.ts`; add the route to `app.routes.ts` with a translated title and any guards.
3. Use `ApiClient` (not raw `HttpClient`) for API reads/writes so the language header and base conventions are consistent; keep endpoint constants in `api.config.ts` when they are shared.
4. Model async state as a discriminated union (`loading | success | error`, plus `notFound` when relevant), expose signals via `toSignal`, and provide `retry`.
5. Reuse `shared/components` (`EmptyMessage`, `ErrorMessage`, `Placeholder`, `Badge`, `TextFieldComponent`, `SelectComponent`, `Modal`, `ConfirmDialogue`) before writing new UI.
6. Style with token-backed Tailwind utilities and `am-*` primitives; add global primitives only when the pattern is genuinely shared.
7. Add translation keys to en/fr/ar and keep AR/RTL in mind.
8. Add a colocated spec when the logic is non-trivial.

---

## 14. Known rough edges

These are real structural issues in the current tree, listed so the next reader is not surprised:

- **Account routes are effectively unguarded.** `canActivate: [authGuard].filter(a => !a)` filters the array to `[]`, so `/account/*` does not run `authGuard`. The intent was presumably `canActivate: [authGuard]`.
- **Dead/placeholder files:** `features/explore/**`, `features/trips/trips.service.ts`, `core/auth/auth-redirect.ts`, `core/layout/auth-layout/session-banner.ts`, `shared/components/dropdown/dropdown-container.ts`.
- **Two similar routing files:** `app.routes.ts` (routes) vs `app-routes.ts` (constants). Keep the distinction in mind when editing.
- **No lazy loading:** every route component is imported eagerly, which keeps the initial bundle large.
- **Account section switches discard unsaved display-name edits**; `canDeactivate` is scoped to the 2FA recovery-code case only.
- **Google client ID** is read from `environment.development` directly in `google-identity.service.ts`, so Google sign-in does not follow the production environment file.
- **`public/i18n/dar.json` is unused**, and `en`/`fr`/`ar` are not fully in sync.
- **My Trips / admin / community** are partial: trips are complete, while admin and community are placeholders.
- **Visual verification** of dark mode, RTL order and responsive breakpoints requires a browser; it is not covered by the current specs.
