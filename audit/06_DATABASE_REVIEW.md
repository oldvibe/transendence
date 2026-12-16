# Database and migrations

Snapshot: 2026-12-15, local `dev` HEAD `786f6cc`, plus uncommitted fixes in this audit. Earlier audit: `docs/audit-2026-12-15/`. This report covers reviewed paths and executed checks, not every line or threat.

Migrations V1–V32 are present; `application.yml` configures Hibernate schema validation. Baseline backend verify passed with Testcontainers, including migration tests. `TripRepository` scopes reads by owner and uses a pessimistic lock for updates. No migration or real data was changed in this pass. Exact current query counts, live schema parity, and backup/restore were not independently measured.

## Third pass, 2026-12-16

V1 to V32 applied on an empty PostgreSQL 17 with schema validation on. No migration was added or changed, and the team's database was not touched. Upgrading a real database and restoring a backup were not tested.
