# Team Status Scan — 2026-10-02

> Full-repo audit of branches, task logs (`docs/team/`, `docs/todo-m3-catalog.md`), and actual code state.
> Reference point: `origin/main` @ `e75cd2b`. One-page summary for the team meeting at the bottom.

---

## 1. Branch overview

| Branch | Owner (role) | State vs `main` | Verdict |
|---|---|---|---|
| `main` | — | 5 contributors, 52 commits, latest PR #6 merged 2026-09-30 | Base |
| `feature/catalog-core` | **oldvibe (M3, Backend Catalog)** | 0 commits ahead — fully merged | ✅ Done, branch can be deleted |
| `feat/backend-infrastructure` | elel-m-b (M1, Backend Lead) | Fully merged (PRs #3, #5, #6) | ✅ Mostly done |
| `backend_auth` | yasyn nait edderhm (M2, Auth) | ⚠️ **2 unmerged commits** (`39bf0de`, `74dabdd` — User/Role entities + repositories, 128 lines); no activity since **2026-09-22** | 🔴 ~5% — needs attention |
| M4 / M5 (frontend) | Mohamed Ouahmane / unassigned | No commits at all | 🔴 0% — not started |

⚠️ Note: local clones may be behind — `main..origin/main` carries the CI merge (`ba9c476`, `4927737`).
Run `git pull` before working.

---

## 2. Per-role status (vs `docs/team/*.md` deliverables)

### M1 — Backend lead & infrastructure (elel-m-b) — 🟡 ~80%

Done:
- App boots with PostgreSQL via docker-compose; Flyway V1 (`V1__create_core_schema.sql`) real, `ddl-auto: validate` verified
- `.github/workflows/ci.yml` + `docs/CI.md` (PR #6), docker-compose.yml, Makefile, `.env.example`
- `atlas-api/` → `backend/`, `atlas-web/` → `frontend/` renames

Still missing (own role-file checklist):
- ❌ **SecurityConfig public-GET whitelist** — still `anyRequest().authenticated()`, only `/actuator/health` is open
- ❌ Canonical `GlobalExceptionHandler` with the `code` field (M3's stub is still the superset in use)
- ❌ Canonical pagination helper (M3's `modules/pagination/WebPageables` is still M3-local)
- ❌ **springdoc dependency — absent from `backend/pom.xml`** (blocks M3's T8.1)
- ⬜ `main` branch protection / PR approver process (M3 merged direct-to-main by user decision)

### M2 — Backend auth & users (yasyn nait edderhm) — 🔴 ~5%

Done:
- `modules/user/entity/{User,Role}.java` + repositories + one test — **on `backend_auth`, NOT merged into main**

Still missing (all of phase-2 deliverables):
- ❌ `POST /api/v1/auth/register` · `login` · `refresh` · `logout`
- ❌ `GET / PATCH /api/v1/users/me`
- ❌ JWT service + filter (hook point in M1's security chain is waiting)
- ❌ BCrypt hashing, 401/403 via shared handler, admin role checks
- ❌ Unit + `@WebMvcTest` + integration auth-flow tests
- `modules/auth/` on main: **0 files**

### M3 — Backend catalog (oldvibe) — ✅ complete (scope-wise)

Done (per `docs/todo-m3-catalog.md`, all verified):
- Phases 1–7 ✅: enums, entities (`CatalogItem` super + 5 modules), V2 schema + 7 indexes, V3 seed (exact counts 6 cities / 12 matches / 30 hotels / 30 restaurants / 18 transport / 24 places), all endpoints for cities/matches/hotels/restaurants/transport/places, backend suite green at the time of the scan
- T8.2 ✅ API handoff note for M5 (`docs/api-handoff-m5.md`)
- T8.3 ✅ merged to main (direct merge, user-approved; no approver process yet)

Remaining:
- ⛔ **T8.1 Swagger annotations — blocked on M1's springdoc** (still absent from main's pom)
- ⚠️ Catalog GETs **401 at runtime** until M1's SecurityConfig whitelist lands
- Carry-over for the M1 kernel swap: keep the type-mismatch→400 case in `GlobalExceptionHandler`; canonical pagination must not re-point tests at H2
- Minor: `rating_avg` precision (2 decimals) still unconfirmed with M5

### M4 — Frontend foundation — 🔴 ~0%

Only the generated skeleton exists:
- `app.routes.ts` is `export const routes: Routes = [];` — no routes
- `proxy.conf.json` ✅ and environments ✅ (pre-generated)
- `core/{auth,interceptors,layout,services}` — all empty `.gitkeep` dirs

Missing: authInterceptor, 401→refresh flow, guards, AuthService, login/register pages, layout components, global loading/error UX.

### M5 — Frontend features — 🔴 0%

All 23 placeholder dirs (`shared/components/place-card`, `features/cities`, `features/matches`, `features/discover/*`, …) are empty. No shared components, no pages, no vertical slice, no TestBed tests.

---

## 3. Hard dependencies blocking the team (action list)

| # | Blocker | Owner | Unblocks |
|---|---|---|---|
| 1 | SecurityConfig public-GET whitelist (`/api/v1/cities|matches|hotels|restaurants|transport|places` + Swagger) | **M1** | M3 runtime demo, M5 dev work |
| 2 | springdoc dependency in `backend/pom.xml` | **M1** | M3 T8.1 (Swagger) |
| 3 | Canonical `GlobalExceptionHandler` (must keep type-mismatch→400) + canonical pagination helper | **M1** | Kernel swap, M4/M5 error shape |
| 4 | JWT filter into M1's security-chain hook point | **M2** | M4 guards/interceptor, whole UI |
| 5 | Register/login/refresh/me endpoints | **M2** | M4 login pages, M5 vertical slice |
| 6 | Frontend foundation (core/, routes, layout) | **M4** | M5 everything |
| 7 | Merge `backend_auth` (User/Role) or rebase it before it rots further | **M2 + M1** | M2 progress |

---

## 4. One-page summary for the team

**Green (merge-ready):** M3 catalog backend is done and in main — schema, seed, 6 modules' endpoints, backend test suite, M5 handoff doc.

**Yellow:** M1 infra — CI, V1, docker all landed, but three deliverables are open: SecurityConfig whitelist, canonical error handler/pagination, springdoc. These are the **cheapest unblocks for the most people** — M1 first priority.

**Red:**
- M2 auth: 2 commits sitting unmerged on `backend_auth` since Sep 22, endpoints not started. This is now the **critical path** for all frontend work.
- M4/M5 frontend: nothing beyond the empty Angular skeleton. Vertical slice (register → cities → detail → matches → trip) is impossible until M2 + M1 land.

**Housekeeping:** `git pull` on main; delete fully-merged `feature/catalog-core`; M2 should merge/rebase `backend_auth` ASAP.

*Generated by a full repo/branch scan — sources: git branch/log/diff analysis, `docs/team/*.md`, `docs/todo-m3-catalog.md`, code inspection of `backend/` and `frontend/` on `origin/main`.*
