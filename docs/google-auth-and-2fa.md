# Google authentication and two-factor authentication

This document describes the auth module implemented in
`backend/src/main/java/ma/wcupatlas/modules/auth/` and how to integrate its
Google sign-in and TOTP two-factor authentication (2FA) flows in the Angular
frontend. All routes below are relative to `/api/v1`.

## Current frontend status

- Login and registration share the `GoogleAuthButton` component, which uses
  Google Identity Services to obtain an ID token and adapts its button for
  sign-in or sign-up.
- The frontend posts the credential to `POST /auth/google`. Normal session
  tokens are stored only when the response is a complete token response.
- Configure `googleClientId` in both frontend environment files to the same
  OAuth client ID as backend `GOOGLE_CLIENT_ID`. The Google Identity Services
  script is loaded from `accounts.google.com`.
- The registration Google button is unavailable until the user accepts the
  terms and privacy policy.
- A Google or password login response requiring 2FA is not yet completed by a
  frontend challenge screen; the frontend reports that verification is needed
  and does not store a session or pending challenge token.
- The account page's **Account Security** section embeds the standalone
  `TwoFactorSettingsComponent` from
  `frontend/src/app/features/account/components/two-factor-settings/`. It
  reads `twoFactorEnabled` through `/users/me` and uses the protected setup,
  enable, and disable endpoints.

## Backend API

All auth endpoints use JSON. The security configuration makes register, login,
Google login, refresh, logout, and 2FA verification public. 2FA setup, enable,
and disable require the user's normal access token:

```http
Authorization: Bearer <accessToken>
```

| Method and path | Auth required | Purpose |
|---|---:|---|
| `POST /auth/google` | No | Exchange a Google ID token for an AtlasMatch session or a 2FA challenge |
| `POST /auth/2fa/setup` | Yes | Create a TOTP secret and provisioning URI |
| `POST /auth/2fa/enable` | Yes | Confirm TOTP enrollment and return recovery codes |
| `POST /auth/2fa/disable` | Yes | Turn off 2FA after password and TOTP verification |
| `POST /auth/2fa/verify` | No | Complete a pending login challenge |

### Google sign-in

1. Use Google Identity Services in the login page to obtain an **ID token**
   (credential). The backend expects this token, not an authorization code or
   access token.
2. Send it to `POST /auth/google`:

   ```json
   { "idToken": "<google-id-token>" }
   ```

3. If 2FA is off, the response contains the normal AtlasMatch tokens:

   ```json
   {
     "accessToken": "<access-token>",
     "refreshToken": "<refresh-token>",
     "expiresIn": 900
   }
   ```

4. If 2FA is on, the response is a challenge instead (see **Login with 2FA**).

The backend verifies Google's token signature, expiry, issuer, audience, and
verified-email claim. It uses Google's `sub` as the account identity. If the
verified email matches an existing account, that Google identity is linked to
that account; otherwise a user account is created. Configure `GOOGLE_CLIENT_ID` for the backend and `googleClientId` in
`frontend/src/environments/environment.ts` and
`frontend/src/environments/environment.development.ts` with the same OAuth
client ID. The backend rejects Google sign-in while its client ID is unset;
the frontend hides the button and reports missing configuration when its value
is unset.

### Enroll or disable 2FA

1. While authenticated, call `POST /auth/2fa/setup` with no body. The response
   contains a shared secret and an `otpauthUri`:

   ```json
   {
     "secret": "<base32-secret>",
     "otpauthUri": "otpauth://totp/AtlasMatch%3Auser%40example.com?secret=..."
   }
   ```

   Render a QR code from `otpauthUri` in the frontend and also offer the secret
   as a manual-entry fallback. The backend does not return a QR image.

2. Ask the user to enter the current six-digit authenticator code, then call
   `POST /auth/2fa/enable`:

   ```json
   { "code": "123456" }
   ```

   A successful response contains eight one-time recovery codes:

   ```json
   { "recoveryCodes": ["<code-1>", "<code-2>"] }
   ```

   Show them once with clear instructions to save them securely. The backend
   stores only hashes of recovery codes; it does not provide an endpoint to
   retrieve them later.

3. To disable 2FA, call `POST /auth/2fa/disable` with both the current account
   password and a six-digit authenticator code:

   ```json
   { "currentPassword": "<password>", "code": "123456" }
   ```

   Success is `204 No Content`. This endpoint requires a password-backed
   account; a Google-only account without a password cannot disable 2FA through
   this endpoint. `/users/me` does not expose whether an account has a password
   or is Google-only, and no separate Google-only disable contract is
   documented. The settings UI therefore labels the password requirement and
   does not attempt another authentication flow.

TOTP uses six digits, a 30-second period, and SHA-1. The setup secret is
encrypted at rest. Configure `APP_2FA_ENCRYPTION_KEY` as a base64-encoded
32-byte key and preserve it across deployments; setup/verification cannot
encrypt or decrypt secrets with a missing or invalid key. Five failed 2FA
attempts lock 2FA operations for five minutes.

### Login with 2FA

When password login or Google login is used on an account with 2FA enabled, the
response contains no session tokens:

```json
{
  "twoFactorRequired": true,
  "twoFactorToken": "<short-lived-pending-token>"
}
```

Prompt for an authenticator code (or a saved recovery code), then call
`POST /auth/2fa/verify`:

```json
{
  "twoFactorToken": "<short-lived-pending-token>",
  "code": "123456"
}
```

A valid TOTP code or unused recovery code returns the normal `accessToken`,
`refreshToken`, and `expiresIn` response. Recovery codes are one-time use.
Treat `twoFactorToken` as a temporary challenge credential: keep it only for
the challenge flow, do not use it as an access token, and discard it after
success, cancellation, or expiry. Do not mark the user authenticated or load
`/users/me` until the verification response supplies normal session tokens.

## Frontend integration points

| Frontend location | Recommended change |
|---|---|
| `frontend/src/app/features/auth/pages/login/login.html` and `login.ts` | Use the shared Google auth component and complete normal token responses. Add a challenge screen to finish responses where `twoFactorRequired` is true. |
| `frontend/src/app/features/auth/pages/register/register.html` and `register.ts` | Reuse the Google auth component in sign-up mode and require terms acceptance before starting Google sign-up. |
| `frontend/src/app/features/auth/pages/` | Add a focused 2FA challenge page/component for the challenge token and code/recovery-code input. Add a route alongside login/register. |
| `frontend/src/app/core/auth/auth.models.ts` | Model the auth result as a union of token success and 2FA challenge responses; model setup and recovery-code responses. |
| `frontend/src/app/core/auth/auth.service.ts` | Add Google and 2FA API methods. Store session tokens only for a complete token response; keep the pending token transiently for the challenge only. |
| `frontend/src/app/core/api/api.config.ts` | Add route constants. Keep Google login and 2FA verification classified as public so a 401 is not treated as a protected request eligible for refresh. Setup, enable, and disable must remain protected and send the normal bearer token. |
| `frontend/src/app/features/account/components/two-factor-settings/` and `frontend/src/app/features/account/account.html` | Keep setup, QR/manual-secret display, six-digit confirmation, one-time recovery-code display, and password-based disable controls in the standalone settings component embedded in **Account Security**. |
| `frontend/src/app/app.routes.ts` | Register the challenge route and protect the account route before exposing 2FA settings. Its current `authGuard` is commented out. |

Use the existing API base URL (`/api/v1`) and auth interceptor for requests.
Do not include the Google credential, TOTP secret, recovery codes, or pending
2FA token in logs, analytics, persistent browser storage, or URLs. Avoid
retaining the setup secret after enrollment; only display recovery codes when
they are first returned.

## Related code

- Backend endpoints: `backend/src/main/java/ma/wcupatlas/modules/auth/controller/AuthController.java`
- Google token verification: `backend/src/main/java/ma/wcupatlas/modules/auth/service/GoogleIdentityService.java`
- Authentication and challenge response behavior: `backend/src/main/java/ma/wcupatlas/modules/auth/service/AuthService.java`
- TOTP and recovery-code behavior: `backend/src/main/java/ma/wcupatlas/modules/auth/service/TwoFactorService.java`
- Authentication route permissions: `backend/src/main/java/ma/wcupatlas/config/SecurityConfig.java`
- Frontend auth API and token handling: `frontend/src/app/core/auth/auth.service.ts`
- Frontend login UI: `frontend/src/app/features/auth/pages/login/`
- Frontend account security section: `frontend/src/app/features/account/account.html`
