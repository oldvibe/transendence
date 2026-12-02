# Database

PostgreSQL 17 · Flyway is the single source of truth · entities only **validate**
(`spring.jpa.hibernate.ddl-auto: validate`). ERD diagrams live in
[`uml/class-diagram.puml`](uml/class-diagram.puml).

## Conventions (every table)

- Names: `snake_case`, plural tables (`users`, `hotels`), singular columns.
- Primary keys: `UUID` (`gen_random_uuid()`), lowercase when serialized.
- Every table: `created_at TIMESTAMPTZ`, `updated_at TIMESTAMPTZ` (mapped by `AuditableEntity`).
- Every FK column gets an index — named `idx_<table>_<column>`.
- Enums stored as `TEXT` + `CHECK (col IN (...))` — not PostgreSQL enums (Flyway-friendly).
- Money: `NUMERIC(10,2)`; ratings: `NUMERIC(3,2)`; distances: `NUMERIC(5,1)` (km).
- Unique constraints: `users.email`, `cities.slug`, `matches.match_code`.
- No hand edits, no manual DDL — **every change is a new migration file.**

## ERD notes by migration

### V1 — core schema (owner: M1)

```
users ──< user_roles >── roles
cities ──< matches
```

| Table | Key columns |
|---|---|
| `users` | id, email UNIQUE, password_hash, display_name |
| `roles` | id, name UNIQUE (`USER`, `ADMIN`) |
| `user_roles` | user_id FK, role_id FK, PK (user_id, role_id) |
| `cities` | id, name, slug UNIQUE, stadium_name, stadium_capacity, lat, lon, description |
| `matches` | id, city_id FK→cities, match_code UNIQUE, home_team, away_team, kickoff_at, stage |

### V2 — catalog schema (owner: M3)

```
cities ──< hotels
cities ──< restaurants
cities ──< transport
cities ──< places
```

| Table | Key columns |
|---|---|
| `hotels` | id, city_id FK, name, type (`HOTEL`/`RIAD`/`APARTMENT`/`HOSTEL`), stars, price_per_night, rating_avg, distance_km, lat, lon |
| `restaurants` | id, city_id FK, name, cuisine, price_level (`BUDGET`/`MID`/`PREMIUM`), rating_avg, distance_km, lat, lon |
| `transport` | id, city_id FK, mode (`TRAM`/`BUS`/`TRAIN`/`TAXI`/`WALK`), line_name, from_area, to_area, price, duration_min |
| `places` | id, city_id FK, type (`ATTRACTION`/`FAN_ZONE`/`EVENT`/`STATION`), name, description, lat, lon |

### V4 — catalog translations (owner: M3)

| Table | Purpose |
|---|---|
| `catalog_translations` | Optional localized display fields by `resource_type`, `resource_id`, and language (`en`/`fr`/`ar`) |

- The unique key `(resource_type, resource_id, language)` permits at most one
  translation per requested locale and catalog record; the lookup index is
  `(resource_type, language, resource_id)` for batched list-page reads.
- Primary catalog tables continue to store English source values. The generic
  resource key intentionally avoids a collection association on every catalog
  entity; services load each endpoint's translations in batches and fall back
  to primary values for absent rows/fields.
- V5 contains manually curated translations for V3 demo content only. It does
  not generate or overwrite translations for production data.

### V3 — seed demo data (owner: M3, idempotent)

See seed strategy below.

### V16 — chat conversations (phase 4)

```
users ──< conversations
conversations ──< conversation_participants >── users
```

| Table | Key columns |
|---|---|
| `conversations` | id, type (`DIRECT`/`GROUP`), title (nullable), created_by FK→users |
| `conversation_participants` | id, conversation_id FK→conversations, user_id FK→users, PK id |

- `conversation_participants` has a unique `(conversation_id, user_id)`
  constraint, so a user joins a conversation at most once.
- Deleting a conversation cascades to its participants; deleting a user cascades
  to the conversations they created and their memberships.
- `created_at` on a participant is the join timestamp. The unique index on
  `(conversation_id, user_id)` also serves conversation lookups; `user_id` has
  its own index for "conversations for this user" queries.

### Later migrations (planned, coordinate numbering with M1)

Ownership for later phases is **assigned when the phase starts** (see the roadmap in
[`project.md`](project.md#13-roadmap)) — the old "M3+ / M2+" split is outdated. Whoever
builds the feature owns the migration, and **every migration is co-reviewed by M1**
(Flyway coordinator), regardless of owner.

| Version (tentative) | Content | Owner |
|---|---|---|
| V4 | `trips`, `trip_items` (ref: user, city, hotel/restaurant/match/place ids) | assigned at phase start |
| V5 | `reviews` (target_type + target_id or FKs, criteria ratings, comment) | assigned at phase start |
| V6+ | community: `channels`, `messages`, `discussions`, `reactions`, `reports` | assigned at phase start |

## Indexes

- Every `city_id` FK (V2 tables) — required for city filters.
- Composite `hotels (city_id, rating_avg)`, `restaurants (city_id, rating_avg)` —
  required for the sorted/filtered list endpoints.
- `matches (city_id, kickoff_at)` for city → fixtures views.

## Migration rules

1. Files live in `backend/src/main/resources/db/migration/` and are named
   `V<n>__<snake_description>.sql`. Flyway runs them in version order at startup.
2. **Append-only.** Never renumber, never edit a merged migration (checksum mismatch on
   every other machine). Mistake made? Add a new migration that fixes it.
3. One logical change per file; the file must leave the schema in a valid, consistent state.
4. Every migration PR is co-reviewed by M1 (Flyway coordinator) — M3 owns catalog content.
5. Test locally against a **fresh** database: `docker compose down -v && docker compose up -d db`
   then boot the API — Flyway must migrate cleanly from zero.
6. Entities change in the same PR as the migration; `validate` will fail a mismatched PR in CI.

## Seed strategy

- **V3 is idempotent:** `INSERT ... ON CONFLICT DO NOTHING` on stable natural keys
  (`cities.slug`, `matches.match_code`) or deterministic UUIDs, so re-running is safe.
- Seeds 6 host cities (Casablanca, Rabat, Marrakech, Tanger, Agadir, Fès) plus demo
  hotels, restaurants, transport lines, places and a few matches per city.
- Demo data must be **stable** — the UI (M4/M5) and tests depend on it. Add new seed data
  in a **new** migration (`V<n>__seed_<topic>.sql`), don't grow V3 after it's merged.
- Never seed through `data.sql` or JPA `CommandLineRunner` — Flyway only.
