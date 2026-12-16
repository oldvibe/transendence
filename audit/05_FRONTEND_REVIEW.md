# Frontend review

Snapshot: 2026-12-15, local `dev` HEAD `786f6cc`, plus uncommitted fixes in this audit. Earlier audit: `docs/audit-2026-12-15/`. This report covers reviewed paths and executed checks, not every line or threat.

`register.ts` uses `trimmedMinLength(3)` and still uses existing translated minlength errors. `register.spec.ts` covers padded short and valid names. Angular full suite passed 172 tests; production build passed with warnings: initial bundle 502.53 kB exceeds 500 kB warning; component style budgets and a CommonJS STOMP dependency also warn. This pass did not conduct a browser accessibility, mobile or authenticated journey audit.

## Third pass, 2026-12-16

193 tests pass on Node 20 and on Node 22, the version of CI. The production build passes with the same size warnings (504.53 kB, warning at 500).

Every fixed text key used in the code exists in English. The keys that differ between the three files are not used.

### Frontend and backend integration

| Frontend | Backend | Covered by |
|---|---|---|
| `AuthService` | `/auth`, `/users/me` | API and browser checks |
| `TripsApi` | `/trips`, catalog lists | API and browser checks |
| Catalog, matches and cities services | `/cities`, `/matches`, `/hotels`, `/restaurants`, `/places`, `/transport` | API checks |
| `CommunityService` | `/community`, `/chat/global/messages`, `/chat/global/online` | API and browser checks |
| `FriendsService` | `/api/friends` (no `/v1`, on both sides) | API checks |
| `GlobalChat` | `/ws`: `/app/chat/global`, `/topic/global-chat`, `/topic/global-presence` | Integration tests, Chrome |
| Admin page | `/admin` | API checks |
