# ⚽ AtlasMatch — World Cup 2030 Travel & Community Platform

A full-stack platform helping visitors traveling to Morocco for the **FIFA World Cup 2030**
discover cities, plan their trip, and connect with other fans — all in one place.

> **Choose a match or city → discover the city → plan your trip → connect with other fans.**

---

## 📑 Table of Contents

1. [About the project](#1-about-the-project)
2. [Core user journey](#2-core-user-journey)
3. [Features](#3-features)
4. [Tech stack](#4-tech-stack)
5. [Architecture](#5-architecture)
6. [Repository structure](#6-repository-structure)
7. [Getting started](#7-getting-started)
8. [Environment variables](#8-environment-variables)
9. [API conventions](#9-api-conventions)
10. [Database & migrations](#10-database--migrations)
11. [Git workflow](#11-git-workflow)
12. [Team & ownership](#12-team--ownership)
13. [Roadmap](#13-roadmap)
14. [Definition of Done](#14-definition-of-done)
15. [Testing](#15-testing)
16. [Docs index](#16-docs-index)
17. [Troubleshooting](#17-troubleshooting)

---

## 1. About the project

Visitors coming to Morocco for the World Cup 2030 don't know which hotels, restaurants,
transport options, tourist places, or local activities are convenient and reliable — and a
newcomer would spend days discovering the possibilities. AtlasMatch brings all of that
together in one place and lets fans talk to each other.

**Objective:** build a production-style full-stack application (travel discovery, trip
planning, community, real-time chat, recommendations) while practicing databases,
REST APIs, authentication, WebSockets, Docker and CI/CD.

**MVP scope:** cities, matches, hotels, restaurants, transport, places, trips,
community, real-time chat. **Later:** bookings, favorites, AI itinerary generator, maps
clustering, i18n (EN/FR/AR).

---

## 2. Core user journey

```
Match → City → Explore → Hotel + Food + Transport → Create Trip → Join Community
→ Discuss → Experience → Help future visitors
```

---

## 3. Features

### 🏙️ Cities
Explore the World Cup host cities: stadiums, hotels, restaurants, transportation, tourist
attractions, fan zones, events, and important local information.

### ⚽ Matches
Browse matches: teams, date & time, stadium, city — plus nearby hotels, restaurants,
transport options, and the fan communities related to that match.

### 🏨 Hotels
Search and filter by price, rating, distance from stadium, distance from transport,
location, and type. Save hotels to your personal trip.

### 🍽️ Restaurants
Discover by cuisine, price range, rating, location, and distance from stadium. Leave
and discuss with other visitors.

### 🚋 Transportation
Understand how to move around a city (e.g. **Hotel → Stadium**) via train, bus, tram,
taxi, or walking. Make match-day transport simple.

### 🗓️ Trip Planner
Build a personal day-by-day trip (city, hotel check-in, restaurant, match day, fan zone,
tourism…). Save places, matches, and activities into your trip.

### 👥 Community
Create/join channels by city, match, team, hotel, restaurant, or topic
(e.g. `CASABLANCA`: `#general`, `#matchday`, `#hotels`, `#restaurants`, `#transportation`,
`#fan-zone`). Create discussions, reply, react, share recommendations, report content.

### 💬 Real-time chat
Channels with WebSocket (STOMP): instant practical answers from people at the same event.

### 🗺️ Map (later)
Interactive city map: hotels, restaurants, stadiums, stations, fan zones, attractions,
events — select a location and add it to your trip.

### 🤖 AI itinerary (later)
User provides city, days, budget, match, interests, food preferences → the system generates
a structured suggested itinerary from platform data.

---

## 4. Tech stack

| Layer | Technology |
|---|---|
| Backend | Java 17, Spring Boot 4.1.1, Spring Web MVC, Spring Data JPA, Spring Security (HTTP sessions), Spring WebSocket (STOMP), Validation, Lombok |
| Database | PostgreSQL 17, Flyway migrations |
| Frontend | Angular (standalone components, signals), TypeScript, SCSS, `@stomp/stompjs` |
| DevOps | Docker + docker-compose, GitHub Actions CI |
| Docs/API | OpenAPI / Swagger UI |
| Testing | JUnit 5, Mockito, MockMvc, Testcontainers · Angular TestBed, Playwright |

---

## 5. Architecture

**Modular monolith** — one Spring Boot app split into feature modules. No microservices.

```
Angular SPA (port 4200)
      │  REST /api/v1  +  WebSocket /ws (STOMP)
      ▼
Spring Boot modular monolith (port 8080)
  ├── auth / user          sessions, roles, profiles
  ├── cities / matches     World Cup context
  ├── hotels / restaurants / transport / places   catalog
  ├── trips                personal planning
  ├── community / chat     discussions + real-time
  └── shared               security wiring, exceptions, DTOs, auditing
      ▼
PostgreSQL (port 5432) — Flyway owns the schema
```

Module layout (every module):

```
modules/<name>/
├── controller/   REST endpoints
├── service/      business logic
├── repository/   Spring Data JPA
├── entity/       JPA entities
├── dto/          request/response records
└── mapper/       entity ↔ DTO
```

Rules:
- `User`/`Role` live **only** in `modules/user` — `auth` uses `UserRepository`, never redefines them.
- Controllers never return JPA entities — always DTOs.
- Flyway owns the schema: `spring.jpa.hibernate.ddl-auto: validate`.

---

## 6. Repository structure

```
.
├── backend/                      # Spring Boot backend
│   ├── pom.xml
│   └── src/main/java/ma/wcupatlas/
│       ├── AtlasApiApplication.java
│       ├── config/                 # Security, CORS, WebSocket, OpenAPI, Jackson
│       ├── shared/                 # AuditableEntity, PageResponse, exceptions
│       └── modules/
│           ├── auth/  user/
│           ├── cities/  matches/
│           ├── hotels/  restaurants/  transport/  places/
│           ├── trips/  favorites/  bookings/
│           ├── community/  chat/  admin/  ai/
│   └── src/main/resources/
│       ├── application.yml  application-dev.yml
│       └── db/migration/    # V1__create_core_schema.sql, V2__catalog, V3__seed…
├── frontend/                      # Angular frontend
│   └── src/app/
│       ├── core/                   # auth, interceptors, guards, services, layout
│       ├── shared/                 # place-card, match-card, filters, paginator, map-view…
│       └── features/               # cities, matches, hotels, restaurants, trips, community…
├── docs/
│   ├── architecture.md
│   ├── api-conventions.md
│   ├── database.md
│   ├── uml/                        # PlantUML diagrams
│   └── team/                       # per-member onboarding docs (00..05)
├── .github/workflows/ci.yml
├── docker-compose.yml
├── .env.example
└── README.md
```

---

## 7. Getting started

**Prerequisites:** Java 17, Node 22+, Docker Desktop, Git.

```bash
# 1. Clone
git clone <repo-url> && cd <repo>

# 2. Start PostgreSQL
docker compose up -d db

# 3. Backend (http://localhost:8080, Swagger at /swagger-ui.html)
cd backend
./mvnw spring-boot:run            # Windows: mvnw.cmd spring-boot:run

# 4. Frontend (http://localhost:4200)
cd ../frontend
npm install
ng serve --proxy-config proxy.conf.json
```

The Angular dev server proxies `/api` and `/ws` to `localhost:8080` — no CORS pain locally.

---

## 8. Environment variables

Copy `.env.example` → `.env` and fill values. **Never commit `.env`.**

Names must match `application.yml` keys — don't invent new ones.

| Variable | Used by | Example |
|---|---|---|
| `SPRING_DATASOURCE_URL` | backend | `jdbc:postgresql://localhost:5432/atlas` |
| `SPRING_DATASOURCE_USERNAME` | backend | `atlas` |
| `SPRING_DATASOURCE_PASSWORD` | backend | `atlas` |
| `APP_CORS_ORIGIN` | backend | `http://localhost:4200` |
| `SESSION_COOKIE_SECURE` | backend | `false` in dev; set `true` in production |
| `MAPS_API_KEY` | later (map feature) | — |

Spring profiles: `dev` (local defaults) / `prod` (env-var driven).

---

## 9. API conventions

- Base path: `/api/v1` · UUID ids · camelCase JSON · ISO-8601 timestamps.
- Auth: the browser carries the server-side session id in an HttpOnly `JSESSIONID` cookie.
  Include credentials on requests. Fetch `/api/v1/auth/csrf` first and send its token as
  `X-XSRF-TOKEN` on unsafe methods.
- Public (no session): `GET` on cities, matches, hotels, restaurants, transport, places,
  Swagger, `/actuator/health`. Everything else requires auth; `/api/v1/admin/**` requires `ADMIN`.

### Endpoints (frozen contract — announce changes in the team channel before merging)

```
POST   /api/v1/auth/register          POST /api/v1/auth/login
POST   /api/v1/auth/logout
GET    /api/v1/auth/csrf

GET    /api/v1/users/me               PATCH /api/v1/users/me
DELETE /api/v1/users/me

GET    /api/v1/cities                 GET /api/v1/cities/{cityId}
GET    /api/v1/cities/{cityId}/matches
GET    /api/v1/matches                GET /api/v1/matches/{matchId}

GET    /api/v1/hotels                 ?cityId=&minPrice=&maxPrice=&minStars=&minRating=&maxDistanceKm=&page=&size=&sort=
GET    /api/v1/hotels/{hotelId}

GET    /api/v1/restaurants            ?cityId=&cuisine=&priceRange=&minRating=
GET    /api/v1/restaurants/{restaurantId}

GET    /api/v1/transport              ?cityId=&mode=
GET    /api/v1/places                 ?cityId=&type=ATTRACTION|FAN_ZONE|EVENT|STATION
GET    /api/v1/places/{placeId}

GET    /api/v1/admin/users            ?q=&page=&size=&sort=
GET    /api/v1/admin/users/{userId}
PATCH  /api/v1/admin/users/{userId}/status   {"enabled": true|false}
PATCH  /api/v1/admin/users/{userId}/roles    {"roles": ["USER"|"ADMIN"]}
DELETE /api/v1/admin/users/{userId}
GET    /api/v1/admin/moderation       ?type=TRIP|CHAT_MESSAGE|DISCUSSION|DISCUSSION_REPLY&hidden=
PATCH  /api/v1/admin/moderation/{type}/{contentId}   {"hidden": true|false}
```

Admin routes require the `ADMIN` role in the session. All write routes require a
valid CSRF token. User and moderation lists are paginated; moderation hides and
restores trips, chat messages, discussions, and replies. Admins cannot disable,
demote, or delete themselves or remove the last enabled admin.

### Error shape (every error)

```json
{
  "timestamp": "2026-01-01T12:00:00Z",
  "status": 400,
  "code": "VALIDATION_ERROR",
  "message": "Invalid request",
  "path": "/api/v1/cities",
  "fieldErrors": { "name": "must not be blank" }
}
```

### Pagination shape (every list)

```json
{ "content": [], "page": 0, "size": 20, "totalElements": 0, "totalPages": 0 }
```

---

## 10. Database & migrations

- Flyway is the single source of truth for the schema. JPA only validates.
- Migration files live in `backend/src/main/resources/db/migration/`.
- Numbering is append-only — **never renumber or edit a merged migration**:

| File | Owner | Content |
|---|---|---|
| `V1__create_core_schema.sql` | M1 | users, roles, user_roles, cities, matches |
| `V2__create_catalog_schema.sql` | M3 | hotels, restaurants, transport, places |
| `V3__seed_demo_data.sql` | M3 | 6 host cities + demo data (idempotent) |
| `V15__create_auth_refresh_tokens.sql` | Historical | Created legacy refresh-token storage; V26 removes the table for existing databases |

- Indexes on every `city_id` FK, plus `city_id + rating_avg` for filtered lists.
- Seed data uses `ON CONFLICT DO NOTHING`.

---

## 11. Git workflow

**GitHub Flow:** `main` is protected → PR + 1 approving review + green CI to merge.

```bash
git checkout -b feature/auth-login        # feature/… | fix/… | chore/… | docs/…
# work, commit, push
git push -u origin feature/auth-login     # open PR on GitHub
```

**Conventional Commits:**

```
feat(auth): establish session on login
fix(catalog): correct distance filter rounding
chore(ci): cache maven dependencies
docs(api): document pagination shape
```

**Never commit:** `.env`, `node_modules/`, `target/`, `dist/`, `.angular/`, IDE folders, secrets.

---

## 12. Team & ownership

| # | Role | Owns | Details |
|---|---|---|---|
| 1 | Backend lead | `config/`, session security chain, `shared/`, `pom.xml`, `application*.yml`, Docker, CI, Flyway coordination, V1 migration | `docs/team/01-backend-lead.md` |
| 2 | Backend auth | `modules/auth/`, `modules/user/`, session login/logout, roles, `/users/me` | `docs/team/02-backend-auth.md` |
| 3 | Backend catalog | `modules/{cities,matches,hotels,restaurants,transport,places}/`, V2+V3 migrations, filters & seed | `docs/team/03-backend-catalog.md` |
| 4 | Frontend foundation | `core/` (auth, interceptors, guards, layout), routing, environments, proxy, styles | `docs/team/04-frontend-foundation.md` |
| 5 | Frontend features | `shared/` components, `features/cities/`, `features/matches/` (+ hotels/restaurants later) | `docs/team/05-frontend-features.md` |

**Ownership rule:** this table is the single source of truth — the same table lives in
the root [README](../README.md#team--ownership-canonical). If an old doc or diagram
shows a different split (e.g. member 3 = Trips, member 4 = Community), it is **outdated**.
Trips, community, chat, map and AI are **phase-4 team deliverables**: ownership
is assigned before the phase starts, not owned by a single member today.

**Dependency graph:**

```
M1 (infra, security wiring, docker, CI, DB)
 ├─► M2 (auth) ──────────► M4 (auth integration: login/register/me)
 ├─► M3 (catalog) ──┐
 └─► M4 (foundation)┴────► M5 (cities & matches features + shared components)
```

Daily ritual (10 min): yesterday / today / blockers / contract changes.

---

## 13. Roadmap

| Phase | When | Who | Deliverable |
|---|---|---|---|
| 1 | Days 1–2 | M1, M4 | Backend boots with Postgres, Docker, CI, error/pagination contracts · Angular shell, routing, environments, layout |
| 2 | Days 3–5 | M2, M3, M4 | Register/login/logout/me · cities + matches schema, seed, read APIs · credentialed requests, guards, login pages |
| 3 | Week 2 | M5 (+M4) | Cities & matches UI on real data → **vertical slice complete:** register → cities → city detail → matches → save to trip |
| 4 | Week 3+ | All (ownership assigned at phase start) | Trips planner, community channels, WebSocket chat, map, AI itinerary |

---

## 14. Definition of Done

Every feature, every member:

- [ ] Entity + Flyway migration (backend) / typed models (frontend)
- [ ] Service + DTOs + mapper; controllers return the agreed shapes
- [ ] Bean Validation; errors via `GlobalExceptionHandler`
- [ ] Unit test + at least one slice/integration test
- [ ] Swagger/OpenAPI reflects reality
- [ ] Frontend page has loading / empty / error states
- [ ] Works locally against seeded data
- [ ] Lint + build + tests green in CI
- [ ] PR reviewed & merged; API changes announced **before** merge

---

## 15. Testing

| Layer | Tools | Minimum |
|---|---|---|
| Service units | JUnit 5 + Mockito | per service method with branching |
| Web slice | `@WebMvcTest` | per controller: 200 / 404 / 400 paths |
| Repository | `@DataJpaTest` | per repository: filters + pagination |
| Integration | Testcontainers / compose DB | auth flow + one catalog flow |
| Frontend components | TestBed | shared components with inputs/outputs |
| E2E | Playwright | home → cities → city detail → matches |

---

## 16. Docs index

```
docs/
├── README.md              # docs index — what to read, in which order
├── project.md             # this file — project overview & contracts
├── architecture.md        # modular monolith, module boundaries, deployment plan
├── api-conventions.md     # endpoints, auth, error/pagination shapes (expanded)
├── database.md            # ERD notes, migration rules, seed strategy
├── uml/                   # PlantUML: class, use case, sequence, deployment
└── team/                  # 00-conventions + one deep doc per member
```

---

## 17. Troubleshooting

| Problem | Fix |
|---|---|
| `Flyway validate failed: checksum mismatch` | You edited a merged migration. Restore it or `flyway repair` (dev only) |
| Backend can't reach DB | `docker compose up -d db`, check `.env` datasource vars |
| Angular 401 loop on login | Check `proxy.conf.json` target and that `authInterceptor` skips `/auth/**` |
| CORS error in browser | Dev: use `ng serve --proxy-config proxy.conf.json`. Direct calls: add origin to `APP_CORS_ORIGIN` |
| `ng serve` errors | Node must be 22+: `node -v`, then `rm -rf node_modules && npm ci` |
| Port already in use | Stop the other process or change port in `docker-compose.yml` / `angular.json` |

---

*Maintained by the AtlasMatch team. Update this doc when scope, contracts, or ownership change.*
