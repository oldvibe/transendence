*This project has been created as part of the 42 curriculum by yanait-e, mouahman, elel-m-b, oessmiri, yjaafar.*

# AtlasMatch — World Cup 2030 Travel & Community Platform

## Description

AtlasMatch is a full-stack web application for fans travelling to Morocco for the
**FIFA World Cup 2030**:

> **Choose a match or city → discover the city → plan your trip → connect with other fans.**

Key features:

- Browse the 6 host cities, 12 sample matches (FIFA has not published the 2030 schedule) and,
  per city, real hotels, restaurants, transport options and places, each with a Google Maps link.
- Build a personal trip itinerary of up to one week, day by day, mixing free notes and catalog items.
- Discuss with other fans in community channels, chat live in the global chat, add friends and see who is online.
- Accounts with email/password or Google sign-in, optional two-factor authentication,
  account settings (change email/password, delete account).
- Admin panel: user management, roles, account status and content moderation.
- Full interface in **English, French and Arabic** (with right-to-left layout for Arabic),
  light and dark themes.

---

## Team information

| Member | Login | Role | Responsibilities |
|---|---|---|---|
| Mohamed Ouahmane | `mouahman` | Tech Lead, Developer | Frontend foundation: layout, navbar/footer, shared component library, auth pages, account settings, cities & matches pages |
| Yasyn Nait Edderhm | `yanait-e` | Product Owner (PO), Developer | Backend catalog (cities, matches, hotels, restaurants, transport, places), trips, community, catalog/trips frontend integration |
| El Hassane El M'barki | `elel-m-b` | Project Manager (PM), Developer | Infrastructure: Docker Compose, Makefile, CI, database setup, HTTPS (Caddy), WebSocket chat backend, friends API |
| Ossama Essmiri | `oessmiri` | Developer | Backend auth & users: registration/login, sessions, Google sign-in, 2FA, account management, admin & moderation API |
| Yahya Jaafar (N0ViP) | `yjaafar` | Developer | Frontend: admin panel, community (live chat, friends, profiles, presence), trips pages, 3D globe |

---

## Project management

- **Tasks:** tracked with **GitHub Issues**.
- **Communication:** **Discord**.
- **Meetings:** the team met once a week.
- **Split of the work:** each member owns one area (catalog, authentication, infrastructure,
  frontend foundation, frontend features), described in [`docs/team/`](docs/team/00-conventions.md).
- **Branches:** work happens on separate branches (`backend_auth`, `websocket`,
  `frontend-main`, …) that are brought together in `dev`, many of them through pull requests.
- **Commits:** most follow Conventional Commits (`feat(auth): …`, `fix: …`).
- **Automatic checks:** GitHub Actions builds the project, runs the tests and starts the full
  stack on each code push and pull request.

---

## Technical stack

| Layer | Technology | Why we chose it |
|---|---|---|
| Frontend | **Angular 21** (standalone components, signals), TypeScript | Full framework with routing, forms, HTTP client and DI built in, which suits a large app split across several developers. |
| Styling | **Tailwind CSS 4** + our own component library (`frontend/src/app/shared/components`) | Utility classes keep the styling consistent and responsive without separate CSS files per page. |
| i18n | **Transloco** (en / fr / ar) | Runtime language switching, lazy-loaded translation files, RTL support. |
| Backend | **Java 17, Spring Boot 4** (Web, Security, Data JPA, Validation, WebSocket/STOMP) | Mature, strongly typed, with built-in security (password hashing, CSRF, sessions). |
| Auth | **Server-side sessions** (HTTP-only cookie) + CSRF token, **BCrypt** password hashing, Google Identity Services, TOTP 2FA | Sessions can be revoked instantly (logout, disabled account), unlike stateless JWTs. |
| Database | **PostgreSQL 17** with **Flyway** migrations | Relational data with many foreign keys (cities → hotels/matches/…, users → trips/messages). Flyway versions the schema so every machine gets the same database. |
| ORM | **Hibernate / Spring Data JPA** (`ddl-auto: validate`) | Type-safe repositories and query specifications for filtering and pagination. |
| DevOps | **Docker Compose + Make** | The whole stack starts with one command (`make`). |
| HTTPS | **Caddy 2** reverse proxy | Automatic TLS (`tls internal`) in front of the API, WebSocket and frontend, with almost no configuration. |

---

## Database schema


### Global Database ER Diagram

```mermaid
erDiagram
    roles {
        uuid id PK
        varchar name UK
    }

    users {
        uuid id PK
        varchar email UK
        varchar password_hash
        varchar display_name
        varchar image
        boolean is_anonymous
        boolean is_enabled
        varchar google_id UK
        boolean two_factor_enabled
        text two_factor_secret
        integer two_factor_failed_attempts
        timestamptz two_factor_locked_until
        timestamptz created_at
        timestamptz updated_at
    }

    user_roles {
        uuid user_id PK, FK
        uuid role_id PK, FK
    }

    user_2fa_recovery_codes {
        uuid id PK
        uuid user_id FK
        varchar code_hash
    }

    terms_acceptances {
        uuid id PK
        uuid user_id FK
        varchar terms_version
        timestamptz accepted_at
        varchar ip_address
    }

    uploaded_images {
        uuid id PK
        varchar content_type
        bytea content
        varchar owner_type
        uuid owner_id
        uuid user_id FK
        timestamptz created_at
    }

    friends {
        uuid id PK
        uuid requester_id FK
        uuid addressee_id FK
        text status
        timestamptz created_at
        timestamptz updated_at
    }

    cities {
        uuid id PK
        varchar name
        varchar slug UK
        varchar stadium_name
        integer stadium_capacity
        numeric lat
        numeric lon
        numeric stadium_lat
        numeric stadium_lon
        text stadium_status
        text description
        varchar image_url
        timestamptz created_at
        timestamptz updated_at
    }

    teams {
        uuid id PK
        varchar name
        varchar official_name
        varchar nickname
        varchar manager
        varchar country_code UK
        timestamptz created_at
        timestamptz updated_at
    }

    matches {
        uuid id PK
        uuid city_id FK
        varchar match_code UK
        varchar home_team
        varchar away_team
        uuid home_team_id FK
        uuid away_team_id FK
        timestamptz kickoff_at
        text stage
        varchar group_code
        text status
        integer home_score
        integer away_score
        boolean demo
        timestamptz created_at
        timestamptz updated_at
    }

    players {
        uuid id PK
        uuid team_id FK
        varchar name
        integer jersey_number
        text position
        integer goals
        integer assists
        integer yellow_cards
        integer red_cards
        integer starts
        integer minutes_played
        timestamptz created_at
        timestamptz updated_at
    }

    match_goals {
        uuid id PK
        uuid match_id FK
        uuid scorer_id FK
        uuid scoring_team_id FK
        uuid assist_id FK
        integer minute
        integer added_time
        text type
        timestamptz created_at
        timestamptz updated_at
    }

    match_lineups {
        uuid id PK
        uuid match_id FK
        uuid team_id FK
        uuid captain_id FK
        timestamptz created_at
        timestamptz updated_at
    }

    match_lineup_players {
        uuid lineup_id PK, FK
        uuid player_id PK, FK
    }

    hotels {
        uuid id PK
        uuid city_id FK
        varchar name
        text description
        varchar image_url
        numeric latitude
        numeric longitude
        text type
        integer stars
        numeric price_per_night
        numeric rating_avg
        numeric distance_km
        numeric distance_to_transport_km
        integer rating_count
        varchar address
        boolean listed
        timestamptz created_at
        timestamptz updated_at
    }

    restaurants {
        uuid id PK
        uuid city_id FK
        varchar name
        text description
        varchar image_url
        numeric latitude
        numeric longitude
        text cuisine
        text price_level
        numeric rating_avg
        numeric distance_km
        integer rating_count
        varchar address
        boolean listed
        timestamptz created_at
        timestamptz updated_at
    }

    transport {
        uuid id PK
        uuid city_id FK
        varchar name
        text description
        varchar image_url
        numeric latitude
        numeric longitude
        text mode
        varchar line_name
        varchar from_area
        varchar to_area
        numeric price
        integer duration_min
        boolean listed
        timestamptz created_at
        timestamptz updated_at
    }

    places {
        uuid id PK
        uuid city_id FK
        varchar name
        text description
        varchar image_url
        numeric latitude
        numeric longitude
        text type
        varchar address
        timestamptz starts_at
        timestamptz ends_at
        boolean listed
        timestamptz created_at
        timestamptz updated_at
    }

    catalog_translations {
        uuid id PK
        text resource_type
        uuid resource_id
        varchar language
        text name
        text description
        text stadium_name
        text cuisine
        text line_name
        text from_area
        text to_area
        text official_name
        timestamptz created_at
        timestamptz updated_at
    }

    trips {
        uuid id PK
        uuid owner_id FK
        uuid city_id FK
        varchar title
        date start_date
        date end_date
        timestamptz deleted_at
        timestamptz created_at
        timestamptz updated_at
    }

    trip_items {
        uuid id PK
        uuid trip_id FK
        text item_type
        uuid ref_id
        date item_date
        time item_time
        integer position
        text note
        timestamptz created_at
        timestamptz updated_at
    }

    community_channels {
        uuid id PK
        varchar name
        varchar description
        uuid city_id FK
        uuid created_by FK
        timestamptz created_at
        timestamptz updated_at
    }

    community_members {
        uuid channel_id PK, FK
        uuid user_id PK, FK
        timestamptz created_at
    }

    discussions {
        uuid id PK
        uuid channel_id FK
        uuid author_id FK
        varchar title
        text body
        timestamptz deleted_at
        timestamptz created_at
        timestamptz updated_at
    }

    discussion_replies {
        uuid id PK
        uuid discussion_id FK
        uuid author_id FK
        text body
        timestamptz deleted_at
        timestamptz created_at
        timestamptz updated_at
    }

    conversations {
        uuid id PK
        text type
        varchar title
        timestamptz created_at
        timestamptz updated_at
    }

    chat_messages {
        uuid id PK
        uuid conversation_id FK
        uuid sender_id FK
        text content
        timestamptz deleted_at
        timestamptz created_at
        timestamptz updated_at
    }

    roles ||--o{ user_roles : "assigned to"
    users ||--o{ user_roles : "has"
    users ||--o{ user_2fa_recovery_codes : "owns"
    users ||--o{ terms_acceptances : "accepts"
    users ||--o{ uploaded_images : "uploads"
    users ||--o{ friends : "requester"
    users ||--o{ friends : "addressee"

    cities ||--o{ matches : "hosts"
    teams ||--o{ matches : "home team"
    teams ||--o{ matches : "away team"
    teams ||--o{ players : "has"
    matches ||--o{ match_goals : "has"
    players ||--o{ match_goals : "scorer"
    players ||--o{ match_goals : "assist"
    teams ||--o{ match_goals : "scoring team"
    matches ||--o{ match_lineups : "has"
    teams ||--o{ match_lineups : "fields"
    players ||--o{ match_lineups : "captain"
    match_lineups ||--o{ match_lineup_players : "contains"
    players ||--o{ match_lineup_players : "plays in"

    cities ||--o{ hotels : "has"
    cities ||--o{ restaurants : "has"
    cities ||--o{ transport : "has"
    cities ||--o{ places : "has"
    cities ||--o{ trips : "destination"
    cities ||--o{ community_channels : "scopes"

    users ||--o{ trips : "owns"
    trips ||--o{ trip_items : "contains"

    users ||--o{ community_channels : "creates"
    community_channels ||--o{ community_members : "has"
    users ||--o{ community_members : "joins"
    community_channels ||--o{ discussions : "has"
    users ||--o{ discussions : "authors"
    discussions ||--o{ discussion_replies : "has"
    users ||--o{ discussion_replies : "authors"

    conversations ||--o{ chat_messages : "has"
    users ||--o{ chat_messages : "sends"
```

## Features list

| Feature | Description | Implemented by |
|---|---|---|
| Registration / login | Email + password, validated on frontend and backend, BCrypt hashing, session cookie + CSRF | Ossama (backend), Mohamed (frontend) |
| Google sign-in | Google Identity Services ID token verified by the backend | Ossama (backend), Mohamed (frontend) |
| Two-factor authentication | TOTP setup with QR code, recovery codes, lockout after failed attempts | Ossama (backend), Mohamed (frontend) |
| Account settings | Change email (password required), change password, delete account | Ossama (backend), Mohamed (frontend) |
| Cities | List and detail pages with photo galleries | Yasyn (backend), Mohamed / Yasyn (frontend) |
| Matches | Schedule, match details, line-ups, goals | Yasyn (backend), Mohamed / Yasyn (frontend) |
| Hotels, restaurants, transport, places | Per-city catalog with filters, sorting and pagination, and a name search for restaurants | Yasyn (backend), Yasyn / Mohamed (frontend) |
| Trip planner | Create trips, add notes or catalog items per day, reorder and move items between days | Yasyn (backend), Yahya / Yasyn (frontend) |
| Community | City channels, discussions and replies, next to the live chat and friends | El Hassane (chat, friends), Yasyn (channels, discussions) |
| Admin panel | Users, roles, enable/disable accounts, content moderation | Ossama (backend), Yahya (frontend) |
| Image upload | Profile photo (JPEG or PNG, 5 MiB), checked on both sides, replaced or removed by its owner | Yasyn (backend), Mohamed (frontend) |
| Live chat & presence | WebSocket/STOMP global chat with saved history, reconnection and online status | El Hassane (backend), Yahya (frontend) |
| Friends & profiles | Send, accept or reject requests, remove friends, view profiles | El Hassane (backend), Yahya (frontend) |
| i18n & RTL | English, French, Arabic; RTL layout for Arabic; localized API content | Mohamed (frontend), Yasyn (backend catalog) |
| 3D globe | Interactive globe of the 48 nations on the home page, with search and filters | Yahya, Yasyn (translations) |
| Themes | Light / dark mode | Mohamed |
| Legal pages | Privacy Policy and Terms of Service in three languages, linked from the footer | Mohamed (page), Yasyn (text) |
| Infrastructure | Docker Compose, Makefile, CI, Flyway, HTTPS with Caddy | El Hassane |

---

## Modules

> Names and points follow the module list of the subject. Only modules that work in the demo count.

| # | Module | Type | Pts | Justification | Members | Status |
|---|---|---|---|---|---|---|
| 1 | Use a framework for both frontend and backend | Major | 2 | Angular 21 + Spring Boot 4 | All | ✅ Verified |
| 2 | Real-time features (WebSockets) | Major | 2 | STOMP global chat and presence, broadcast to every client, automatic reconnection | El Hassane, Yahya | ✅ Verified |
| 3 | User interaction (chat, profile, friends) | Major | 2 | Global chat, profile view, friend requests and friends list | El Hassane, Yahya | ✅ Verified |
| 4 | Standard user management | Major | 2 | Editable profile, avatar with a default, friends with online status, profile page | Ossama, Mohamed, Yahya | ✅ Verified |
| 5 | Advanced permissions system | Major | 2 | USER / ADMIN roles, admin panel (view, change role, disable, delete), moderation | Ossama, Yahya | ✅ Verified |
| 6 | Use an ORM | Minor | 1 | Hibernate / Spring Data JPA, Flyway-managed schema | Yasyn, Ossama | ✅ Verified |
| 7 | Support for multiple languages | Minor | 1 | Full en / fr / ar translations, language switcher, translated catalog | Mohamed, Yasyn | ✅ Verified |
| 8 | Right-to-left language support | Minor | 1 | Arabic mirrors the whole layout | Mohamed | ✅ Verified |
| 9 | Advanced search (filters, sorting, pagination) | Minor | 1 | Catalog pages backed by JPA Specifications; the URL keeps the search | Yasyn | ✅ Verified |
| 10 | Two-factor authentication | Minor | 1 | TOTP, recovery codes, lockout | Ossama, Mohamed | ✅ Verified (needs `APP_2FA_ENCRYPTION_KEY`) |
| 11 | Custom design system | Minor | 1 | 12 reusable components in use from `shared/components`, color tokens, typography, icons | Mohamed | ✅ Present; prepare the demo |
| 12 | Remote authentication (OAuth 2.0) | Minor | 1 | Google sign-in | Ossama, Mohamed | ✅ Verified (needs `GOOGLE_CLIENT_ID`) |
| 13 | Custom module: trip planner | Major | 2 | Day-by-day itinerary built from the catalog; see [Custom module](#custom-module-trip-planner) | Yasyn, Yahya | ✅ Verified |
| 14 | Support for additional browsers | Minor | 1 | Firefox and Safari, next to Chrome; see [Browser support](#browser-support) | All | ⏳ Firefox verified, Safari not tested yet |

**Point calculation**

| | Points |
|---|---|
| Verified (1–10 and 12) | 16 |
| Design system (11) | +1 → 17 |
| Custom module, trip planner (13) | +2 → 19 |
| Additional browsers (14) | +1 → 20, only after the Safari test |
| **Required to pass** | **14** |

"Verified" means tested in Chrome on 2026-12-15 or 2026-12-16; the evaluator decides which modules count.
File upload is not claimed: the subject asks for several file types and upload progress,
and the app only accepts profile photos.

### Custom module: trip planner

A signed-in fan creates a trip for one host city, for up to 7 days after its start date. Each day
holds matches, hotels, restaurants, places and personal notes, with an optional time. Items can be
reordered, moved to another day, edited or removed.

**Why we chose it.** The cities, matches and catalog pages only show information. The trip planner
is where a fan uses that information, so it is the center of the project: match → city → trip.

**Technical challenges**

| Challenge | Our solution |
|---|---|
| Two requests change the same trip at the same time | Every write locks the trip row (`SELECT … FOR UPDATE`), so two items never get the same position |
| The items of a day must stay ordered without holes | Positions are renumbered after each move or removal; a new position is computed before the date changes |
| One itinerary holds five kinds of items | An item stores its type and the id of the row; a check in the database and one in the service refuse a wrong link, and an item from another city is refused |
| Trips are private | Every query also filters by owner, so another user's trip answers 404 and does not reveal that it exists |
| Dates have rules | No start in the past (Morocco time), an end at most 7 days after the start, and new dates must still contain every saved item; checked in the form and again on the server |
| Data that changes later | An item whose catalog row was hidden or deleted does not break the trip page |
| Three languages | Saved items show the current French or Arabic name, with English when there is no translation |

**Value for the project.** It connects the matches, the cities and the whole catalog for one user,
and it gives a reason to create an account and come back.

**Why a Major module.** It is a complete feature and not one page: two tables, eight
endpoints, four pages in three languages with right-to-left support, concurrency control, access
control and business rules. Its automated tests run on a real PostgreSQL database and include
simultaneous requests.

**Demo:** create a trip, add a match, a hotel and a note, reorder them, move one to another day,
switch to Arabic, then open the trip's address with another account (not found).

### Browser support

| Browser | Version | Tested on | Result |
|---|---|---|---|
| Google Chrome | Latest stable | 2026-12-16 | ✅ |
| Mozilla Firefox | 161 | 2026-12-16 | ✅ |
| Safari | — | — | ⏳ Not tested yet |

The Firefox test covered registration, sign-in and sign-out, all main pages, the restaurant search,
the live chat, channels, discussions and replies, a complete trip, the profile photo, the three
languages with the right-to-left layout, the theme, and 375, 768 and 1280 px screens. The console had
no error or warning from the app. Google sign-in, two-factor authentication, friend requests between two
accounts and the admin panel were not part of it.

Known differences:

- Date, time and list fields use each browser's own picker, so they look different.
- Scrollbars are styled with the options that each browser supports.
- The local HTTPS certificate must be accepted once in each browser.

---

## Individual contributions

- **Mohamed Ouahmane (mouahman):**
  - **Built:** the frontend foundation: routing, layout, navbar and footer, color palette,
    themes and the shared component library. Also the registration, login, Google sign-in and
    two-factor pages, the account settings, the city and match pages, and the language and
    right-to-left support.
  - **Challenge, sessions:** the frontend first stored login tokens in the browser. It was
    moved to server sessions, with interceptors and guards that react when a session ends.
  - **Challenge, languages:** city data stayed in the old language after a language change.
    The pages now load it again when the language changes.
  - **Challenge, dropdowns and dialogs:** the custom backdrop did not size correctly on medium
    screens. They now use the Angular CDK overlay, which handles position, scroll and dismissal.
- **Yasyn Nait Edderhm (yanait-e):**
  - **Built:** the backend catalog (cities, matches, hotels, restaurants,
    transport, places): its database schema, demo data, filters, sorting, pagination and
    English / French / Arabic content. Also the trip planner and the community channels and
    discussions (API and first frontend integration), profile photo upload, and the tests of
    these modules on a real PostgreSQL database (Testcontainers).
  - **Challenge, search:** `%` and `_` typed by a user acted as SQL wildcards, and a French or
    Arabic name was not found. The search now escapes these characters and looks in both the
    original and the translated name.
  - **Challenge, trip order:** moving an item to another day could leave a gap in the order of
    the items. The new position is now computed before the date changes, so each day stays
    numbered without holes.
  - **Challenge, merging branches:** several branches added Flyway migrations with the same
    version number. They were renumbered into one sequence, and a test runs all of them on an
    empty database.
- **El Hassane El M'barki (elel-m-b):**
  - **Built:** the backend Global Chat using Spring WebSocket and STOMP, allowing authenticated users to exchange real-time messages. Implemented message persistence in PostgreSQL, real-time message broadcasting, and a REST API for retrieving chat history. Also contributed to the Friend System for managing friendships between users.
  - **Challenge, WebSocket authentication:** WebSocket connections needed to use the application's session-based authentication. The existing HTTP session is used to identify and authenticate users during the STOMP connection.
  - **Challenge, message persistence:** messages needed to remain available after users disconnect. Messages are stored in PostgreSQL and can be retrieved later through the chat history REST API.
  - **Challenge, friend management:** prevent invalid friendship operations and unauthorized access. The authenticated user's identity is obtained from the security context rather than trusting a user ID provided by the client.
- **Ossama Essmiri (oessmiri):**
  - **Built:** backend authentication with Google sign-in, optional TOTP two-factor
    authentication (including recovery codes), and `USER` / `ADMIN` permissions for
    protected features and admin user management.
  - **Demo:** sign in with Google, enable 2FA and complete the login challenge, then
    compare access as a regular user and an admin.
  - **Challenge:** keep accounts with 2FA protected during login; a session-bound
    challenge prevents access to protected routes until the user verifies a code.
- **Yahya Jaafar (yjaafar):**
  - **Built:** the admin panel (user list, search, roles, status and deletion) in three
    languages, the live global chat, the friends and presence panels, the 3D globe of the home
    page, and lazy loading of the pages.
  - **Challenge:** being new to web development, the main challenge was finding enough time to
    learn web fundamentals, Angular, and deep in Docker while working under heavy pressure to
    deliver and integrate these features.

---

## Instructions

### Prerequisites

- **Docker Engine + Compose v2** (or Docker Desktop)
- **GNU Make**
- **Git**

Java, Maven, Node.js and PostgreSQL are **not** needed on the host: everything runs in containers.

### Run

```bash
git clone <repo-url> atlasmatch
cd atlasmatch
cp .env.example .env   # optional: `make` creates the missing secrets
make
```

Then open **https://localhost:4200**.

`make` builds and starts PostgreSQL, the backend (Flyway applies all migrations and seeds
the catalog data), the frontend, and **Caddy**, the HTTPS reverse proxy. The backend and
frontend need up to a minute after `make` returns. Browsers only reach the app through
Caddy, so pages, `/api` and the WebSocket `/ws` are encrypted. PostgreSQL is also published
on the host for database tools; the backend and frontend are not.

Caddy signs its certificate with its own local CA (`tls internal`), so the browser
shows a warning on the first visit: accept it once to continue.

To access the app from another device on the same network, set `ATLAS_LAN_HOST`
in `.env` to the server's LAN IP address, then run `make up`. Open
`https://<LAN-IP>:4200` on the other device (use your configured `HTTPS_PORT`
if different). The device must be able to reach the host on that port and must
trust Caddy's local CA or accept its certificate warning. This is a local-network
address; it does not make the app available on the public internet. Google sign-in
may require a separately configured authorized origin.

### Configuration (`.env`)

`.env` is git-ignored; `.env.example` is the template.

| Variable | Default | Purpose |
|---|---|---|
| `POSTGRES_DB` / `POSTGRES_USER` | `atlas` | Database name and user (also used by the backend) |
| `POSTGRES_PASSWORD` | *(created by `make`)* | Database password. Each `make` gives it to the database user, so it can be changed here |
| `HTTPS_PORT` | `4200` | Host port of the app (HTTPS, through Caddy) |
| `ATLAS_LAN_HOST` | `127.0.0.1` | Server LAN IP for access from another device on the same network |
| `HTTP_PORT` | `8081` | Host HTTP port; only redirects to HTTPS |
| `POSTGRES_PORT` | `5431` | Port of PostgreSQL on this machine only (for psql / DBeaver) |
| `SPRING_PROFILES_ACTIVE` | `dev` | Spring profile |
| `SESSION_COOKIE_SECURE` / `SESSION_COOKIE_SAME_SITE` / `SESSION_TIMEOUT` | `true` / `lax` / `30m` | Session cookie settings |
| `APP_CORS_ORIGIN` | `https://localhost:4200` | Origin allowed to call the API and open the WebSocket |
| `APP_2FA_ENCRYPTION_KEY` | *(created by `make`)* | Encrypts the 2FA secrets. Keep it: without it, saved 2FA stops working. Without `make`, set it to the output of `openssl rand -base64 32` |
| `GOOGLE_CLIENT_ID` | *(empty)* | **Required for Google sign-in** |
| `APP_ADMIN_EMAIL` / `APP_ADMIN_PASSWORD` | *(empty)* | Seeds the first admin account on startup |

### URLs

| What | URL |
|---|---|
| Frontend | https://localhost:4200 |
| Backend API | https://localhost:4200/api/v1 |
| WebSocket | wss://localhost:4200/ws |

### Make commands

| Command | What it does |
|---|---|
| `make` / `make up` | Build and start the whole stack |
| `make down` | Stop (keeps the database volume) |
| `make logs [SERVICE=api]` | Follow logs |
| `make ps` | Show the running containers |
| `make backend` / `make frontend` | Start only that part of the stack |
| `make clean` | **Deletes the database volume**, the containers and the images |
| `make help` | List all commands |

Troubleshooting and infrastructure details: [docs/DATABASE-INFRASTRUCTURE.md](docs/DATABASE-INFRASTRUCTURE.md).

---

## Project structure

```text
backend/    Spring Boot modular monolith: modules/<feature>/{controller,service,repository,entity,dto,mapper}
frontend/   Angular app: core/ (auth, guards, interceptors, layout), shared/ (components), features/ (pages)
docs/       Architecture, API conventions, database, UML, per-member docs
docker-compose.yml + Makefile   The whole stack in one command
```

---

## Resources

- Angular — https://angular.dev
- Spring Boot — https://docs.spring.io/spring-boot/
- Spring Security — https://docs.spring.io/spring-security/reference/
- Flyway — https://documentation.red-gate.com/flyway
- PostgreSQL — https://www.postgresql.org/docs/
- Tailwind CSS — https://tailwindcss.com/docs
- Transloco — https://jsverse.gitbook.io/transloco

### Yahya Jaafar (yjaafar)

Study resources read and followed solely by Yahya Jaafar during this project (reading progress is noted next to each item).

- **Docker:** Docker Deep Dive (200/419 pages)
- **Web standards:**
  - https://developer.mozilla.org/en-US/docs/Learn_web_development/Getting_started/Web_standards/How_the_web_works (100%)
  - https://developer.mozilla.org/en-US/docs/Learn_web_development/Getting_started/Web_standards/The_web_standards_model (100%)
  - https://developer.mozilla.org/en-US/docs/Learn_web_development/Getting_started/Web_standards/How_browsers_load_websites (100%)
- **DOM:**
  - https://www.w3.org/TR/PR-DOM-Level-1/introduction.html (100%)
- **HTML:**
  - https://developer.mozilla.org/en-US/docs/Learn_web_development/Core/Structuring_content (100%)
  - https://developer.mozilla.org/en-US/docs/Learn_web_development/Core/Structuring_content/Basic_HTML_syntax (100%)
  - https://developer.mozilla.org/en-US/docs/Learn_web_development/Core/Structuring_content/Webpage_metadata (100%)
  - https://developer.mozilla.org/en-US/docs/Learn_web_development/Core/Structuring_content/Headings_and_paragraphs (100%)
  - https://developer.mozilla.org/en-US/docs/Learn_web_development/Core/Structuring_content/Emphasis_and_importance (100%)
  - https://developer.mozilla.org/en-US/docs/Learn_web_development/Core/Structuring_content/Lists (100%)
  - https://developer.mozilla.org/en-US/docs/Learn_web_development/Core/Structuring_content/Test_your_skills/HTML_text_basics (100%)
  - https://developer.mozilla.org/en-US/docs/Learn_web_development/Core/Structuring_content/Advanced_text_features (100%)
  - https://developer.mozilla.org/en-US/docs/Learn_web_development/Core/Structuring_content/Test_your_skills/Advanced_HTML_text (100%)
  - https://developer.mozilla.org/en-US/docs/Learn_web_development/Core/Structuring_content/Marking_up_a_letter (100%)
  - https://developer.mozilla.org/en-US/docs/Learn_web_development/Core/Structuring_content/Structuring_documents (100%)
  - https://developer.mozilla.org/en-US/docs/Learn_web_development/Core/Structuring_content/Creating_links (100%)
  - https://developer.mozilla.org/en-US/docs/Learn_web_development/Core/Structuring_content/Test_your_skills/Links (100%)
  - https://developer.mozilla.org/en-US/docs/Learn_web_development/Core/Structuring_content/HTML_video_and_audio (100%)
  - https://developer.mozilla.org/en-US/docs/Learn_web_development/Core/Structuring_content/Structuring_a_page_of_content (100%)
  - https://developer.mozilla.org/en-US/docs/Learn_web_development/Core/Structuring_content/HTML_images (100%)
  - https://developer.mozilla.org/en-US/docs/Learn_web_development/Core/Structuring_content/Test_your_skills/Images (100%)
  - https://developer.mozilla.org/en-US/docs/Learn_web_development/Core/Structuring_content/Test_your_skills/Audio_and_video (100%)
  - https://developer.mozilla.org/en-US/docs/Learn_web_development/Core/Structuring_content/Splash_page (100%)
  - https://developer.mozilla.org/en-US/docs/Learn_web_development/Core/Structuring_content/HTML_table_basics (100%)
  - https://developer.mozilla.org/en-US/docs/Learn_web_development/Core/Structuring_content/Table_accessibility (100%)
  - https://developer.mozilla.org/en-US/docs/Learn_web_development/Core/Structuring_content/Planet_data_table (100%)
  - https://developer.mozilla.org/en-US/docs/Learn_web_development/Core/Structuring_content/HTML_forms (100%)
  - https://developer.mozilla.org/en-US/docs/Learn_web_development/Core/Structuring_content/Test_your_skills/Forms_and_buttons (100%)
  - https://developer.mozilla.org/en-US/docs/Learn_web_development/Core/Structuring_content/Debugging_HTML (100%)
  - https://developer.mozilla.org/en-US/docs/Web/HTML/Reference/Elements/fieldset (100%)
  - https://developer.mozilla.org/en-US/docs/Web/HTML/Reference/Elements/label (100%)
- **CSS:**
  - https://developer.mozilla.org/en-US/docs/Learn_web_development/Core/Styling_basics/What_is_CSS (100%)
  - https://developer.mozilla.org/en-US/docs/Learn_web_development/Core/Styling_basics/Getting_started (100%)
  - https://developer.mozilla.org/en-US/docs/Learn_web_development/Core/Styling_basics/Styling_a_bio_page (100%)
  - https://developer.mozilla.org/en-US/docs/Learn_web_development/Core/Styling_basics/Basic_selectors (100%)
  - https://developer.mozilla.org/en-US/docs/Learn_web_development/Core/Styling_basics/Attribute_selectors (100%)
  - https://developer.mozilla.org/en-US/docs/Learn_web_development/Core/Styling_basics/Pseudo_classes_and_elements (100%)
  - https://developer.mozilla.org/en-US/docs/Learn_web_development/Core/Styling_basics/Combinators (100%)
  - http://developer.mozilla.org/en-US/docs/Learn_web_development/Core/Styling_basics/Box_model (100%)
  - https://developer.mozilla.org/en-US/docs/Web/CSS/Guides/Selectors/Selector_structure (100%)
  - https://developer.mozilla.org/en-US/docs/Web/CSS/Guides/Selectors/Selectors_and_combinators (70%)
  - https://developer.mozilla.org/en-US/docs/Learn_web_development/Core/Styling_basics/Handling_conflicts (100%)
  - https://developer.mozilla.org/en-US/docs/Learn_web_development/Core/Styling_basics/Sizing (100%)
  - https://developer.mozilla.org/en-US/docs/Learn_web_development/Core/Styling_basics/Backgrounds_and_borders (100%)
  - https://developer.mozilla.org/en-US/docs/Learn_web_development/Core/Styling_basics/Images_media_forms (100%)
- **Angular:**
  - https://angular.dev/
- **JavaScript:**
  - https://youtu.be/EerdGm-ehJQ?si=NguMbl-KsHp2h9Cw
  - https://youtu.be/yYst7puZXjw?si=_cyQbiSDaQ1N5GNs

### Use of AI

- **Mohamed (mouahman):**: AI tools were used as a support for design thinking and technical reasoning, not as a replacement for development work.
  AI was consulted to clarify concepts, compare alternatives and challenge design decisions, particularly in the areas of authentication,
  API contracts, user interface design, internationalization and frontend architecture.
  Some written material, such as technical documents and task descriptions, was drafted with AI assistance and then reviewed and adjusted.
  All suggestions were evaluated critically, adapted to the needs of the project and tested before being integrated.
  Final decisions were made by the developer, and responsibility for the resulting work is fully assumed.

- **Yasyn (yanait-e):** an AI assistant was used to clean up and document the catalog code,
  merge the team's branches into `dev`, find and fix bugs across the app, write tests, and
  draft this README and the legal pages.

- **Ossama (oessmiri):** I use AI as an assistant to review and understand the existing
  codebase, diagnose issues, and suggest improvements, but I write, implement, test, and
  verify the backend authentication and user-feature code myself.
  
- **El Hassane (elel-m-b):** an AI assistant was used to review my code,
  identify and fix bugs across the application, improve code quality,
  and write documentation for the features I implemented.

- **Yahya Jaafar (yjaafar):** AI was used to vibe-code the rotating 3D World Cup globe on the
  home page (added purely for style and creativity; not claimed for module points). An AI
  assistant was also used to help write code comments and unit tests, and to debug.
