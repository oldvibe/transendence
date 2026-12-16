# Security findings

Snapshot: 2026-12-15, local `dev` HEAD `786f6cc`, plus uncommitted fixes in this audit. Earlier audit: `docs/audit-2026-12-15/`. This report covers reviewed paths and executed checks, not every line or threat.

- DEP-01: `npm audit --omit=dev` flags installed `@angular/router@21.2.23` as high, with GHSA-ff3f-86qr-9cv3, GHSA-62vg-58rm-qff7 and GHSA-57xq-rjx2-v5xh affecting Angular SSR. The frontend's configured build is client-side; this pass did not establish that affected SSR paths are deployed or prove exploitability. A non-forced Angular 21 patch update failed on npm peer resolution. Remediation: resolve matched Angular framework versions in an isolated copy, run clean install and full regression suite, and reassess advisories.
- Source-confirmed: `SecurityConfig` defines session/CSRF handling and limits admin paths to ADMIN. Anonymous HTTP checks produced 401 for trips and admin user list; authenticated role and ownership behavior were not re-exercised by the current smoke check.
- Refer to `docs/audit-2026-12-15/AUDIT_AND_FIXES.md` for previous findings and limitations; do not imply they were all independently revalidated in this pass.

No claim of comprehensive security review or production readiness is made.

## Second pass, 2026-12-15

- **DEP-01, fixed.** The installed version was affected, but the advisories concern server-side rendering. `angular.json` and `package.json` have no SSR build, so no exposure was found in this app.
- **DEP-02 (P2), partly fixed.** Compose serves the site with the Vite development server, so Vite advisories matter for anyone who can reach port 4200. Vite is now 7.3.8 and its advisories are gone. 15 advisories remain in the Angular CLI's own tools (1 high: `tar`); none of these packages is in the site sent to browsers.
- **SEC-01 (P2), fixed.** Pages could be shown inside another site's frame. File: `Caddyfile`. The policy now has `frame-ancestors 'none'`, `object-src 'none'` and `base-uri 'self'`. Chrome refused to frame `/login` from another origin.
- **Checked live:** CSRF required on writes; refused foreign origin; cookie is Secure, HttpOnly and SameSite; another user's trip answers 404 for read, edit, delete and items; admin API refused to users; disabling an account or changing its password ends its sessions; old cookie refused after logout; HTML and SVG refused as avatar; recovery code works once; the login limit cannot be avoided with a false `X-Forwarded-For`.

Open, not fixed:

| ID | Priority | Finding |
|---|---|---|
| SEC-02 | P3 | No email verification: an account can be registered with someone else's address. |
| SEC-03 | P3 | No limit on chat messages or registrations per minute. |
| SEC-04 | P3 | A chat connection that only listens stays open after its account is disabled. It can no longer send. |
| SEC-05 | P3 | The same 2FA code is accepted twice within its validity (about 90 seconds). Read in `TwoFactorService`, not exploited. |

Not done: Maven and container image scans, penetration test.

## Third pass, 2026-12-16

**SEC-04, fixed.** A chat connection that only listened kept receiving messages after its account was disabled or deleted, or its password changed. The server now closes it. Checked in Chrome: a disabled user stops receiving at once, other users are not affected, and a user who changes their own password is reconnected automatically.

Logging out already closed the connection (Tomcat does it). A test now protects this.

| ID | Priority | Open finding | Why it was not changed |
|---|---|---|---|
| SEC-02 | P3 | No email verification. Someone who registers another person's email and turns on 2FA also blocks that person's Google sign-in. | Needs an email service |
| SEC-03 | P3 | No limit on chat messages or registrations per minute. | Needs a decision on the limits |
| SEC-05 | P3 | A 2FA code works twice within about 90 seconds. | Needs a migration and changes the demo: the same code would be refused on a second login |
| SEC-06 | P3 | Photos are stored as sent, so GPS data in a JPEG stays readable by anyone with its address. | Re-encoding changes image quality; team decision |
| SEC-07 | P3 | No limit on wrong current passwords when changing an email or password. Needs an open session of the victim. | Same decision as SEC-03 |

### Endpoint authorization matrix

| Endpoints | Anonymous | User | Admin | Extra rule | Evidence |
|---|---|---|---|---|---|
| `GET` cities, matches, hotels, restaurants, places, transport | Yes | Yes | Yes | | API checks |
| `GET /media/uploads/{id}` | Yes | Yes | Yes | Random id, `nosniff` | API checks |
| `POST /auth/register`, `login`, `google`, `2fa/verify`, `logout` | Yes | Yes | Yes | CSRF; login limited to 5 wrong tries | API checks; `google` by tests only |
| `POST /auth/2fa/setup`, `enable`, `disable` | 401 | Yes | Yes | Own account only | API checks |
| `/users/me` and below | 401 | Yes | Yes | Own account only; password for email, password, deletion | API checks |
| `/trips` and items | 401 | Yes | Yes | Other owner's trip: 404 | API checks |
| `/community` | 401 | Yes | Yes | Discussions need membership: 403 | API checks |
| `/api/friends` | 401 | Yes | Yes | Only the receiver can accept | API checks |
| `/chat` and `/ws` | 401 | Yes | Yes | Only the chat and presence destinations | Integration tests, Chrome |
| `/admin` | 401 | 403 | Yes | No self-lockout, last admin kept | API checks |
