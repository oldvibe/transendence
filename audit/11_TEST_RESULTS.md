# Test results

Snapshot: 2026-12-15, local `dev` HEAD `786f6cc`, plus uncommitted fixes in this audit. Earlier audit: `docs/audit-2026-12-15/`. This report covers reviewed paths and executed checks, not every line or threat.

| Check | Result | Scope |
|---|---|---|
| `MAVEN_USER_HOME=/tmp/atlasmatch-maven ./mvnw -B -ntp verify` | 337 passed | Baseline before REG-01, with network/Docker access |
| `... ./mvnw -B -ntp test -Dtest=AuthControllerTest` | 13 passed | After fix; targeted only |
| `npm test -- --watch=false` | 172 passed | After fix |
| `npm run build` | Passed with bundle/style/CommonJS warnings | After fix; network access needed for Google Fonts |
| localhost HTTPS HTTP GET | 200 for home, login/register paths, cities/matches and catalog endpoints | HTTP response only, not proof of browser rendering or successful auth |
| anonymous GET trips/admin users | 401 | Does not prove all ownership or role policies |
| `npm audit --omit=dev` | 1 high package, 3 SSR advisories | Applicability unverified; no Maven scan |

Initial sandbox Maven/font downloads failed due network access; outside-sandbox Maven URL returned HTTP 200 and reruns succeeded. Angular update attempt first hit home disk ENOSPC; with `/tmp` cache npm reported peer-resolution conflict. No clean install after attempted upgrade; lock and installed Angular remain 21.2.23. Full backend suite not rerun after REG-01. No current end-to-end authenticated journey, external Google sign-in, CI run or load test.

## Second pass, 2026-12-15

| Check | Result | What it does not prove |
|---|---|---|
| `./mvnw -B -ntp verify` | 339 passed | |
| `npm ci`, `npm test -- --watch=false --headless` | 175 passed | |
| `npm run build` | Passed, size warnings (504 kB, limit 1 MB) | |
| Flyway on an empty PostgreSQL 17 | V1 to V32 applied, schema validated | Upgrade of a real database |
| API journeys with two users and an admin | 157 passed | Load |
| Chrome: register, login, live chat and presence between two users, trip, 2FA recovery code, admin | Passed | Real Google sign-in |
| Chrome: 11 pages in en, fr and ar at 375 and 768 px | No sideways scroll, no raw translation key, correct direction | Quality of the translations, Firefox, Safari |
| `docker compose config -q`, `git diff --check` | Passed | `make` from a fresh clone: not run, the disk has 2 GB left |

The separate stack used the built jar, `ng serve` and the repository's Caddy rules on other ports, with synthetic accounts. It was removed afterwards. The team's own database was not used.

## Third pass, 2026-12-16

| Check | Before | After |
|---|---|---|
| `./mvnw verify` | 338 passed | 347 passed |
| `npm test` (Node 20 and 22) | 188 passed | 193 passed |
| `npm run build` | Passed, warnings | Passed, same warnings |
| API journeys | 157 passed | 157 passed |
| Chrome: chat and photo checks | Not run | 14 passed |
| `npm audit --omit=dev` | Not run | 0 |

Twice the Node 20 test run stopped before any test ("Worker exited unexpectedly"). It passed after a leftover folder was removed from the temporary copy; the exact cause was not established.

Not run: GitHub CI for these changes, real Google sign-in, `make` on an empty volume, Firefox and Safari, load tests.
