# AtlasMatch — Database Schema (ERD)

> Reverse-engineered from the **25 Flyway migrations** in
> `backend/src/main/resources/db/migration/` (`V1` … `V25`). No table or
> relationship below is invented: every column, type, constraint and index comes
> from a migration, and the JPA entities (`ddl-auto: validate`) confirm the
> physical names.
>
> **PostgreSQL 17** · Flyway owns the schema · JPA only validates it.
> A renderable PlantUML copy lives in [`uml/erd-diagram.puml`](uml/erd-diagram.puml).
> The Mermaid diagrams in this file render directly on GitHub/GitLab.

---

## 1. At a glance

| | |
|---|---|
| Tables created by the application | **30** |
| Flyway metadata table | `flyway_schema_history` (created by Flyway, not by a migration) |
| Primary key type | `UUID` (all tables) |
| Enum storage | `TEXT` + `CHECK (col IN (...))` — no PostgreSQL enum types |
| Audit columns | `created_at timestamptz NOT NULL`, `updated_at timestamptz` on most tables |
| Delete behaviour | Explicit `ON DELETE CASCADE` on user-owned/child rows; catalog FKs default to `NO ACTION` |

### Domain map

| Domain | Tables | Migrations |
|---|---|---|
| Identity & access | `users`, `roles`, `user_roles`, `auth_refresh_tokens`, `user_2fa_recovery_codes`, `terms_acceptances`, `uploaded_images` | V1, V15, V20, V22, V24 |
| Host catalog | `cities`, `hotels`, `restaurants`, `transport`, `places`, `catalog_translations` | V1, V2, V4, V7, V10 |
| Matches & teams | `teams`, `matches`, `players`, `match_goals`, `match_lineups`, `match_lineup_players` | V1, V7–V10 |
| Trips | `trips`, `trip_items` | V11 |
| Reviews | `reviews` | V12 |
| Community | `community_channels`, `community_members`, `discussions`, `discussion_replies` | V13 |
| Chat | `conversations`, `conversation_participants`, `chat_messages` | V14, V16–V19 |
| Social | `friends` | V21, V25 |

---

## 2. Full ERD

Solid relationships are enforced by foreign keys. Labels name the FK column
when a table has more than one reference to the same parent.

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
        varchar google_id UK
        boolean two_factor_enabled
        text two_factor_secret
        integer two_factor_failed_attempts
        timestamptz two_factor_locked_until
        timestamptz created_at
        timestamptz updated_at
    }
    user_roles {
        uuid user_id PK,FK
        uuid role_id PK,FK
    }
    auth_refresh_tokens {
        uuid token_id PK
        uuid user_id FK
        timestamptz expires_at
        timestamptz revoked_at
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

    cities {
        uuid id PK
        varchar name
        varchar slug UK
        varchar stadium_name
        integer stadium_capacity
        numeric lat
        numeric lon
        text description
        varchar image_url
        timestamptz created_at
        timestamptz updated_at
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
        integer rating_count
        numeric distance_km
        numeric distance_to_transport_km
        varchar address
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
        varchar cuisine
        text price_level
        numeric rating_avg
        integer rating_count
        numeric distance_km
        varchar address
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

    teams {
        uuid id PK
        varchar name
        varchar country_code UK
        varchar official_name
        varchar nickname
        varchar manager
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
        uuid assist_id FK
        uuid scoring_team_id FK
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
        uuid lineup_id PK,FK
        uuid player_id PK,FK
    }

    trips {
        uuid id PK
        uuid owner_id FK
        uuid city_id FK
        varchar title
        date start_date
        date end_date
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
    reviews {
        uuid id PK
        uuid owner_id FK
        text target_type
        uuid target_id
        numeric overall_rating
        numeric location_rating
        numeric value_rating
        numeric transport_rating
        text comment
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
        uuid channel_id PK,FK
        uuid user_id PK,FK
        timestamptz created_at
    }
    discussions {
        uuid id PK
        uuid channel_id FK
        uuid author_id FK
        varchar title
        text body
        timestamptz created_at
        timestamptz updated_at
    }
    discussion_replies {
        uuid id PK
        uuid discussion_id FK
        uuid author_id FK
        text body
        timestamptz created_at
        timestamptz updated_at
    }

    conversations {
        uuid id PK
        text type
        varchar title
        uuid created_by FK
        timestamptz created_at
        timestamptz updated_at
    }
    conversation_participants {
        uuid id PK
        uuid conversation_id FK
        uuid user_id FK
        timestamptz created_at
        timestamptz updated_at
    }
    chat_messages {
        uuid id PK
        uuid conversation_id FK
        uuid sender_id FK
        text content
        timestamptz created_at
        timestamptz updated_at
    }

    friends {
        uuid id PK
        uuid requester_id FK
        uuid addressee_id FK
        text status
        timestamptz created_at
        timestamptz updated_at
    }

    users ||--o{ user_roles : "user_id"
    roles ||--o{ user_roles : "role_id"
    users |o--o{ auth_refresh_tokens : "user_id"
    users |o--o{ user_2fa_recovery_codes : "user_id"
    users |o--o{ terms_acceptances : "user_id"
    users |o--o{ uploaded_images : "user_id"

    cities ||--o{ hotels : "city_id"
    cities ||--o{ restaurants : "city_id"
    cities ||--o{ transport : "city_id"
    cities ||--o{ places : "city_id"
    cities ||--o{ matches : "city_id"
    cities |o--o{ trips : "city_id"
    cities |o--o{ community_channels : "city_id"
    cities |o--o{ catalog_translations : "resource_id (CITY)"
    hotels |o--o{ catalog_translations : "resource_id (HOTEL)"
    restaurants |o--o{ catalog_translations : "resource_id (RESTAURANT)"
    places |o--o{ catalog_translations : "resource_id (PLACE)"
    transport |o--o{ catalog_translations : "resource_id (TRANSPORT)"
    teams |o--o{ catalog_translations : "resource_id (TEAM)"

    teams |o--o{ matches : "home_team_id"
    teams |o--o{ matches : "away_team_id"
    teams ||--o{ players : "team_id"
    teams ||--o{ match_lineups : "team_id"
    teams ||--o{ match_goals : "scoring_team_id"
    matches ||--o{ match_goals : "match_id"
    matches ||--o{ match_lineups : "match_id"
    players ||--o{ match_goals : "scorer_id"
    players |o--o{ match_goals : "assist_id"
    players ||--o{ match_lineups : "captain_id"
    match_lineups ||--o{ match_lineup_players : "lineup_id"
    players ||--o{ match_lineup_players : "player_id"

    users ||--o{ trips : "owner_id"
    trips ||--o{ trip_items : "trip_id"
    users ||--o{ reviews : "owner_id"

    users ||--o{ community_channels : "created_by"
    community_channels ||--o{ community_members : "channel_id"
    users ||--o{ community_members : "user_id"
    community_channels ||--o{ discussions : "channel_id"
    users ||--o{ discussions : "author_id"
    discussions ||--o{ discussion_replies : "discussion_id"
    users ||--o{ discussion_replies : "author_id"

    users |o--o{ conversations : "created_by"
    conversations ||--o{ conversation_participants : "conversation_id"
    users ||--o{ conversation_participants : "user_id"
    conversations |o--o{ chat_messages : "conversation_id"
    users ||--o{ chat_messages : "sender_id"

    users ||--o{ friends : "requester_id"
    users ||--o{ friends : "addressee_id"
```

> `catalog_translations.resource_id`, `trip_items.ref_id`, `reviews.target_id`
> and `uploaded_images.owner_id` are **polymorphic** and have **no foreign
> key** — the dashed edges above are illustrative only. Referential integrity
> for these targets is enforced in the service layer.

---

## 3. Relationships

### 3.1 Foreign keys (all enforced)

| Child table | Column | Parent | On delete |
|---|---|---|---|
| `user_roles` | `user_id` | `users(id)` | CASCADE |
| `user_roles` | `role_id` | `roles(id)` | CASCADE |
| `auth_refresh_tokens` | `user_id` | `users(id)` | CASCADE |
| `user_2fa_recovery_codes` | `user_id` | `users(id)` | CASCADE |
| `terms_acceptances` | `user_id` | `users(id)` | CASCADE |
| `uploaded_images` | `user_id` | `users(id)` | CASCADE |
| `matches` | `city_id` | `cities(id)` | CASCADE |
| `hotels` | `city_id` | `cities(id)` | NO ACTION |
| `restaurants` | `city_id` | `cities(id)` | NO ACTION |
| `transport` | `city_id` | `cities(id)` | NO ACTION |
| `places` | `city_id` | `cities(id)` | NO ACTION |
| `trips` | `owner_id` | `users(id)` | CASCADE |
| `trips` | `city_id` | `cities(id)` | NO ACTION |
| `community_channels` | `city_id` | `cities(id)` | CASCADE |
| `community_channels` | `created_by` | `users(id)` | NO ACTION |
| `community_members` | `channel_id` | `community_channels(id)` | CASCADE |
| `community_members` | `user_id` | `users(id)` | CASCADE |
| `discussions` | `channel_id` | `community_channels(id)` | CASCADE |
| `discussions` | `author_id` | `users(id)` | CASCADE |
| `discussion_replies` | `discussion_id` | `discussions(id)` | CASCADE |
| `discussion_replies` | `author_id` | `users(id)` | CASCADE |
| `conversations` | `created_by` | `users(id)` | CASCADE |
| `conversation_participants` | `conversation_id` | `conversations(id)` | CASCADE |
| `conversation_participants` | `user_id` | `users(id)` | CASCADE |
| `chat_messages` | `conversation_id` | `conversations(id)` | CASCADE |
| `chat_messages` | `sender_id` | `users(id)` | CASCADE |
| `friends` | `requester_id` | `users(id)` | CASCADE |
| `friends` | `addressee_id` | `users(id)` | CASCADE |
| `reviews` | `owner_id` | `users(id)` | CASCADE |
| `matches` | `home_team_id` | `teams(id)` | NO ACTION |
| `matches` | `away_team_id` | `teams(id)` | NO ACTION |
| `players` | `team_id` | `teams(id)` | CASCADE |
| `match_goals` | `match_id` | `matches(id)` | CASCADE |
| `match_goals` | `scorer_id` | `players(id)` | NO ACTION |
| `match_goals` | `assist_id` | `players(id)` | NO ACTION |
| `match_goals` | `scoring_team_id` | `teams(id)` | NO ACTION |
| `match_lineups` | `match_id` | `matches(id)` | CASCADE |
| `match_lineups` | `team_id` | `teams(id)` | NO ACTION |
| `match_lineups` | `captain_id` | `players(id)` | NO ACTION |
| `match_lineup_players` | `lineup_id` | `match_lineups(id)` | CASCADE |
| `match_lineup_players` | `player_id` | `players(id)` | NO ACTION |
| `trip_items` | `trip_id` | `trips(id)` | CASCADE |

### 3.2 Cardinalities

| Relationship | Type | Notes |
|---|---|---|
| `users` ↔ `roles` | **N:M** via `user_roles` | `User.roles` is a JPA `@ManyToMany`. |
| `cities` → `matches` / `hotels` / `restaurants` / `transport` / `places` | **1:N** | `matches.city_id` is required and cascades; catalog rows block city deletion. |
| `teams` → `matches` | **1:N (twice)** | `home_team_id` and `away_team_id`, both nullable. Legacy `home_team`/`away_team` text is kept nullable. |
| `teams` → `players` | **1:N** | `players.team_id` required, cascades. |
| `matches` → `match_goals` / `match_lineups` | **1:N** | Cascades. |
| `match_lineups` ↔ `players` | **N:M** via `match_lineup_players` | Join table PK `(lineup_id, player_id)`. |
| `teams` → `match_lineups` | **1:N** | Unique `(match_id, team_id)` ⇒ one lineup per team per match. |
| `matches` → `match_lineups` | **1:N** | |
| `players` → `match_goals` | **1:N (twice)** | `scorer_id` required, `assist_id` optional. |
| `users` → `trips` | **1:N** | Cascades. |
| `trips` → `trip_items` | **1:N** | Cascades. |
| `users` → `reviews` | **1:N** | One review per owner/target (`UNIQUE`). |
| `community_channels` ↔ `users` | **N:M** via `community_members` | PK `(channel_id, user_id)`. |
| `community_channels` → `discussions` → `discussion_replies` | **1:N / 1:N** | Both cascade. |
| `conversations` ↔ `users` | **N:M** via `conversation_participants` | `UNIQUE (conversation_id, user_id)`; GLOBAL conversations have no participant rows and `created_by IS NULL`. |
| `conversations` → `chat_messages` | **1:N** | `chat_messages.conversation_id` is nullable (pre-conversation rows). |
| `users` ↔ `users` | **N:M via `friends`** | Directed row, at most one per unordered pair. `REJECTED` rows are historical, `ACCEPTED` is the actual friendship. |
| `users` → `auth_refresh_tokens`, `user_2fa_recovery_codes`, `terms_acceptances` | **1:N** | All cascade. |
| `catalog_translations` | **polymorphic 1:N** | One translation per `(resource_type, resource_id, language)`; no FK. |

---

## 4. Table reference

Types below are the **final** PostgreSQL types after every migration
(`V1` → `V25`), not the original definition. `—` means nullable.

### 4.1 Identity & access

#### `roles` — V1

| Column | Type | Null | Default | Constraints |
|---|---|---|---|---|
| `id` | `uuid` | NO | `gen_random_uuid()` | **PK** |
| `name` | `varchar(50)` | NO | — | **UNIQUE** |

Seeded values: `USER`, `ADMIN` (V3; legacy `ROLE_*` merged in V6, `USER`
backfilled for all users in V23).

#### `users` — V1, V20

| Column | Type | Null | Default | Constraints |
|---|---|---|---|---|
| `id` | `uuid` | NO | `gen_random_uuid()` | **PK** |
| `email` | `varchar(255)` | YES | — | Case-insensitive unique index `uq_users_email` on `lower(email) WHERE email IS NOT NULL` |
| `password_hash` | `varchar(255)` | YES | — | |
| `display_name` | `varchar(120)` | YES | — | |
| `image` | `varchar(1024)` | YES | — | |
| `is_anonymous` | `boolean` | NO | `false` | |
| `google_id` | `varchar(255)` | YES | — | Unique index `uq_users_google_id` `WHERE google_id IS NOT NULL` |
| `two_factor_enabled` | `boolean` | NO | `false` | |
| `two_factor_secret` | `text` | YES | — | |
| `two_factor_failed_attempts` | `integer` | NO | `0` | |
| `two_factor_locked_until` | `timestamptz` | YES | — | |
| `created_at` | `timestamptz` | NO | — | Set by `AuditableEntity` |
| `updated_at` | `timestamptz` | YES | — | |

Multiple anonymous users are allowed (email may be `NULL`).

#### `user_roles` — V1 (join table)

| Column | Type | Null | Constraints |
|---|---|---|---|
| `user_id` | `uuid` | NO | **PK**, **FK** → `users(id)` ON DELETE CASCADE |
| `role_id` | `uuid` | NO | **PK**, **FK** → `roles(id)` ON DELETE CASCADE |

Index: `idx_user_roles_role (role_id)`.

#### `auth_refresh_tokens` — V15

| Column | Type | Null | Default | Constraints |
|---|---|---|---|---|
| `token_id` | `uuid` | NO | — | **PK** (no DB default; id assigned by app) |
| `user_id` | `uuid` | NO | — | **FK** → `users(id)` ON DELETE CASCADE |
| `expires_at` | `timestamptz` | NO | — | |
| `revoked_at` | `timestamptz` | YES | — | |

Indexes: `idx_auth_refresh_tokens_user_id`, `idx_auth_refresh_tokens_expires_at`.

#### `user_2fa_recovery_codes` — V20

| Column | Type | Null | Default | Constraints |
|---|---|---|---|---|
| `id` | `uuid` | NO | `gen_random_uuid()` | **PK** |
| `user_id` | `uuid` | NO | — | **FK** → `users(id)` ON DELETE CASCADE |
| `code_hash` | `varchar(64)` | NO | — | |

Unique: `uq_user_2fa_recovery_code (user_id, code_hash)`.
Index: `idx_user_2fa_recovery_codes_user_id (user_id)`.

#### `terms_acceptances` — V22

| Column | Type | Null | Default | Constraints |
|---|---|---|---|---|
| `id` | `uuid` | NO | `gen_random_uuid()` | **PK** |
| `user_id` | `uuid` | NO | — | **FK** → `users(id)` ON DELETE CASCADE |
| `terms_version` | `varchar(50)` | NO | — | |
| `accepted_at` | `timestamptz` | NO | — | |
| `ip_address` | `varchar(45)` | YES | — | IPv6-capable length |

Unique: `uq_terms_acceptances_user_version (user_id, terms_version)`.
Index: `idx_terms_acceptances_user_id`.

#### `uploaded_images` — V24

| Column | Type | Null | Default | Constraints |
|---|---|---|---|---|
| `id` | `uuid` | NO | — | **PK** (app-assigned) |
| `content_type` | `varchar(32)` | NO | — | |
| `content` | `bytea` | NO | — | Binary payload stored in-DB |
| `owner_type` | `varchar(32)` | NO | — | Polymorphic discriminator (e.g. `avatar`) |
| `owner_id` | `uuid` | NO | — | Polymorphic target, **no FK** |
| `user_id` | `uuid` | YES | — | **FK** → `users(id)` ON DELETE CASCADE |
| `created_at` | `timestamptz` | NO | `now()` | |

Unique: `uq_uploaded_images_owner (owner_type, owner_id)` — one image per owner.

### 4.2 Host catalog

#### `cities` — V1, V7

| Column | Type | Null | Default | Constraints |
|---|---|---|---|---|
| `id` | `uuid` | NO | `gen_random_uuid()` | **PK** |
| `name` | `varchar(255)` | NO | — | Index `idx_cities_name` |
| `slug` | `varchar(255)` | NO | — | **UNIQUE** `uq_cities_slug` |
| `stadium_name` | `varchar(255)` | YES | — | |
| `stadium_capacity` | `integer` | YES | — | |
| `lat` | `numeric(9,6)` | NO | — | |
| `lon` | `numeric(9,6)` | NO | — | |
| `description` | `text` | YES | — | |
| `image_url` | `varchar(255)` | YES | — | Added V7 |
| `created_at` | `timestamptz` | NO | — | |
| `updated_at` | `timestamptz` | YES | — | |

#### `hotels` — V2, V7

| Column | Type | Null | Default | Constraints |
|---|---|---|---|---|
| `id` | `uuid` | NO | `gen_random_uuid()` | **PK** |
| `city_id` | `uuid` | NO | — | **FK** → `cities(id)` |
| `name` | `varchar(255)` | NO | — | |
| `description` | `text` | YES | — | |
| `image_url` | `varchar(255)` | YES | — | |
| `latitude` | `numeric(9,6)` | NO | — | |
| `longitude` | `numeric(9,6)` | NO | — | |
| `type` | `text` | NO | — | `CHECK IN ('HOTEL','RIAD','APARTMENT','HOSTEL')` |
| `stars` | `integer` | YES | — | `CHECK stars BETWEEN 1 AND 5` |
| `price_per_night` | `numeric(12,2)` | NO | — | |
| `rating_avg` | `numeric(3,2)` | YES | — | `CHECK 0–5` (NOT NULL dropped in V7) |
| `rating_count` | `integer` | NO | `0` | `CHECK >= 0` |
| `distance_km` | `numeric(7,2)` | NO | — | |
| `distance_to_transport_km` | `numeric(7,2)` | YES | — | `CHECK >= 0` |
| `address` | `varchar(500)` | NO | — | Backfilled from `name`, then NOT NULL (V7) |
| `created_at` | `timestamptz` | NO | — | |
| `updated_at` | `timestamptz` | YES | — | |

Indexes: `idx_hotels_city_id`, `idx_hotels_city_rating (city_id, rating_avg)`.

#### `restaurants` — V2, V7

| Column | Type | Null | Default | Constraints |
|---|---|---|---|---|
| `id` | `uuid` | NO | `gen_random_uuid()` | **PK** |
| `city_id` | `uuid` | NO | — | **FK** → `cities(id)` |
| `name` | `varchar(255)` | NO | — | |
| `description` | `text` | YES | — | |
| `image_url` | `varchar(255)` | YES | — | |
| `latitude` | `numeric(9,6)` | NO | — | |
| `longitude` | `numeric(9,6)` | NO | — | |
| `cuisine` | `varchar(255)` | NO | — | `CHECK IN ('MOROCCAN','MEDITERRANEAN','SEAFOOD','INTERNATIONAL','FAST_FOOD','CAFE')` (V7) |
| `price_level` | `text` | NO | — | `CHECK IN ('BUDGET','MODERATE','PREMIUM')` (V7; `MID` renamed) |
| `rating_avg` | `numeric(3,2)` | YES | — | `CHECK 0–5` |
| `rating_count` | `integer` | NO | `0` | `CHECK >= 0` |
| `distance_km` | `numeric(7,2)` | NO | — | |
| `address` | `varchar(500)` | NO | — | Backfilled, then NOT NULL (V7) |
| `created_at` | `timestamptz` | NO | — | |
| `updated_at` | `timestamptz` | YES | — | |

Indexes: `idx_restaurants_city_id`, `idx_restaurants_city_rating (city_id, rating_avg)`.

#### `transport` — V2, V7 *(table name is singular)*

| Column | Type | Null | Default | Constraints |
|---|---|---|---|---|
| `id` | `uuid` | NO | `gen_random_uuid()` | **PK** |
| `city_id` | `uuid` | NO | — | **FK** → `cities(id)` |
| `name` | `varchar(255)` | NO | — | |
| `description` | `text` | YES | — | |
| `image_url` | `varchar(255)` | YES | — | |
| `latitude` | `numeric(9,6)` | YES | — | NOT NULL dropped in V7 |
| `longitude` | `numeric(9,6)` | YES | — | NOT NULL dropped in V7 |
| `mode` | `text` | NO | — | `CHECK IN ('TRAM','BUS','TRAIN','TAXI','WALKING')` |
| `line_name` | `varchar(255)` | YES | — | |
| `from_area` | `varchar(255)` | NO | — | |
| `to_area` | `varchar(255)` | NO | — | |
| `price` | `numeric(12,2)` | YES | — | NOT NULL dropped in V7 |
| `duration_min` | `integer` | NO | — | |
| `created_at` | `timestamptz` | NO | — | |
| `updated_at` | `timestamptz` | YES | — | |

Index: `idx_transport_city_id`.

#### `places` — V2, V7

| Column | Type | Null | Default | Constraints |
|---|---|---|---|---|
| `id` | `uuid` | NO | `gen_random_uuid()` | **PK** |
| `city_id` | `uuid` | NO | — | **FK** → `cities(id)` |
| `name` | `varchar(255)` | NO | — | |
| `description` | `text` | YES | — | |
| `image_url` | `varchar(255)` | YES | — | |
| `latitude` | `numeric(9,6)` | NO | — | |
| `longitude` | `numeric(9,6)` | NO | — | |
| `type` | `text` | NO | — | `CHECK IN ('ATTRACTION','FAN_ZONE','EVENT','STATION')` |
| `address` | `varchar(500)` | YES | — | Added V7 |
| `starts_at` | `timestamptz` | YES | — | Added V7 |
| `ends_at` | `timestamptz` | YES | — | `CHECK ends_at IS NULL OR starts_at IS NULL OR ends_at >= starts_at` |
| `created_at` | `timestamptz` | NO | — | |
| `updated_at` | `timestamptz` | YES | — | |

Indexes: `idx_places_city_id`, `idx_places_city_type (city_id, type)`.

#### `catalog_translations` — V4, V10

| Column | Type | Null | Default | Constraints |
|---|---|---|---|---|
| `id` | `uuid` | NO | `gen_random_uuid()` | **PK** |
| `resource_type` | `text` | NO | — | `CHECK IN ('CITY','HOTEL','RESTAURANT','PLACE','TRANSPORT','TEAM')` |
| `resource_id` | `uuid` | NO | — | Polymorphic target, **no FK** |
| `language` | `varchar(2)` | NO | — | `CHECK IN ('en','fr','ar')` |
| `name` | `text` | YES | — | |
| `description` | `text` | YES | — | |
| `stadium_name` | `text` | YES | — | |
| `cuisine` | `text` | YES | — | |
| `line_name` | `text` | YES | — | |
| `from_area` | `text` | YES | — | |
| `to_area` | `text` | YES | — | |
| `official_name` | `text` | YES | — | Added V10 for teams |
| `created_at` | `timestamptz` | NO | — | |
| `updated_at` | `timestamptz` | YES | — | |

Unique: `uq_catalog_translations_resource_language (resource_type, resource_id, language)`.
Check: `ck_catalog_translations_nonempty` — at least one translated field is non-null.
Index: `idx_catalog_translations_lookup (resource_type, language, resource_id)`.

### 4.3 Matches & teams

#### `teams` — V7, V8, V10

| Column | Type | Null | Default | Constraints |
|---|---|---|---|---|
| `id` | `uuid` | NO | — | **PK** (no DB default; seeded ids) |
| `name` | `varchar(255)` | NO | — | |
| `country_code` | `varchar(3)` | NO | — | **UNIQUE** `uq_teams_country_code`, `CHECK ~ '^[A-Z]{3}$'` |
| `official_name` | `varchar(255)` | NO | — | Added V10 |
| `nickname` | `varchar(255)` | YES | — | Added V10 |
| `manager` | `varchar(255)` | NO | — | Added V10 (defaulted to `'TBA'`) |
| `created_at` | `timestamptz` | NO | `now()` | |
| `updated_at` | `timestamptz` | YES | — | |

Seeded with 17 national teams in V7.

#### `matches` — V1, V7, V9

| Column | Type | Null | Default | Constraints |
|---|---|---|---|---|
| `id` | `uuid` | NO | `gen_random_uuid()` | **PK** |
| `city_id` | `uuid` | NO | — | **FK** → `cities(id)` ON DELETE CASCADE |
| `match_code` | `varchar(255)` | NO | — | **UNIQUE** `uq_matches_code` |
| `home_team` | `varchar(255)` | YES | — | Legacy display text; NOT NULL dropped in V7 |
| `away_team` | `varchar(255)` | YES | — | Legacy display text; NOT NULL dropped in V7 |
| `home_team_id` | `uuid` | YES | — | **FK** → `teams(id)` (backfilled V7/V9) |
| `away_team_id` | `uuid` | YES | — | **FK** → `teams(id)` (backfilled V7/V9) |
| `kickoff_at` | `timestamptz` | NO | — | |
| `stage` | `text` | NO | — | `CHECK IN ('GROUP_STAGE','ROUND_OF_32','ROUND_OF_16','QUARTER_FINAL','SEMI_FINAL','THIRD_PLACE','FINAL')` |
| `group_code` | `varchar(1)` | YES | — | `CHECK group_code IS NULL OR group_code BETWEEN 'A' AND 'H'` |
| `status` | `text` | NO | `'SCHEDULED'` | `CHECK IN ('SCHEDULED','ONGOING','COMPLETED','POSTPONED','CANCELLED')` |
| `home_score` | `integer` | YES | — | `CHECK` scores: both null or both `>= 0` |
| `away_score` | `integer` | YES | — | Same check |
| `created_at` | `timestamptz` | NO | — | |
| `updated_at` | `timestamptz` | YES | — | |

Indexes: `idx_matches_city`, `idx_matches_kickoff`, `idx_matches_home_team_id`,
`idx_matches_away_team_id`.

#### `players` — V10

| Column | Type | Null | Default | Constraints |
|---|---|---|---|---|
| `id` | `uuid` | NO | `gen_random_uuid()` | **PK** |
| `team_id` | `uuid` | NO | — | **FK** → `teams(id)` ON DELETE CASCADE |
| `name` | `varchar(255)` | NO | — | |
| `jersey_number` | `integer` | NO | — | `CHECK BETWEEN 1 AND 99` |
| `position` | `text` | NO | — | `CHECK IN ('FORWARD','MIDFIELDER','DEFENDER','GOALKEEPER')` |
| `goals` | `integer` | NO | `0` | `CHECK >= 0` |
| `assists` | `integer` | NO | `0` | `CHECK >= 0` |
| `yellow_cards` | `integer` | NO | `0` | `CHECK >= 0` |
| `red_cards` | `integer` | NO | `0` | `CHECK >= 0` |
| `starts` | `integer` | NO | `0` | `CHECK >= 0` |
| `minutes_played` | `integer` | NO | `0` | `CHECK >= 0` |
| `created_at` | `timestamptz` | NO | `now()` | |
| `updated_at` | `timestamptz` | YES | — | |

Unique: `uq_players_team_jersey (team_id, jersey_number)`.
Index: `idx_players_team (team_id)`.

#### `match_goals` — V10

| Column | Type | Null | Default | Constraints |
|---|---|---|---|---|
| `id` | `uuid` | NO | `gen_random_uuid()` | **PK** |
| `match_id` | `uuid` | NO | — | **FK** → `matches(id)` ON DELETE CASCADE |
| `scorer_id` | `uuid` | NO | — | **FK** → `players(id)` |
| `assist_id` | `uuid` | YES | — | **FK** → `players(id)` |
| `scoring_team_id` | `uuid` | NO | — | **FK** → `teams(id)` |
| `minute` | `integer` | NO | — | `CHECK BETWEEN 1 AND 130` |
| `added_time` | `integer` | YES | — | `CHECK BETWEEN 1 AND 30` |
| `type` | `text` | NO | — | `CHECK IN ('NORMAL','PENALTY','OWN_GOAL','FREE_KICK')` |
| `created_at` | `timestamptz` | NO | `now()` | |
| `updated_at` | `timestamptz` | YES | — | |

Index: `idx_match_goals_match (match_id)`.

#### `match_lineups` — V10

| Column | Type | Null | Default | Constraints |
|---|---|---|---|---|
| `id` | `uuid` | NO | `gen_random_uuid()` | **PK** |
| `match_id` | `uuid` | NO | — | **FK** → `matches(id)` ON DELETE CASCADE |
| `team_id` | `uuid` | NO | — | **FK** → `teams(id)` |
| `captain_id` | `uuid` | NO | — | **FK** → `players(id)` |
| `created_at` | `timestamptz` | NO | `now()` | |
| `updated_at` | `timestamptz` | YES | — | |

Unique: `uq_match_lineups_match_team (match_id, team_id)`.
Index: `idx_match_lineups_match (match_id)`.

#### `match_lineup_players` — V10 (join table)

| Column | Type | Null | Constraints |
|---|---|---|---|
| `lineup_id` | `uuid` | NO | **PK**, **FK** → `match_lineups(id)` ON DELETE CASCADE |
| `player_id` | `uuid` | NO | **PK**, **FK** → `players(id)` |

### 4.4 Trips

#### `trips` — V11

| Column | Type | Null | Default | Constraints |
|---|---|---|---|---|
| `id` | `uuid` | NO | `gen_random_uuid()` | **PK** |
| `owner_id` | `uuid` | NO | — | **FK** → `users(id)` ON DELETE CASCADE |
| `city_id` | `uuid` | NO | — | **FK** → `cities(id)` |
| `title` | `varchar(120)` | NO | — | |
| `start_date` | `date` | NO | — | |
| `end_date` | `date` | NO | — | `CHECK end_date >= start_date` |
| `created_at` | `timestamptz` | NO | — | |
| `updated_at` | `timestamptz` | YES | — | |

Indexes: `idx_trips_owner (owner_id)`, `idx_trips_owner_city (owner_id, city_id)`.

#### `trip_items` — V11

| Column | Type | Null | Default | Constraints |
|---|---|---|---|---|
| `id` | `uuid` | NO | `gen_random_uuid()` | **PK** |
| `trip_id` | `uuid` | NO | — | **FK** → `trips(id)` ON DELETE CASCADE |
| `item_type` | `text` | NO | — | `CHECK IN ('MATCH','HOTEL','RESTAURANT','PLACE','NOTE')` |
| `ref_id` | `uuid` | YES | — | Polymorphic target, **no FK** |
| `item_date` | `date` | NO | — | |
| `item_time` | `time` | YES | — | |
| `position` | `integer` | NO | — | `CHECK position >= 0` |
| `note` | `text` | YES | — | |
| `created_at` | `timestamptz` | NO | — | |
| `updated_at` | `timestamptz` | YES | — | |

Check `ck_trip_items_reference`: `NOTE` ⇒ `ref_id IS NULL`; every other type ⇒ `ref_id IS NOT NULL`.
Index: `idx_trip_items_trip_date_position (trip_id, item_date, position)`.

### 4.5 Reviews

#### `reviews` — V12

| Column | Type | Null | Default | Constraints |
|---|---|---|---|---|
| `id` | `uuid` | NO | `gen_random_uuid()` | **PK** |
| `owner_id` | `uuid` | NO | — | **FK** → `users(id)` ON DELETE CASCADE |
| `target_type` | `text` | NO | — | `CHECK IN ('CITY','MATCH','HOTEL','RESTAURANT','TRANSPORT','PLACE')` |
| `target_id` | `uuid` | NO | — | Polymorphic target, **no FK** |
| `overall_rating` | `numeric(2,1)` | NO | — | `CHECK BETWEEN 1 AND 5` |
| `location_rating` | `numeric(2,1)` | YES | — | `CHECK BETWEEN 1 AND 5` |
| `value_rating` | `numeric(2,1)` | YES | — | `CHECK BETWEEN 1 AND 5` |
| `transport_rating` | `numeric(2,1)` | YES | — | `CHECK BETWEEN 1 AND 5` |
| `comment` | `text` | YES | — | |
| `created_at` | `timestamptz` | NO | — | |
| `updated_at` | `timestamptz` | YES | — | |

Unique: `uq_reviews_owner_target (owner_id, target_type, target_id)` — one review per user per target.
Index: `idx_reviews_target (target_type, target_id)`.

> The table exists in Flyway, but there is currently no JPA entity for it.

### 4.6 Community

#### `community_channels` — V13

| Column | Type | Null | Default | Constraints |
|---|---|---|---|---|
| `id` | `uuid` | NO | `gen_random_uuid()` | **PK** |
| `name` | `varchar(80)` | NO | — | |
| `description` | `varchar(500)` | YES | — | |
| `city_id` | `uuid` | YES | — | **FK** → `cities(id)` ON DELETE CASCADE |
| `created_by` | `uuid` | NO | — | **FK** → `users(id)` |
| `created_at` | `timestamptz` | NO | — | |
| `updated_at` | `timestamptz` | YES | — | |

Unique: `uq_community_channel_name_city (name, city_id)`.

#### `community_members` — V13 (join table)

| Column | Type | Null | Constraints |
|---|---|---|---|
| `channel_id` | `uuid` | NO | **PK**, **FK** → `community_channels(id)` ON DELETE CASCADE |
| `user_id` | `uuid` | NO | **PK**, **FK** → `users(id)` ON DELETE CASCADE |
| `created_at` | `timestamptz` | NO | Join timestamp |

#### `discussions` — V13

| Column | Type | Null | Default | Constraints |
|---|---|---|---|---|
| `id` | `uuid` | NO | `gen_random_uuid()` | **PK** |
| `channel_id` | `uuid` | NO | — | **FK** → `community_channels(id)` ON DELETE CASCADE |
| `author_id` | `uuid` | NO | — | **FK** → `users(id)` ON DELETE CASCADE |
| `title` | `varchar(160)` | NO | — | |
| `body` | `text` | NO | — | |
| `created_at` | `timestamptz` | NO | — | |
| `updated_at` | `timestamptz` | YES | — | |

Index: `idx_discussions_channel_created (channel_id, created_at DESC)`.

#### `discussion_replies` — V13

| Column | Type | Null | Default | Constraints |
|---|---|---|---|---|
| `id` | `uuid` | NO | `gen_random_uuid()` | **PK** |
| `discussion_id` | `uuid` | NO | — | **FK** → `discussions(id)` ON DELETE CASCADE |
| `author_id` | `uuid` | NO | — | **FK** → `users(id)` ON DELETE CASCADE |
| `body` | `text` | NO | — | |
| `created_at` | `timestamptz` | NO | — | |
| `updated_at` | `timestamptz` | YES | — | |

Index: `idx_discussion_replies_discussion_created (discussion_id, created_at)`.

### 4.7 Chat

#### `conversations` — V17, V19

| Column | Type | Null | Default | Constraints |
|---|---|---|---|---|
| `id` | `uuid` | NO | `gen_random_uuid()` | **PK** |
| `type` | `text` | NO | `'GROUP'` | `CHECK IN ('DIRECT','GROUP','GLOBAL')` |
| `title` | `varchar(120)` | YES | — | |
| `created_by` | `uuid` | YES | — | **FK** → `users(id)` ON DELETE CASCADE; nullable only for the GLOBAL singleton |
| `created_at` | `timestamptz` | NO | — | |
| `updated_at` | `timestamptz` | YES | — | |

Partial unique index `uq_conversations_global (type) WHERE type = 'GLOBAL'`.
Index: `idx_conversations_created_by`.
Seeded: fixed id `00000000-0000-4000-8000-000000000001`, `GLOBAL / Global chat`.

#### `conversation_participants` — V17

| Column | Type | Null | Default | Constraints |
|---|---|---|---|---|
| `id` | `uuid` | NO | `gen_random_uuid()` | **PK** |
| `conversation_id` | `uuid` | NO | — | **FK** → `conversations(id)` ON DELETE CASCADE |
| `user_id` | `uuid` | NO | — | **FK** → `users(id)` ON DELETE CASCADE |
| `created_at` | `timestamptz` | NO | — | Join timestamp |
| `updated_at` | `timestamptz` | YES | — | |

Unique: `uq_conversation_participants_conversation_user (conversation_id, user_id)`.
Index: `idx_conversation_participants_user (user_id)`.

#### `chat_messages` — V14, V16, V18

| Column | Type | Null | Default | Constraints |
|---|---|---|---|---|
| `id` | `uuid` | NO | `gen_random_uuid()` | **PK** |
| `sender_id` | `uuid` | NO | — | **FK** → `users(id)` ON DELETE CASCADE (renamed from `author_id` in V16) |
| `content` | `text` | NO | — | Renamed from `body` in V16 |
| `conversation_id` | `uuid` | YES | — | **FK** → `conversations(id)` ON DELETE CASCADE; nullable for pre-V18 rows |
| `created_at` | `timestamptz` | NO | — | |
| `updated_at` | `timestamptz` | YES | — | |

Indexes: `idx_chat_messages_sender`, `idx_chat_messages_created_at`,
`idx_chat_messages_conversation_created (conversation_id, created_at)`.
The original `channel_id` column and its index were removed in V16.

### 4.8 Social

#### `friends` — V21, V25

| Column | Type | Null | Default | Constraints |
|---|---|---|---|---|
| `id` | `uuid` | NO | `gen_random_uuid()` | **PK** |
| `requester_id` | `uuid` | NO | — | **FK** → `users(id)` ON DELETE CASCADE |
| `addressee_id` | `uuid` | NO | — | **FK** → `users(id)` ON DELETE CASCADE |
| `status` | `text` | NO | `'PENDING'` | `CHECK IN ('PENDING','ACCEPTED','REJECTED')` |
| `created_at` | `timestamptz` | NO | — | |
| `updated_at` | `timestamptz` | YES | — | |

Check `ck_friends_distinct_users`: `requester_id <> addressee_id`.
Unique index `uq_friends_pair` on `(least(requester_id, addressee_id), greatest(requester_id, addressee_id))`
— one row per unordered pair regardless of direction.
Indexes: `idx_friends_requester`, `idx_friends_addressee`.

---

## 5. Polymorphic references (no FK)

| Table | Columns | Allowed targets | Enforced by |
|---|---|---|---|
| `catalog_translations` | `resource_type` + `resource_id` | `CITY`, `HOTEL`, `RESTAURANT`, `PLACE`, `TRANSPORT`, `TEAM` | service layer |
| `trip_items` | `item_type` + `ref_id` | `MATCH`, `HOTEL`, `RESTAURANT`, `PLACE` (or `NOTE` with null ref) | CHECK + service layer |
| `reviews` | `target_type` + `target_id` | `CITY`, `MATCH`, `HOTEL`, `RESTAURANT`, `TRANSPORT`, `PLACE` | service layer |
| `uploaded_images` | `owner_type` + `owner_id` | any owner discriminator (e.g. `avatar`) | service layer |

---

## 6. Flyway provenance

| Version | Migration | Schema effect |
|---|---|---|
| V1 | `create_core_schema` | `roles`, `users`, `user_roles`, `cities`, `matches` |
| V2 | `create_catalog_schema` | `hotels`, `restaurants`, `transport`, `places` |
| V3 | `seed_demo_data` | Seeds 2 roles, 6 cities, 12 matches, 30 hotels, 30 restaurants, 18 transport, 24 places |
| V4 | `create_catalog_translations` | `catalog_translations` |
| V5 | `seed_demo_catalog_translations` | Seed translations (en/fr/ar) |
| V6 | `normalize_role_names` | Data fix: `ROLE_USER`/`ROLE_ADMIN` → `USER`/`ADMIN` |
| V7 | `evolve_catalog_contract` | `teams`; `cities.image_url`; match team refs + result fields; catalog `address`/`rating_count`; enum updates |
| V8 | `align_team_country_code_type` | `teams.country_code` → `varchar(3)` |
| V9 | `backfill_team_references_by_country_code` | Backfills `matches.home_team_id`/`away_team_id` |
| V10 | `add_match_details_catalog` | `players`, `match_goals`, `match_lineups`, `match_lineup_players`; team details; TEAM translation type |
| V11 | `create_trips_schema` | `trips`, `trip_items` |
| V12 | `create_reviews_community_chat_schema` | `reviews` (name is broader than contents) |
| V13 | `create_community_schema` | `community_channels`, `community_members`, `discussions`, `discussion_replies` |
| V14 | `create_chat_schema` | `chat_messages` (channel-scoped) |
| V15 | `create_auth_refresh_tokens` | `auth_refresh_tokens` |
| V16 | `align_chat_messages_with_chat_model` | Drops `chat_messages.channel_id`; renames `author_id`→`sender_id`, `body`→`content` |
| V17 | `create_conversations_schema` | `conversations`, `conversation_participants` |
| V18 | `link_chat_messages_to_conversations` | `chat_messages.conversation_id` |
| V19 | `create_global_chat_conversation` | `GLOBAL` type, nullable `created_by`, partial unique index, seeded singleton |
| V20 | `add_google_and_two_factor_auth` | `users` auth columns; `user_2fa_recovery_codes` |
| V21 | `create_friends_schema` | `friends` |
| V22 | `create_terms_acceptances` | `terms_acceptances` |
| V23 | `assign_user_role_to_existing_users` | Data fix: ensures `USER` role for every user |
| V24 | `create_uploaded_images` | `uploaded_images` |
| V25 | `add_rejected_friend_request_status` | Adds `REJECTED` to `friends.status` |

---

## 7. Conventions worth noting

- **`transport` is singular**; all other application tables are plural.
- Enum columns are `TEXT` + `CHECK`, so adding a value requires a new migration
  that drops and re-adds the constraint (as V7, V19 and V25 do).
- `created_at`/`updated_at` are application-managed through
  `shared/entity/AuditableEntity` (except the non-`AuditableEntity` tables
  `terms_acceptances`, `auth_refresh_tokens`, `uploaded_images`,
  `match_lineup_players`, `community_members`, `user_roles`,
  `user_2fa_recovery_codes`, which declare only the timestamps they need).
- Catalog rows (`hotels`, `restaurants`, `transport`, `places`) use the default
  `NO ACTION` on `cities`, while `matches`, trips' city links and channels are
  either cascading or restricted as noted above.
- No PostgreSQL enum types, no triggers, no views, no stored procedures are
  defined by the migrations.
