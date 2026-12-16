# Remaining tasks

Snapshot: 2026-12-15, local `dev` HEAD `786f6cc`, plus uncommitted fixes in this audit. Earlier audit: `docs/audit-2026-12-15/`. This report covers reviewed paths and executed checks, not every line or threat.

1. P1 — Resolve Angular 21 peer dependency upgrade in an isolated copy; verify SSR applicability and rerun npm audit, frontend tests/build and browser journeys. Suggested owner: frontend.
2. P1 — Free space or move npm cache after reviewing home storage; do not remove user files blindly. Suggested owner: machine owner.
3. P1 — Obtain official subject/correction and demonstrate claimed modules, real Google login, 2FA, trip-item and two-user chat on an isolated environment. Suggested owner: whole team.
4. P2 — Full backend verify after REG-01, authenticated browser regression, localization and accessibility checks; current full backend result predates the fix.
5. P2 — Investigate production build warnings, deployment profile, HTTPS certificate trust and Google Fonts build-time network dependency.
6. P2 — Compare previous audit open items with current follow-up rather than assuming the previous report remains current.

These are suggested roles; confirm responsibilities with the team.

## Second pass, 2026-12-15

Done from the list above: 1 (Angular), 4 (backend rerun, browser journeys). Suggested owners:

| Priority | Task | Owner | Done when |
|---|---|---|---|
| P1 | Finish the README `TODO`s | Each member | `grep TODO README.md` is empty |
| P1 | Compare the modules with the subject PDF | Team | Each module has its criterion and a demo step |
| P1 | Real Google sign-in on the demo machine | Ossama, Mohamed | New account, and account with 2FA, both sign in |
| P1 | Free disk space, then `make` from a fresh clone | El Hassane | The site opens at https://localhost:4200 |
| P1 | Co-review of V32 | Flyway coordinator (M1) | Approved |
| P2 | Review the changed login, catalog, navbar and admin search code | Mohamed, Ossama | Approved |
| P2 | Serve a built frontend instead of `ng serve`, with the `prod` profile | El Hassane | `make` runs without Vite |
| P3 | SEC-02 to SEC-05 | Ossama, El Hassane | Fixed or accepted |

## Third pass, 2026-12-16

This list replaces the ones above.

| Priority | Task | Suggested owner | Done when |
|---|---|---|---|
| P1 | Real Google sign-in on the demo machine | Auth | A new account and one with 2FA sign in |
| P1 | `make` from a fresh clone, with free disk space | Infrastructure | The site opens |
| P1 | Check GitHub CI after the push | Whoever pushes | Green |
| P2 | Review this pass (chat, auth, admin, account) | Their owners | Approved |
| P2 | OPS-01: built frontend, health checks, site request in CI | Infrastructure | CI fails when the site does not answer |
| P3 | SEC-02, SEC-03, SEC-05, SEC-06, SEC-07 | Auth, chat, media | Fixed or accepted |
| P3 | PERF-01 | Community | Query count measured |
