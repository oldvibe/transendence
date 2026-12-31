# AtlasMatch engineering documentation

A navigation guide to the project's architecture, API contracts, database, operations, and team conventions. Start with the [project README](../README.md), then use the reference most relevant to your task.

> **Ownership rule:** the team table in the [root README](../README.md#team-information)
> is the single source of truth for who owns what. The old 5-member split that assigned
> trips/community/chat to individual members is **obsolete** — those are team
> phases assigned before they start. If any doc, diagram, or file contradicts the
> README table, the README and [`team/00-conventions.md`](team/00-conventions.md) win.

## Start here

1. **[project.md](project.md)** — the full project: features, contracts (API shapes,
   error/pagination), DB rules, roadmap, Definition of Done. The contract referenced by
   every team doc.
2. **[team/00-conventions.md](team/00-conventions.md)** — rules that apply to everyone:
   branches, commits, PRs, testing, where to ask.
3. Your own doc: [team/01](team/01-backend-lead.md) · [team/02](team/02-backend-auth.md) ·
   [team/03](team/03-backend-catalog.md) · [team/04](team/04-frontend-foundation.md) ·
   [team/05](team/05-frontend-features.md)

## Reference

| Doc | What's inside |
|---|---|
| [architecture.md](architecture.md) | Modular monolith, module map, dependency rules, deployment plan |
| [api-conventions.md](api-conventions.md) | Endpoint catalog, auth, error & pagination shapes, WebSocket |
| [google-auth-and-2fa.md](google-auth-and-2fa.md) | Google sign-in, TOTP 2FA API contracts, and Angular integration points |
| [database.md](database.md) | ERD by migration, index rules, migration rules, seed strategy |
| [DATABASE-INFRASTRUCTURE.md](DATABASE-INFRASTRUCTURE.md) | Docker + PostgreSQL + Spring Boot + Flyway wiring: startup, config, verification, reset, troubleshooting |
| [uml/](uml/README.md) | PlantUML sources + rendered PNGs (class, use case, sequence, deployment) |
| [team/](team/00-conventions.md) | One deep doc per member + shared conventions |

## Where to ask

| Topic | Go to |
|---|---|
| Security config, CORS, Docker, CI, DB access | M1 — [team/01-backend-lead.md](team/01-backend-lead.md) |
| Login, sessions, roles, `/users/me` | M2 — [team/02-backend-auth.md](team/02-backend-auth.md) |
| Cities/matches/hotels/restaurants/transport/places APIs & data | M3 — [team/03-backend-catalog.md](team/03-backend-catalog.md) |
| Angular bootstrap, interceptors, guards, routing, environments | M4 — [team/04-frontend-foundation.md](team/04-frontend-foundation.md) |
| Shared UI components, cities & matches pages | M5 — [team/05-frontend-features.md](team/05-frontend-features.md) |

## Run the project

The supported local workflow is to run `make` from the repository root and open `https://localhost:4200`. The default Compose configuration starts PostgreSQL, Spring Boot, Angular and Caddy. See [setup and environment variables](../README.md#instructions).

## Additional reference

| Document | Purpose |
| --- | --- |
| [CI](CI.md) | Automated build and testing workflow |
| [Trips contract](atlasmatch-trips-contract.md) | Trip and itinerary item API details |
| [Community guide](community-chat-guide.md) | Discussion and chat behavior |
| [Friends and chat API](FRIENDS_AND_CHAT_API.md) | Friends, presence and chat integration |
| [Accessibility](accessibility.md) | Accessibility notes and current state |
| [Data-quality reports](data-quality/) | Catalog data verification, demo-data caveats and limitations |
