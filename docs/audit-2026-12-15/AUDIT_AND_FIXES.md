# Audit and fixes

Date: 2026-12-15. Branch `dev`. The audit started at `ea38283`; `dd24196` (LAN access) was committed by the team during the audit and is included in the final state. The fixes were committed on `dev` after the audit.

Commands and results are in [`TEST_RESULTS.md`](TEST_RESULTS.md). Module status is in [`EVALUATION_READINESS.md`](EVALUATION_READINESS.md).

No migration, API route or dependency was changed. Two frontend request fields were renamed to match what the backend already expected. Login now answers `INVALID_CREDENTIALS` in place of `USER_NOT_FOUND`, `WRONG_PASSWORD` and `USE_GOOGLE_LOGIN`.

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

New tests: `AccountSecurityIntegrationTest`, `account-forms.spec.ts`, and additions to `GlobalChatWebSocketIntegrationTest`, `GlobalExceptionHandlerTest` and `auth.service.spec.ts`. F11, F14 and F15 have no automated test. F11 and F14 were checked in Chrome. F15 was not checked at runtime. For F12, the security page was checked in Chrome with a simulated Google account. It now offers two-factor authentication too.

## Security findings

S1 to S4 were fixed after the first version of this report.

| ID | Level | Finding | Status |
|---|---|---|---|
| S1 | High | **Account takeover before sign-up.** Someone could register a victim's email first and keep access after the victim signed in with Google, because registration does not verify the email. | **Fixed.** Linking Google removes the old password and ends its sessions (`AuthService.googleLogin`). |
| S2 | Medium | **No limit on login attempts.** | **Fixed.** `LoginAttemptLimiter` allows five wrong passwords per email and address, then answers 429 for up to five minutes. |
| S3 | Medium | **Login told which emails have an account.** | **Fixed for login.** Every refusal gives the same message and takes the same time. Registration still says when an email is taken. |
| S4 | Medium | **PostgreSQL was open to the whole network**, with a known default password. | **Fixed** in `docker-compose.yml`: this machine only. It applies when the stack is started again. |
| S5 | Low | The Content-Security-Policy only limits images. There is no `frame-ancestors` and no HSTS on the pages. | Open. Add `frame-ancestors 'none'`, then test Google sign-in. |
| S6 | Low | `npm audit --omit=dev` reports `@angular/router` as high. All three advisories concern server-side rendering, which this app does not use. | Open. Update Angular to the next patch release. |

What these fixes do not cover:

- **S1:** accounts that were linked to Google before the fix keep their password. If the first person also turned on two-factor authentication, the real owner cannot finish signing in, and an admin has to delete the account.
- **S2:** counts are kept in memory and restart with the server. One address can still try a few passwords on many accounts. If Docker hides the real client addresses, someone on the network can block an email for up to five minutes; Google sign-in still works then.
- **S3:** hiding this at registration needs email verification, and so a mail service.
- **S4:** the default password `atlas` is still used when `.env` sets none.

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
| O7 | P3 | `api-final-contract.md`, `api-conventions.md` and parts of `google-auth-and-2fa.md` are behind the code. They need `PASSWORD_TOO_LONG` and the end of other sessions after a password change. |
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
