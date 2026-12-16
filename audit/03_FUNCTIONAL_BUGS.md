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
