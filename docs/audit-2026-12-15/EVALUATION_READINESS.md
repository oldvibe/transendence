# Evaluation readiness

Date: 2026-12-15. Finding IDs refer to [`AUDIT_AND_FIXES.md`](AUDIT_AND_FIXES.md).

> **The subject and correction PDFs were not available.** They are not in the repository and were not attached. This page says whether each feature works, not whether it meets the official wording. Compare every row with the PDF before the evaluation.

## Modules

Module names, types and points come from the README.

| Module | Type | Points | Subject criteria | Code evidence | Demo or test evidence | Status | Remaining work |
|---|---|---|---|---|---|---|---|
| Frontend and backend framework | Major | 2 | Not checked | Angular 21, Spring Boot 4 | Both build and run | VERIFIED AGAINST AVAILABLE EVIDENCE | Write the reasons for the choice in the README |
| WebSockets | Major | 2 | Not checked | `modules/chat`, `global-chat` | Two clients chat live; access rules tested | VERIFIED AGAINST AVAILABLE EVIDENCE | None found |
| User interaction | Major | 2 | Not checked | `modules/chat`, `modules/friend` | Chat, profile view and friend request in Chrome | VERIFIED AGAINST AVAILABLE EVIDENCE | Check whether the PDF asks for private messages; the app only has a global chat |
| User management | Major | 2 | Not checked | `modules/user`, `features/account` | Email, password and deletion work in Chrome after F1–F4 | VERIFIED AGAINST AVAILABLE EVIDENCE | Commit the fixes; without them, two of these actions fail |
| Advanced permissions | Major | 2 | Not checked | `modules/admin`, `features/admin` | Role change, disable, enable, delete and moderation in Chrome | VERIFIED AGAINST AVAILABLE EVIDENCE | None found |
| ORM | Minor | 1 | Not checked | JPA entities, 30 Flyway migrations | PostgreSQL tests | VERIFIED AGAINST AVAILABLE EVIDENCE | None found |
| Multiple languages | Minor | 1 | Not checked | `public/i18n` | 916 keys each in en, fr and ar, none missing | VERIFIED AGAINST AVAILABLE EVIDENCE | Native review of the Arabic and French text |
| Right-to-left | Minor | 1 | Not checked | `LanguageService` | 26 routes at 3 widths in Arabic | VERIFIED AGAINST AVAILABLE EVIDENCE | None found |
| Advanced search | Minor | 1 | Not checked | Catalog specifications | Filters, sorting, paging and invalid input | VERIFIED AGAINST AVAILABLE EVIDENCE | None found |
| Two-factor authentication | Minor | 1 | Not checked | `TwoFactorService` | Setup, sign-in, recovery code and lockout | VERIFIED AGAINST AVAILABLE EVIDENCE | Set `APP_2FA_ENCRYPTION_KEY` on the demo machine |
| Design system | Minor | 1 | Not checked | `shared/components` | Not counted against a criterion | IMPLEMENTED BUT NOT FULLY VERIFIED | Prepare a page or list that shows the components |
| Google sign-in | Minor | 1 | Not checked | `GoogleIdentityService` | Not run in this audit: it needs a Google client ID | IMPLEMENTED BUT NOT FULLY VERIFIED | Test it on the demo machine |

## Points

| | Points |
|---|---|
| Claimed in the README | 17 |
| Features that worked in this audit | 15 |
| With Google sign-in and the design system | 17 |
| Required | 14 |

The evaluator decides the points. On the 15 that worked, the margin is **one point**: losing any major module gives 13. Google sign-in and the design system are therefore the safety margin, so prepare both.

## Before the evaluation

| Priority | Task | Who (documented or suggested) |
|---|---|---|
| P0 | Compare the table above with the subject PDF | Whole team |
| P0 | Finish the README: 42 logins on the first line, roles, individual contributions, AI use, reasons for the stack | Each member |
| P0 | Review and commit the fixes, then check that CI passes | Owners of each area |
| P1 | Test Google sign-in and 2FA on the demo machine | Ossama, Mohamed |
| P1 | Decide on S1 and S2; an evaluator may ask about both | Ossama |
| P1 | Publish PostgreSQL on localhost only (S4) | El Hassane |
| P1 | Approve the legal text, and settle photo rights | Whole team |
| P2 | Prepare the design system demo | Mohamed |
| P2 | Update the API documents (O7) | Suggested: Ossama |

## Readiness

| Area | Rating | Why |
|---|---|---|
| Functional | CONDITIONALLY READY | The main journeys pass, with the uncommitted fixes. Google sign-in was not tested. |
| Security | CONDITIONALLY READY | Enough for a supervised demo. S1 and S2 must be fixed before real users. |
| Evaluation | CONDITIONALLY READY | 15 points of features work, but the official criteria were not available and the README still has TODOs. |
| Production | NOT READY | Development server and profile, default database password, no login limit, no email verification, no backup or monitoring evidence. |
