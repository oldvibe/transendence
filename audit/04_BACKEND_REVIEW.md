# Backend review

Snapshot: 2026-12-15, local `dev` HEAD `786f6cc`, plus uncommitted fixes in this audit. Earlier audit: `docs/audit-2026-12-15/`. This report covers reviewed paths and executed checks, not every line or threat.

Registration input and controller validation were inspected and adjusted for REG-01. The baseline Maven verify passed 337 tests, including isolated PostgreSQL/Testcontainers-backed suites. After the fix `AuthControllerTest` passed 13 tests. `SecurityConfig`, catalog routes, selected user/trip code and previous findings were inspected; this does not represent an exhaustive review of all 201 application classes.

## Third pass, 2026-12-16

All main classes were read. Transactions, locks and ownership checks on trips, friends and admin actions were sound. API error handling changed as described in `03` (API-01).

PERF-01 (P3): community lists make extra queries per row for membership and replies. Pages hold 20 rows at most, so it was not changed. Query times were not measured.
