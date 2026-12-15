# Test results

Date: 2026-12-15. Finding IDs refer to [`AUDIT_AND_FIXES.md`](AUDIT_AND_FIXES.md).

Tests ran on copies of the code and on a separate stack (`https://localhost:14200`) with its own temporary database and made-up users. That stack has been removed. The team's stack only received read-only requests.

## Before and after

| Check | Before (`ea38283`) | After |
|---|---|---|
| Backend `./mvnw -B -ntp verify` | 339 passed | **357 passed**, 0 failed, 0 skipped |
| Frontend `npm test -- --watch=false --headless` | 131 passed | **139 passed**, 0 failed |
| Frontend `npm run build` | Passed with size warnings | Passed with size warnings |
| 60 parallel wrong 2FA codes, limit 5 | 14 checked | 5 checked, 55 refused |
| Simultaneous friend requests | Some answered 500 | One 201, the others 409 |
| Password over 72 bytes, email over 255 characters | 500 | 400 |
| Message sent after the account is disabled | Saved and broadcast | Refused, connection closed |
| Other session after a password change | Still signed in | Signed out |

The backend suite failed twice for reasons outside the code: the first baseline run could not bind a Docker port, and one later run could not start its database context (132 errors). The second cause was not identified; the same code passed on the next run. The table shows complete passing runs.

## Other checks

| Check | Result | What it does not show |
|---|---|---|
| New tests run before the fix | 5 of 6 backend and 7 of 7 frontend tests failed for the expected reason | The sixth backend test (friend requests) was wrong: its test database has no unique index. It was replaced by a unit test, and the race was checked on the real schema. |
| Flyway on an empty database, V27 → V30 and V29 → V30 | Passed (`FreshMigrationTest`) | An upgrade of the team's real data |
| 26 routes × 3 widths × en/fr/ar in Chrome (234 page loads) | No sideways scroll, raw key, broken image or unlabelled field after F14 | Screen readers, real phones, Firefox, Safari |
| Account forms in Chrome | Email, password and deletion work; a wrong password shows an error and keeps the session | |
| Journeys in Chrome | Register, 2FA, trip creation, chat between two users, friend request, expired session, admin panel | Adding an item to a trip was tested through the API only |
| Team stack, read-only | Pages and public API answer 200; `/users/me` without a session answers 401; the running backend contains the fixes | |
| Translations | 916 keys per language, none missing | Quality of the wording |
| `npm audit --omit=dev` | 1 high package, see S6 | |
| Follow-up to F9 (session id, chat, unfinished 2FA) | 3 tests failed before the change and pass after it | The password change was checked again in Chrome; the other journeys were not repeated |
| S1 to S3 | 4 tests failed before the change and pass after it. Messages checked in Chrome in en/fr/ar. A forged `X-Forwarded-For` does not bypass the limit. | The limit was tested from one machine |
| S4 | With the new port setting, PostgreSQL answers on localhost and not on the network address | The running stack keeps the old setting until it is started again |
| `git diff --check`, conflict markers | Clean | |

## Not run

- The real Google sign-in window, which needs a person with a Google account.
- The GitHub CI run. The same build and test commands passed locally; `make up` and `make clean` were not run, because `make clean` deletes the database.
- Load tests and a backup or restore.
