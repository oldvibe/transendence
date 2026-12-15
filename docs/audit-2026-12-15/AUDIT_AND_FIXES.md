# Audit and fixes

Date: 2026-12-15. Branch `dev`. The audit started at `ea38283`; `dd24196` (LAN access) was committed by the team during the audit and is included in the final state. The fixes were committed on `dev` after the audit.

Commands and results are in [`TEST_RESULTS.md`](TEST_RESULTS.md). Module status is in [`EVALUATION_READINESS.md`](EVALUATION_READINESS.md).

No migration, API route or dependency was changed. Two frontend request fields were renamed to match what the backend already expected.

## Fixed

P1 breaks a main user action. P2 is a security gap or a server error that a user can trigger. P3 is minor.

| ID | Level | Problem and root cause | Fix |
|---|---|---|---|
| F1 | P1 | Changing the email always failed with 400. The frontend sent `newEmail`; the API reads `email`. | `auth.models.ts`, `change-email.ts`. The page also reloads the user, so the new email shows. |
| F2 | P1 | Deleting an account always failed with 401. The frontend sent `currentPassword`; the API reads `password`. | `auth.models.ts`, `delete-account.ts` |
| F3 | P1 | One wrong current password signed the user out. The interceptor treated every 401 as an expired session. | `auth.interceptor.ts`: `WRONG_PASSWORD` keeps the session |
| F4 | P1 | The change email, change password and delete account forms never showed server errors. The delete form also stayed locked after an error. | The three components and templates |
| F5 | P2 | A password over 72 bytes gave 500 on registration and password change. BCrypt refuses longer input, and the DTO allowed 128 characters. | New `PasswordRules`, error code `PASSWORD_TOO_LONG` (400), texts in en/fr/ar |
| F6 | P2 | An email over 255 characters gave 500 (column limit). | `@Size(max = 255)` in `RegisterRequest` and `ChangeEmailRequest` |
| F7 | P2 security | The two-factor attempt limit could be bypassed with parallel requests: 14 of 60 wrong codes were checked, and the limit is 5. The user was read without a lock first, so the later locked read returned old data. | `AuthService.verifyTwoFactor` locks on the first read |
| F8 | P2 security | A disabled account could keep posting in the chat over a connection that was already open. Only HTTP requests checked the account. | `SessionStompAuthenticationInterceptor` checks the account on each SEND and SUBSCRIBE |
| F9 | P2 security | Changing the password left other devices signed in. | `EnabledAccountSessionFilter` ends sessions that hold the old password hash; `UserController` keeps the current one under a new session id. Open chat connections and unfinished 2FA sign-ins that used the old password are refused too. A chat connection that only listens stays open until that browser makes a request; it receives only the public chat. |
| F10 | P2 | Simultaneous friend requests gave 500 (unique index). | `GlobalExceptionHandler` answers 409 for duplicates only; other integrity errors stay 500 |
| F11 | P2 | The message after turning 2FA on or off showed the raw translation key. | `two-factor-settings.ts` |
| F12 | P2 | Google-only accounts saw an empty security page, and the delete form asked them for a password they do not have. | `account.html`, `delete-account.*` |
| F13 | P3 | "Your session has expired" was never shown, because the reason was erased right after it was set. | `auth.service.ts` |
| F14 | P3 | The community page scrolled sideways by 21 px in French at 375 px wide. | `global-chat.scss` |
| F15 | P3 | The English "not found" message lost its apostrophes ("couldnt"). | `i18n/messages.properties` |

New tests: `AccountSecurityIntegrationTest`, `account-forms.spec.ts`, and additions to `GlobalChatWebSocketIntegrationTest`, `GlobalExceptionHandlerTest` and `auth.service.spec.ts`. F11, F14 and F15 have no automated test. F11 and F14 were checked in Chrome. F15 was not checked at runtime. For F12, the delete form has a test, but the new text on the security page was not seen in a browser, because that needs a Google account.

## Open security findings

These were not changed because they alter product behaviour or touch deployment files the team was editing.

| ID | Level | Finding | Confidence | Proposal and impact |
|---|---|---|---|---|
| S1 | High | **Account takeover before sign-up.** Registration does not verify the email. Google sign-in then links to an existing account with the same email (`AuthService.java:128-135`). Someone who registers a victim's email first keeps password access after the victim signs in with Google. | Confirmed by reading the code; not run, because it needs a real Google client | When Google links to a password account, remove the old password and end its sessions. Users who used both methods would have to set a password again, and there is no password reset today. The alternative is email verification, which needs a mail service. |
| S2 | Medium | **No limit on login attempts.** 31 wrong passwords in a row were all checked. | Confirmed at runtime | Limit by account and IP and answer 429. A limit by account alone lets anyone lock a user out. |
| S3 | Medium | **Login tells which emails exist** (`USER_NOT_FOUND`, `WRONG_PASSWORD`, `USE_GOOGLE_LOGIN`, `ACCOUNT_DISABLED`, `AuthService.java:93-104`). | Confirmed at runtime | One generic message. This changes the API contract and the translations. |
| S4 | Medium | **PostgreSQL is published on every network interface** with the default password `atlas` if `.env` does not set another (`docker-compose.yml:13-16`). | Confirmed in the file | Use `"127.0.0.1:${POSTGRES_PORT:-5431}:5432"`. This matters more now that LAN access exists. |
| S5 | Low | The Content-Security-Policy only limits images. There is no `frame-ancestors` and no HSTS on the pages. | Confirmed in `Caddyfile` | Add `frame-ancestors 'none'`, then test Google sign-in |
| S6 | Low | `npm audit --omit=dev` reports `@angular/router` as high. All three advisories concern server-side rendering, which this app does not use. | Version affected, path not reachable | Update Angular to the next patch release |

Checked and working: CSRF protection, trip ownership, admin-only routes, upload checks, WebSocket origin and topic rules, single-use recovery codes, HTML escaping in the chat. The `.env` file found in old Git history held only port numbers. This is not a full penetration test.

## Open non-security findings

| ID | Level | Finding |
|---|---|---|
| O1 | P2 | Compose runs the Angular development server and the `dev` profile with SQL logging. Fine for a local demo, not for production. |
| O2 | P2 | `make clean` deletes the database volume. Do not run it before the demo. |
| O3 | P3 | An upload over the size limit returns 413 without the standard error format. |
| O4 | P3 | A profile update accepts a one-letter display name; registration does not. |
| O5 | P3 | The admin user search treats `%` and `_` as wildcards. |
| O6 | P3 | `ConversationService` and `MessageService` have no controller, and `/app/test` is a leftover WebSocket endpoint. Ask their authors before removing them. |
| O7 | P3 | `api-final-contract.md`, `api-conventions.md` and `google-auth-and-2fa.md` are behind the code. They need `PASSWORD_TOO_LONG` and the end of other sessions after a password change. |
| O8 | P3 | The first download is 980 kB; the build warns above 500 kB. Three style files are slightly over 4 kB, one of them since F14. |

## Ownership

| Area | Documented owner | Source |
|---|---|---|
| Frontend foundation, sign-in and account pages (F1–F4, F11–F13) | Mohamed | README |
| Authentication, users, admin API (F5–F9, S1–S3) | Ossama | README |
| Community, trips and admin pages (F14) | Yahya | README |
| Chat and friends API (F8, F10), infrastructure (S4, S5, O1) | El Hassane | README |
| Catalog, trips API, community channels | Yasyn (M3) | README |

Suggested only: each owner reviews the fixes in their area before the commit, because they will have to explain them.

### M3 / catalog

No new catalog defect was found. The six cities, 12 sample matches, 38 hotels, 34 restaurants, 30 places and 10 transport entries load, and filters, sorting, paging and invalid input behave as documented. Open data questions (photo rights, hotel prices, sample fixtures) are in [`../data-quality/08_REMAINING_DATA_ISSUES.md`](../data-quality/08_REMAINING_DATA_ISSUES.md).
