# AtlasMatch — World Cup 2030 Travel & Community Platform

*This project has been created as part of the 42 curriculum by yanait-e, `TODO: login2`, `TODO: login3`, `TODO: login4`, `TODO: login5`.*

## Description

AtlasMatch is a full-stack web application for fans travelling to Morocco for the
**FIFA World Cup 2030**:

> **Choose a match or city → discover the city → plan your trip → connect with other fans.**

Key features:

- Browse the 6 host cities, 12 sample matches (FIFA has not published the 2030 schedule) and,
  per city, real hotels, restaurants, transport options and places, each with a Google Maps link.
- Build a personal trip itinerary day by day, mixing free notes and catalog items.
- Discuss with other fans in community channels, chat live in the global chat, add friends and see who is online.
- Accounts with email/password or Google sign-in, optional two-factor authentication,
  account settings (change email/password, delete account).
- Admin panel: user management, roles, account status and content moderation.
- Full interface in **English, French and Arabic** (with right-to-left layout for Arabic),
  light and dark themes.

---

## Team information

> **TODO (required by the evaluation):** give each person their **42 role**
> (Product Owner, Project Manager, Tech Lead, Developer) and their intra login.
> The "Area" column below comes from the Git history; confirm it.

| Member | Login | Role (PO / PM / Tech Lead / Dev) | Area |
|---|---|---|---|
| Mohamed Ouahmane | `TODO` | `TODO` | Frontend foundation: layout, navbar/footer, shared component library, auth pages, account settings, cities & matches pages |
| Yasyn Nait Edderhm | `yanait-e` | Product Owner (PO) | Backend catalog (cities, matches, teams, hotels, restaurants, transport, places), trips, community, catalog/trips frontend integration |
| El Hassane El M'barki | `elel-m-b` | `TODO` | Infrastructure: Docker Compose, Makefile, CI, database setup, HTTPS (Caddy), WebSocket chat backend, friends API |
| Ossama Essmiri | `oessmiri` | `TODO` | Backend auth & users: registration/login, sessions, Google sign-in, 2FA, account management, admin & moderation API |
| Yahya Jaafar (N0ViP) | `yjaafar` | `TODO` | Frontend: admin panel, community (live chat, friends, profiles, presence), trips pages |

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

> **TODO:** add who reviewed the pull requests.

---

## Technical stack

| Layer | Technology | Why we chose it |
|---|---|---|
| Frontend | **Angular 21** (standalone components, signals), TypeScript | Full framework with routing, forms, HTTP client and DI built in, which suits a large app split across several developers. `TODO: add your own reasons` |
| Styling | **Tailwind CSS 4** + our own component library (`frontend/src/app/shared/components`) | Utility classes keep the styling consistent and responsive without separate CSS files per page. |
| i18n | **Transloco** (en / fr / ar) | Runtime language switching, lazy-loaded translation files, RTL support. |
| Backend | **Java 17, Spring Boot 4** (Web, Security, Data JPA, Validation, WebSocket/STOMP) | Mature, strongly typed, with built-in security (password hashing, CSRF, sessions). `TODO: add your own reasons` |
| Auth | **Server-side sessions** (HTTP-only cookie) + CSRF token, **BCrypt** password hashing, Google Identity Services, TOTP 2FA | Sessions can be revoked instantly (logout, disabled account), unlike stateless JWTs. |
| Database | **PostgreSQL 17** with **Flyway** migrations | Relational data with many foreign keys (cities → hotels/matches/…, users → trips/messages). Flyway versions the schema so every machine gets the same database. |
| ORM | **Hibernate / Spring Data JPA** (`ddl-auto: validate`) | Type-safe repositories and query specifications for filtering and pagination. |
| DevOps | **Docker Compose + Make** | The whole stack starts with one command (`make`). |
| HTTPS | **Caddy 2** reverse proxy | Automatic TLS (`tls internal`) in front of the API, WebSocket and frontend, with almost no configuration. |

---

## Database schema

PostgreSQL, managed only by Flyway (`backend/src/main/resources/db/migration`, V1 → V30).
Hibernate validates the schema at startup and never modifies it.

Catalog places come from OpenStreetMap (© OpenStreetMap contributors, ODbL). Sources, open questions
and photo credits are in [`docs/data-quality/`](docs/data-quality/). Google Maps links need no API key.

```text
Users & auth
  users ─┬─< user_roles >── roles
         ├─< user_2fa_recovery_codes
         ├─< terms_acceptances
         ├─< uploaded_images
         └─< friends (requester_id, addressee_id → users)

Catalog
  cities ─┬─< hotels
          ├─< restaurants
          ├─< transport
          ├─< places
          ├─< matches >── teams (home_team_id, away_team_id)
          └─  catalog_translations (fr / ar names and descriptions)
  teams ──< players
  matches ─┬─< match_goals    (scorer_id, assist_id → players; scoring_team_id → teams)
           └─< match_lineups ──< match_lineup_players >── players

Trips
  users ──< trips >── cities
  trips ──< trip_items          (note, or reference to a match / hotel / restaurant / place)

Community & chat
  cities ──< community_channels ──< community_members >── users
  community_channels ──< discussions ──< discussion_replies   (author_id → users)
  conversations ──< conversation_participants >── users
  conversations ──< chat_messages                 (sender_id → users)
  users ──< reviews
```

Main fields of `users`: `id (uuid)`, `email (unique)`, `password_hash (BCrypt)`,
`display_name`, `image`, `google_id`, `two_factor_enabled`, `two_factor_secret (encrypted)`,
`is_enabled`, `created_at`, `updated_at`.

More detail: [docs/database.md](docs/database.md) and [docs/uml/](docs/uml/README.md).

---

## Features list

> **TODO:** confirm who did what. This table is inferred from the Git history.

| Feature | Description | Implemented by |
|---|---|---|
| Registration / login | Email + password, validated on frontend and backend, BCrypt hashing, session cookie + CSRF | Ossama (backend), Mohamed (frontend) |
| Google sign-in | Google Identity Services ID token verified by the backend | Ossama (backend), Mohamed (frontend) |
| Two-factor authentication | TOTP setup with QR code, recovery codes, lockout after failed attempts | Ossama (backend), Mohamed (frontend) |
| Account settings | Change email (password required), change password, delete account | Ossama (backend), Mohamed (frontend) |
| Cities | List and detail pages with photo galleries | Yasyn (backend), Mohamed / Yasyn (frontend) |
| Matches & teams | Schedule, match details, line-ups, goals, team squads | Yasyn (backend), Mohamed / Yasyn (frontend) |
| Hotels, restaurants, transport, places | Per-city catalog with search, filters, sorting and pagination | Yasyn (backend), Yasyn / Mohamed (frontend) |
| Trip planner | Create trips, add notes or catalog items per day, reorder and move items between days | Yasyn (backend), Yahya / Yasyn (frontend) |
| Community | City channels, discussions and replies | Yasyn |
| Admin panel | Users, roles, enable/disable accounts, content moderation | Ossama (backend), Yahya (frontend) |
| Image upload | Profile photo (JPEG or PNG, 5 MiB), checked on both sides, replaced or removed by its owner | Yasyn (from the Git history) |
| Live chat & presence | WebSocket/STOMP global chat with saved history, reconnection and online status | El Hassane (backend), Yahya (frontend) |
| Friends & profiles | Send, accept or reject requests, remove friends, view profiles | El Hassane (backend), Yahya (frontend) |
| i18n & RTL | English, French, Arabic; RTL layout for Arabic; localized API content | Mohamed (frontend), Yasyn (backend catalog) |
| Themes | Light / dark mode | Mohamed |
| Legal pages | Privacy Policy and Terms of Service in three languages, linked from the footer | Mohamed (page). **TODO:** the whole team reads and approves the text |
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

**Point calculation**

| | Points |
|---|---|
| Verified (1–10 and 12) | 16 |
| Design system (11) | +1 → 17 |
| **Required to pass** | **14** |

"Verified" means tested in Chrome on 2026-12-15; the evaluator decides which modules count.
File upload is not claimed: the subject asks for several file types and upload progress,
and the app only accepts profile photos.

---

## Individual contributions

> **TODO:** each member writes 3–5 lines in their own words: what they built,
> the challenges they hit and how they solved them. The evaluator will ask each of you.

- **Mohamed Ouahmane:** `TODO`
- **Yasyn Nait Edderhm (yanait-e):**
  - **Built:** the backend catalog (cities, matches, teams and squads, hotels, restaurants,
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
- **El Hassane El M'barki (elel-m-b):** `TODO`
- **Ossama Essmiri (oessmiri):**
  - **Built:** backend authentication with Google sign-in, optional TOTP two-factor
    authentication (including recovery codes), and `USER` / `ADMIN` permissions for
    protected features and admin user management.
  - **Demo:** sign in with Google, enable 2FA and complete the login challenge, then
    compare access as a regular user and an admin.
  - **Challenge:** keep accounts with 2FA protected during login; a session-bound
    challenge prevents access to protected routes until the user verifies a code.
- **Yahya Jaafar (yjaafar):** `TODO`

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
cp .env.example .env   # optional: every value has a working default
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
| `POSTGRES_DB` / `POSTGRES_USER` / `POSTGRES_PASSWORD` | `atlas` | Database credentials (also used by the backend) |
| `HTTPS_PORT` | `4200` | Host port of the app (HTTPS, through Caddy) |
| `ATLAS_LAN_HOST` | `127.0.0.1` | Server LAN IP for access from another device on the same network |
| `HTTP_PORT` | `8081` | Host HTTP port; only redirects to HTTPS |
| `POSTGRES_PORT` | `5431` | Port of PostgreSQL on this machine only (for psql / DBeaver) |
| `SPRING_PROFILES_ACTIVE` | `dev` | Spring profile |
| `SESSION_COOKIE_SECURE` / `SESSION_COOKIE_SAME_SITE` / `SESSION_TIMEOUT` | `true` / `lax` / `30m` | Session cookie settings |
| `APP_CORS_ORIGIN` | `https://localhost:4200` | Origin allowed to call the API and open the WebSocket |
| `APP_2FA_ENCRYPTION_KEY` | *(empty)* | **Required for 2FA**: `openssl rand -base64 32` |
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

### Use of AI

> **TODO (required by the subject):** say which tasks AI was used for
> (e.g. documentation, debugging, test writing) and which parts of the project.
> Each member adds their own line.

- **Yasyn (yanait-e):** an AI assistant was used to clean up and document the catalog code,
  merge the team's branches into `dev`, find and fix bugs across the app, write tests, and
  draft this README and the legal pages.
