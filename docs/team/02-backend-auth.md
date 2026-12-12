# M2 — Backend auth & users

> Owner of identity: register, session login, roles, profile. The first thing every
> authenticated feature calls. Read [`00-conventions.md`](00-conventions.md) first.

## You own

| Area | Paths |
|---|---|
| Modules | `backend/…/modules/auth/`, `backend/…/modules/user/` (full `controller/ service/ repository/ entity/ dto/ mapper/` layout) |
| Sessions | Spring Security authentication, HttpSession persistence, and session lifecycle |
| Roles | role model, `ADMIN` checks for `/api/v1/admin/**` |
| Profile | `GET/PATCH/DELETE /api/v1/users/me` |

## Your phase-2 deliverables (days 3–5)

- [ ] `POST /api/v1/auth/register`, `POST /api/v1/auth/login`
- [ ] `POST /api/v1/auth/logout` invalidates the server session
- [ ] `GET /api/v1/users/me`, `PATCH /api/v1/users/me`, `DELETE /api/v1/users/me`
- [ ] 401 vs 403 handled consistently through M1's `GlobalExceptionHandler`
- [ ] Unit tests per service method with branching + `@WebMvcTest` per controller (200/400/401) + one integration auth flow

## Dependencies

- **From M1:** security chain wiring, exception handling, and `AuditableEntity`. You use `UserRepository` — `User`/`Role` entities live in `modules/user` and nowhere else.
- **To M4:** the Angular login/register pages use the session cookie and CSRF token contract. Configure credentialed requests and the `X-XSRF-TOKEN` header.

## Contract you expose

```
POST   /api/v1/auth/register          POST /api/v1/auth/login
GET    /api/v1/auth/csrf              POST /api/v1/auth/logout
GET    /api/v1/users/me               PATCH /api/v1/users/me
DELETE /api/v1/users/me               → 204
```

Protected routes use the `JSESSIONID` cookie. Unsafe requests require the
`X-XSRF-TOKEN` header initialized by `GET /api/v1/auth/csrf`.

## Watch out for

- Password hashing (BCrypt), never log credentials or passwords.
- Validation errors must come back in the standard error shape with `fieldErrors`.
- `auth` module never redefines `User`/`Role` — import from `modules/user`.
