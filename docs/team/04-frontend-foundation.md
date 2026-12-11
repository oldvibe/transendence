# M4 — Frontend foundation

> Owner of the Angular skeleton everything else renders in: bootstrap, auth integration,
> routing, layout. You bridge M1's backend and M5's feature pages.
> Read [`00-conventions.md`](00-conventions.md) first.

## You own

| Area | Paths |
|---|---|
| Core | `frontend/src/app/core/` — auth state, `authInterceptor`, guards, global services, layout |
| Routing | app routes, lazy-loaded `features/` shells |
| Environments | `src/environments/`, `proxy.conf.json` |
| Styles | global SCSS, design tokens, layout theme |
| Config | `angular.json` scripts/budgets |

## Your phase-1/2 deliverables

- [ ] Angular shell + routing skeleton, lazy `features/` folders
- [ ] `proxy.conf.json` proxies `/api` and `/ws` → `localhost:8080` (no CORS pain locally)
- [ ] Environments: `environment.ts` / `environment.development.ts`
- [ ] Configure credentialed API requests, CSRF bootstrap/header handling, and session-based auth state.
- [ ] Guards: unauthenticated users blocked from private routes
- [ ] Login/register pages wired to M2's endpoints (phase 2)
- [ ] Global loading / error handling UX pattern all features reuse

## Dependencies

- **From M1:** the backend contracts (error + pagination shapes) — your error toast / table pagination must match them.
- **From M2:** register/login/logout/me endpoints and the session-cookie + CSRF contract.
- **To M5:** components and services you expose (`AuthService`, guards, layout, HTTP patterns) are M5's building blocks — keep them small and documented.

## Watch out for

- 401 loop on login: `authInterceptor` must skip `/auth/**` and `proxy.conf.json` must target `:8080`.
- Standalone components + signals — no NgModules.
- Angular 401 loop fix and other browser issues → Troubleshooting section of [`../project.md`](../project.md#17-troubleshooting).
