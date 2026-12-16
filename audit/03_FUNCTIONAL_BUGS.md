# Functional bugs

Snapshot: 2026-12-15, local `dev` HEAD `786f6cc`, plus uncommitted fixes in this audit. Earlier audit: `docs/audit-2026-12-15/`. This report covers reviewed paths and executed checks, not every line or threat.

- REG-01 (P2, confirmed/fixed, targeted verification passed): registration validated the untrimmed display name with a 3-character minimum, then `AuthService.register` trimmed before persistence; `" a "` could become a one-character name. `RegisterRequest` now trims before Bean Validation, and the Angular registration form checks trimmed minimum length. `AuthControllerTest` and `register.spec.ts` cover short and valid padded names. Full browser registration with the changed backend has not been executed.
- Previous open issues must be compared to current code and the merged follow-up; see the historical report rather than treating it as current status.

## Second pass, 2026-12-15

| ID | Priority | Problem | Cause | Fix |
|---|---|---|---|---|
| FE-01 | P1 | Restaurants could no longer be searched by name, although the README claims search. | `42bbb69` replaced the restaurants page with the shared catalog, which had no search box. | `catalog.ts`, `catalog.html`: the box is back for restaurants, the only endpoint with `search`. |
| FE-02 | P2 | The logo was black on the dark theme, so almost invisible. | `logo.svg` has a fixed black fill. | `navbar.html`, `footer.html`: inverted in the dark theme. |
| ACC-01 | P2 | A profile name could be saved with one or two letters (O4 of the first audit). | `UserUpdateRequest` had no minimum. | Same rule as registration, counted without surrounding spaces, in the API and the form. |
| ADM-01 | P3 | `%` and `_` acted as wildcards in the admin user search (O5). | The text went into `LIKE` unescaped. | `LikePatterns`, shared with the restaurant search. |

REG-01 was confirmed in the browser: the form blocks `" a "`, and the API stores `"  Bob Audit  "` as `"Bob Audit"`.

Not changed: channel names that differ only in case (`Audit`, `audit`) are both accepted; a Google account name over 120 characters would not fit the column (read in code, not reproduced).

## Third pass, 2026-12-16

| ID | Priority | Problem | Cause | Fix |
|---|---|---|---|---|
| GOOG-01 | P3 | A first Google sign-in failed when the Google name was over 120 characters. | The `display_name` column holds 120. | `AuthService`: the name is cut to 120. |
| CHAT-01 | P3 | A user renamed between two tabs was listed twice as online. | Users were compared by id and name. | `OnlineUserService`: by id. |
| API-01 | P3 | An unsupported `Accept` header was answered 401 "sign in", and an upload without a boundary 500. | The error itself could not be written; no handler for multipart errors. | `GlobalExceptionHandler`: 406 and 400, always JSON. |
| FE-03 | P2 | A refused photo showed "An unexpected error occurred, try again later". | The form did not know the image codes of the API. | `form-error-messages.ts`, `account.ts`: the reason is shown in en, fr and ar. |

**TIME-01, rejected.** The trips list takes the match day from the UTC date. This looked wrong for late matches, because Morocco was at UTC+1. Current time zone data (2026e) puts Morocco at UTC+0 since 2026-09-20, so the day is right. A browser with older data shows kickoff times one hour later.

Other candidates that were checked and are not bugs: the missing text `auth.twoFactorVerify.footer` is inside an HTML comment; NUL characters and broken JSON are already answered 400.
