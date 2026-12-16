# Executive summary

Snapshot: 2026-12-15, local `dev` HEAD `786f6cc`, plus uncommitted fixes in this audit. Earlier audit: `docs/audit-2026-12-15/`. This report covers reviewed paths and executed checks, not every line or threat.

Baseline backend verify passed 337 tests. After the registration fix the targeted backend controller suite passed 13 tests; frontend suite passed 172 tests, and production build passed with warnings. Public catalog read endpoints returned 200 and anonymous trips/admin returned 401 on the already-running stack. That stack was not rebuilt with this audit's changes.

One functional bug was fixed: whitespace around a short registration name let the raw name pass the minimum while a shorter trimmed value was stored. One direct npm audit package remains high, with three SSR-specific advisories; application-specific exploitability has not been established. An Angular patch upgrade hit npm peer-resolution errors; no dependency or lockfile change was made. The home partition is full. Subject and correction PDFs were not available in this environment.

## Second pass, 2026-12-15

Where this section and the text above disagree, this section is the current state.

- The Angular update is done: 21.2.23 → 21.2.27, without `--force` or `--legacy-peer-deps`. `npm audit --omit=dev` reports 0.
- Five more defects were fixed: FE-01, FE-02, ACC-01, ADM-01, SEC-01 (see `03` and `10`).
- Full suites after all fixes: 339 backend and 175 frontend tests passed.
- The authenticated journeys left open above were run on a separate stack with an empty database: 157 API checks and 88 browser checks.
- Still open: the official PDFs, a real Google sign-in, GitHub CI for this change, and the production setup.

## Third pass, 2026-12-16

- No P0 or P1 found in the reviewed code.
- Five defects fixed: SEC-04, GOOG-01, CHAT-01, API-01, FE-03. Each has a test that failed before the fix.
- Backend 347 tests, frontend 193, all passing. 157 API checks and 14 browser checks passed on a separate stack.
- No migration, no new dependency, no removed feature.
- One suspected bug was rejected after checking (TIME-01 in `03`).
- Open: SEC-02, SEC-03, SEC-05 to SEC-07, PERF-01, OPS-01. All P2 or P3; see `13`.
