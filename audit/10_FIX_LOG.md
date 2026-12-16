# Fix log

Snapshot: 2026-12-15, local `dev` HEAD `786f6cc`, plus uncommitted fixes in this audit. Earlier audit: `docs/audit-2026-12-15/`. This report covers reviewed paths and executed checks, not every line or threat.

REG-01: `RegisterRequest.java` normalizes displayName before Bean Validation; `register.ts` and `form.validators.ts` use trimmed minimum validation. `AuthControllerTest` and `register.spec.ts` add boundary coverage. Tests: 13 backend targeted and 172 frontend tests passed. No migration, API shape, dependency version or deployment change.

## Second pass, 2026-12-15

DEP-01, DEP-02, SEC-01, FE-01, FE-02, ACC-01 and ADM-01 as described in `02` and `03`. Four of them have tests that failed before the fix: `catalog.spec.ts`, `account.spec.ts`, `UserControllerTest`, `AdminIntegrationTest`. SEC-01 and FE-02 were checked in Chrome. Two logo texts with typos were corrected. `api-conventions.md`, `api-final-contract.md` and one README row now match the code. No migration.

API change: `PATCH /api/v1/users/me` now answers 400 for a name under 3 characters. Before, a short name was saved and a blank one was ignored.

## Third pass, 2026-12-16

SEC-04, GOOG-01, CHAT-01, API-01 and FE-03, described in `02` and `03`. No migration or dependency change.

API changes: unsupported `Accept` is 406 instead of 401; an unreadable upload is 400 instead of 500.

Tests that failed before and pass now: `GlobalChatWebSocketIntegrationTest` (3), `GlobalExceptionHandlerTest` (3), `OnlineUserServiceTest` (1), `AccountSecurityIntegrationTest` (1), `account.spec.ts` (5). The three chat tests were also run again with only the fix switched off: all three failed.
