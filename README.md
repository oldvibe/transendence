# AtlasMatch — World Cup 2030 Travel & Community Platform

*This project has been created as part of the 42 curriculum by `TODO: login1`, `TODO: login2`, `TODO: login3`, `TODO: login4`, `TODO: login5`.*

## Description

AtlasMatch is a full-stack web application for fans travelling to Morocco for the
**FIFA World Cup 2030**:

> **Choose a match or city → discover the city → plan your trip → connect with other fans.**

Key features:

- Browse the 6 host cities, the 12 seeded matches (teams, squads, line-ups, goals) and,
  per city, hotels, restaurants, transport options and places to visit.
- Build a personal trip itinerary day by day, mixing free notes and catalog items.
- Discuss with other fans in community channels.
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
| Yasyn Nait Edderhm | `yanait-e` | `TODO` | Backend catalog (cities, matches, teams, hotels, restaurants, transport, places), trips, community, catalog/trips frontend integration |
| El Hassane El M'barki | `elel-m-b` | `TODO` | Infrastructure: Docker Compose, Makefile, CI, database setup, HTTPS (Caddy), WebSocket chat backend, friends API |
| Ossama Essmiri | `oessmiri` | `TODO` | Backend auth & users: registration/login, sessions, Google sign-in, 2FA, account management, admin & moderation API |
| `TODO: full name` (N0ViP) | `TODO` | `TODO` | Frontend: admin user-management UI, trips pages |

---

## Project management

> **TODO (required by the evaluation):** describe how you actually worked. For example:
> how tasks were split and tracked (GitHub Issues / Projects, Notion, Trello…),
> meeting rhythm, communication channel (Discord…), and how PRs were reviewed.

What the repository shows:

- **GitHub Flow**: `main` is protected; work happens on feature branches (`backend_auth`,
  `websocket`, `frontend-main`, …), integrated through `dev` and merged with pull requests.
- **Conventional Commits** (`feat(auth): …`, `fix: …`). See [CONTRIBUTING.md](CONTRIBUTING.md).
- **Ownership** of each area is fixed per member (see [`docs/team/`](docs/team/00-conventions.md)).
- **CI** on every push and PR (`.github/workflows/ci.yml`): build, tests, Docker build and
  an integration check of the full stack.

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
| API docs | **springdoc OpenAPI / Swagger UI** | Interactive API reference at `/swagger-ui.html`. |
| DevOps | **Docker Compose + Make** | The whole stack starts with one command (`make`). |
| HTTPS | **Caddy 2** reverse proxy | Automatic TLS (`tls internal`) in front of the API, WebSocket and frontend, with almost no configuration. |

---

## Database schema

PostgreSQL, managed only by Flyway (`backend/src/main/resources/db/migration`, V1 → V29).
Hibernate validates the schema at startup and never modifies it.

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
| Hotels, restaurants, transport, places | Per-city catalog with filters, sorting and pagination (API) | Yasyn |
| Trip planner | Create trips, add notes or catalog items per day, reorder and move items between days | Yasyn (backend), N0ViP / Yasyn (frontend) |
| Community | City channels, discussions and replies | Yasyn |
| Admin panel | Users, roles, enable/disable accounts, content moderation | Ossama (backend), N0ViP (frontend) |
| Image upload | Users upload images, which can be assigned to catalog items | `TODO` |
| Chat & presence (backend) | WebSocket/STOMP global chat, conversations, online status | El Hassane |
| Friends (backend) | Friend requests: send, accept, reject, list | El Hassane |
| i18n & RTL | English, French, Arabic; RTL layout for Arabic; localized API content | Mohamed (frontend), Yasyn (backend catalog) |
| Themes | Light / dark mode | Mohamed |
| Legal pages | Privacy Policy and Terms of Service, linked from the footer | `TODO` (content still to be written) |
| Infrastructure | Docker Compose, Makefile, CI, Flyway, HTTPS with Caddy | El Hassane |

---

## Modules

> **TODO:** check every name and point value below against the module list in the
> current subject PDF. Only modules that work in the demo count.

| # | Module | Type | Pts | Justification | Members | Status |
|---|---|---|---|---|---|---|
| 1 | Use a framework for both frontend and backend | Major | 2 | Angular 21 + Spring Boot 4 | All | ✅ Done |
| 2 | Use an ORM | Minor | 1 | Hibernate / Spring Data JPA, Flyway-managed schema | Yasyn, Ossama | ✅ Done |
| 3 | Remote authentication (OAuth 2.0) | Minor | 1 | Google sign-in | Ossama, Mohamed | ✅ Done (needs `GOOGLE_CLIENT_ID`) |
| 4 | Two-factor authentication | Minor | 1 | TOTP + recovery codes | Ossama, Mohamed | ✅ Done (needs `APP_2FA_ENCRYPTION_KEY`) |
| 5 | Support for multiple languages | Minor | 1 | en / fr / ar, language switcher, translated catalog | Mohamed, Yasyn | ✅ Done |
| 6 | Right-to-left language support | Minor | 1 | Arabic switches the layout to RTL | Mohamed | ✅ Done |
| 7 | Advanced permissions system | Major | 2 | Roles (USER / ADMIN), admin panel, account status, moderation | Ossama, N0ViP | ⚠️ Test end to end |
| 8 | Custom design system | Minor | 1 | Reusable components in `shared/components` (button, modal, select, text field, toast, dropdown, badge, avatar…) | Mohamed | ⚠️ Document at least 10 components |
| 9 | File upload and management | Minor | 1 | Image upload, validation, assignment to catalog items | `TODO` | ⚠️ Check the frontend flow |
| 10 | Advanced search (filters, sorting, pagination) | Minor | 1 | JPA Specifications on every catalog endpoint | Yasyn | ❌ Frontend filters missing |
| 11 | Real-time features (WebSockets) | Major | 2 | STOMP global chat + presence | El Hassane | ❌ Frontend chat component is still empty |
| 12 | User interaction (chat, profile, friends) | Major | 2 | Chat, friends, public profile | El Hassane, `TODO` | ❌ Frontend missing |
| 13 | Standard user management (profile, avatar, friends, online status) | Major | 2 | Profile, avatar, friends list, online indicator | Ossama, `TODO` | ❌ Friends and online-status frontend missing |

**Point calculation**

| | Points |
|---|---|
| Done (1–6) | 7 |
| To verify (7–9) | +4 → 11 |
| To finish (10–13) | +7 → 18 |
| **Required to pass** | **14** |

---

## Individual contributions

> **TODO:** each member writes 3–5 lines in their own words: what they built,
> the challenges they hit and how they solved them. The evaluator will ask each of you.

- **Mohamed Ouahmane:** `TODO`
- **Yasyn Nait Edderhm (yanait-e):** `TODO`
- **El Hassane El M'barki (elel-m-b):** `TODO`
- **Ossama Essmiri (oessmiri):** `TODO`
- **`TODO` (N0ViP):** `TODO`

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

`make` starts PostgreSQL, waits until it is healthy, builds and starts the backend
(Flyway applies all migrations and seeds the demo data), starts the frontend, and
starts **Caddy**, the HTTPS reverse proxy. Caddy is the only service published to the
host: every browser connection (pages, `/api`, WebSocket `/ws`) is encrypted.

Caddy signs its certificate with its own local CA (`tls internal`), so the browser
shows a warning on the first visit: accept it once to continue.

### Configuration (`.env`)

`.env` is git-ignored; `.env.example` is the template.

| Variable | Default | Purpose |
|---|---|---|
| `POSTGRES_DB` / `POSTGRES_USER` / `POSTGRES_PASSWORD` | `atlas` | Database credentials (also used by the backend) |
| `HTTPS_PORT` | `4200` | Host port of the app (HTTPS, through Caddy) |
| `HTTP_PORT` | `8081` | Host HTTP port; only redirects to HTTPS |
| `POSTGRES_PORT` | `5432` | Host port of PostgreSQL (for psql / DBeaver) |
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
| Swagger UI | https://localhost:4200/swagger-ui.html |

### Make commands

| Command | What it does |
|---|---|
| `make` / `make up` | Start the whole stack |
| `make down` | Stop (keeps the database volume) |
| `make logs [SERVICE=api]` | Follow logs |
| `make status` | Containers + Flyway history |
| `make verify` | Check containers, Flyway migrations and the HTTPS endpoints |
| `make check-ports` | Check that the configured host ports are free |
| `make db-reset` | Delete the database volume and rebuild it from V1 |
| `make clean` | Remove containers and images built from this repo |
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
