# ⚽ AtlasMatch — World Cup 2030 Travel & Community Platform

A full-stack platform helping visitors traveling to Morocco for the FIFA
World Cup 2030 discover cities, plan their trip, and connect with other fans.

> **Choose a match or city → discover the city → plan your trip → connect with other fans.**

## ✨ Features
- **Cities** — stadiums, hotels, restaurants, transport, attractions, fan zones, events
- **Matches** — teams, date, stadium, city + nearby hotels/restaurants/transport and match communities
- **Hotels** — search & filter by price, rating, distance to stadium/transport; save to trip
- **Restaurants** — cuisine, price range, rating, distance to stadium
- **Transport** — how to move around (train, bus, tram, taxi, walking), e.g. Hotel → Stadium
- **Trip Planner** — personal day-by-day trip ("MY TRIP") mixing hotels, food, matches, activities
- **Community** — channels per city/match/team/topic (e.g. CASABLANCA: #general, #matchday, #hotels…)
- **Real-time chat** — WebSocket (STOMP) discussions, replies, reactions, reports
- **Reviews** — multi-criteria ratings (transport, location, value) + comments
- **Map** — interactive city map of all places; add any place to your trip
- **AI (optional)** — generates a personalized itinerary from city, days, budget, match, interests

## 🧭 Core User Journey
Match → City → Explore → Hotel + Food + Transport → Create Trip → Join Community
→ Discuss → Experience → Review → Help Future Visitors

## 🏗️ Architecture
```
Angular (TypeScript)
        │  REST + WebSocket (STOMP)
Spring Boot (modular monolith)
  ├── Authentication (Spring Security + JWT)
  ├── Users / Cities / Matches / Hotels / Restaurants
  ├── Transportation / Trips / Reviews / Community / Chat
  └── AI (optional module)
        │  JPA + Flyway migrations
PostgreSQL
```

## 🛠️ Tech Stack
| Layer | Tech |
|---|---|
| Backend | Java 21, Spring Boot 3.4.x, Spring Web, Data JPA, Security (JWT), WebSocket, Validation |
| Database | PostgreSQL 17 + Flyway |
| Frontend | Angular (standalone), TypeScript, SCSS, @stomp/stompjs |
| DevOps | Docker Compose, GitHub Actions CI, Render (prod) |

## 📁 Repos
```
atlas-platform/
├── atlas-api/    # Spring Boot backend
├── atlas-web/    # Angular frontend
└── docs/         # UML diagrams, API spec, decisions
```

## 🚀 Getting Started
Prereqs: Java 21, Node 22+, Docker, Maven wrapper (included).

```bash
# 1. database
docker compose up -d

# 2. backend  → http://localhost:8080
cd atlas-api && ./mvnw spring-boot:run

# 3. frontend → http://localhost:4200
cd atlas-web && npm install && npm start
```

Environment variables (backend): `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`,
`SPRING_DATASOURCE_PASSWORD`, `APP_JWT_SECRET`, `APP_CORS_ORIGIN`.

## 🌿 Git Workflow
- Branches: `main` (protected) ← `dev` ← `feature/<module>-<name>`
- Conventional commits: `feat(hotels): add stadium-distance filter`
- PR requires 1 review + CI green before merge

## 👥 Team (5)
| Member | Ownership |
|---|---|
| 1 — Lead | Auth & Users, JWT, CI/CD, reviews, DB migrations |
| 2 | Catalog: Cities, Matches, Hotels, Restaurants, Transport + seed data |
| 3 | Trips & Reviews: planner, day items, ratings, Map integration |
| 4 | Community & Chat: channels, discussions, WebSocket, moderation |
| 5 | Frontend lead: Angular architecture, all pages, API integration, AI UI |

## 🗓️ Milestones
1. **M1 (wk 1–2):** Auth + Cities/Matches CRUD + Angular shell — walking skeleton deployed
2. **M2 (wk 3–4):** Hotels/Restaurants/Transport with filters + Trip Planner + Reviews
3. **M3 (wk 5–6):** Community channels + real-time chat (WebSocket) + Map
4. **M4 (wk 7):** AI itinerary generator (optional) + polish + demo

## 🎯 Definition of Done
Unit tests for services · Swagger documented · Flyway migration (no manual DDL)
· reviewed PR · works end-to-end in staging.
