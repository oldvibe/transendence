# M2 — Backend auth & users

> Owner of identity: register, login, JWT, roles, profile. The first thing every
> authenticated feature calls. Read [`00-conventions.md`](00-conventions.md) first.

## You own

| Area | Paths |
|---|---|
| Modules | `backend/…/modules/auth/`, `backend/…/modules/user/` (full `controller/ service/ repository/ entity/ dto/ mapper/` layout) |
| JWT | JWT service + filter (you own the filter; M1 owns the security chain and its hook point) |
| Roles | role model, `ADMIN` checks for `/api/v1/admin/**` |
| Profile | `GET/PATCH/DELETE /api/v1/users/me` |

## Your phase-2 deliverables (days 3–5)

- [ ] `POST /api/v1/auth/register`, `POST /api/v1/auth/login`
- [ ] `POST /api/v1/auth/refresh` (access ~15 min, refresh ~7 days), `POST /api/v1/auth/logout`
- [ ] `GET /api/v1/users/me`, `PATCH /api/v1/users/me`, `DELETE /api/v1/users/me`
- [ ] 401 vs 403 handled consistently through M1's `GlobalExceptionHandler`
- [ ] Unit tests per service method with branching + `@WebMvcTest` per controller (200/400/401) + one integration auth flow

## Dependencies

- **From M1:** security chain wiring and the documented hook point where your JWT filter is registered, exception handling, `AuditableEntity`. You use `UserRepository` — `User`/`Role` entities live in `modules/user` and nowhere else.
- **To M4:** the Angular login/register pages consume exactly your endpoints and token JSON. If a response field name changes, announce **before** merging.
- **To M5+:** `authInterceptor` (M4) relies on your token/TTL contract; refresh flow must handle a race where two calls refresh at once.

## Contract you expose

```
POST   /api/v1/auth/register          POST /api/v1/auth/login
POST   /api/v1/auth/refresh           POST /api/v1/auth/logout
GET    /api/v1/users/me               PATCH /api/v1/users/me
DELETE /api/v1/users/me               → 204
```

Auth header on protected routes: `Authorization: Bearer <accessToken>`.

## Watch out for

- Password hashing (BCrypt), never log tokens or passwords.
- Validation errors must come back in the standard error shape with `fieldErrors`.
- `auth` module never redefines `User`/`Role` — import from `modules/user`.
