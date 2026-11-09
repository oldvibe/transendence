# Auth Mock Cases

This file records the expected auth responses from the backend contract and the cases represented in `mockoon.json`.

## Mocked in Mockoon

| Endpoint | Request condition | Response | Frontend result |
| --- | --- | --- | --- |
| `POST /api/v1/auth/register` | Any request except `email=success@example.com` | `409 CONFLICT` | Show a form-level duplicate-email message. |
| `POST /api/v1/auth/register` | `email=success@example.com` | `201` with `userId`, `email`, and `displayName` | Navigate to login. |
| `POST /api/v1/auth/login` | Any request except `email=success@example.com` | `401 UNAUTHORIZED` | Show a form-level authentication error. |
| `POST /api/v1/auth/login` | `email=success@example.com` | `200` with access and refresh tokens | Store/use the token response. |

## Backend Contract Cases

### Registration validation

Request with a blank or invalid field:

```json
{
  "timestamp": "2026-10-28T12:00:00Z",
  "status": 400,
  "code": "VALIDATION_ERROR",
  "message": "email: must not be blank",
  "path": "/api/v1/auth/register",
  "fieldErrors": {
    "email": "email: must not be blank"
  }
}
```

The backend produces this through `GlobalExceptionHandler` from `@Valid` bean validation. The frontend maps `displayName` to the register page's `username` message.

### Duplicate registration

A registered email produces `409 CONFLICT`. The backend throws `ConflictException` in `AuthService`; the shared handler adds the standard envelope without `fieldErrors`.

### Invalid login

Wrong credentials produce `401 UNAUTHORIZED`. The backend authentication exception is intended to be handled by the shared error handler, although the current Spring Security entry point can return a plain `sendError` response for protected-route failures.

### Refresh token cases

| Request condition | Expected status/code | Frontend behavior |
| --- | --- | --- |
| Missing or blank `refreshToken` | `400 VALIDATION_ERROR` with `fieldErrors.refreshToken` | Show the refresh-token field error. |
| Expired, malformed, or access token sent as refresh token | `401 UNAUTHORIZED` | Clear auth state and require login. |
| Valid refresh token for a missing user | `404 NOT_FOUND` | Treat the session as invalid and require login. |
| Valid refresh token | `200` with new token pair | Replace the current token pair. |

### Logout cases

| Request condition | Expected status/code | Frontend behavior |
| --- | --- | --- |
| Blank `refreshToken` | `400 VALIDATION_ERROR` with `fieldErrors.refreshToken` | Show the validation message. |
| Nonblank refresh token | `204` with no body | Clear local auth state. |

The current backend logout implementation only checks that the token is nonblank; it does not revoke an already-issued JWT.

### Protected-route security cases

| Request condition | Contract response | Current backend caveat |
| --- | --- | --- |
| Missing access token | `401 UNAUTHORIZED` | `SecurityConfig` currently uses `response.sendError(401)`, so the JSON envelope may be missing. |
| Expired or invalid access token | `401 UNAUTHORIZED` | `JwtAuthenticationFilter` ignores the token and the security entry point handles the request. |
| Authenticated user without permission | `403 FORBIDDEN` | `SecurityConfig` currently uses `response.sendError(403)`. |

The frontend therefore keeps a generic fallback for errors that do not contain the canonical `{ code, message, fieldErrors }` response.
