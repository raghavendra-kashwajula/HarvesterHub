# Security Architecture

## Authentication

- Spring Security 6 with form login, logout (`invalidateHttpSession`, delete `JSESSIONID`), and `BCryptPasswordEncoder(10)`.
- Session fixation protection (`migrateSession`), `HttpOnly` and `SameSite=Lax` cookies, max 3 concurrent sessions.
- CSRF protection enabled globally for all browser POST forms (Thymeleaf `th:action` injects `_csrf` automatically).
- Pre-login role selection (`/role-select`, `/login?intent=...`) is UX-only and never grants authorization.
- Public self-registration (`/register`) strictly allow-lists `OWNER`, `PARTNER`, and `DRIVER`. Attempting to submit `ADMIN` throws a `BusinessRuleException`.

## Initial Admin Provisioning

No hard-coded admin passwords exist in the codebase. Set these environment variables once on startup when no `ADMIN` exists:

```powershell
$env:HARVESTERHUB_BOOTSTRAP_ADMIN_EMAIL="admin@harvesterhub.local"
$env:HARVESTERHUB_BOOTSTRAP_ADMIN_PASSWORD="<10+ char strong password>"
$env:HARVESTERHUB_BOOTSTRAP_ADMIN_NAME="Platform Administrator"
```

## Resource-Level Authorization

- `AuthorizationService` verifies business ownership, active partnership membership, and admin privileges on backend operations.
- Drivers can only inspect their own assigned machines and wage entries linked to their user account.
- Recruiters can only view/manage job applications belonging to their own business listings.
- Partnership Vault invitations use 32-byte `SecureRandom` tokens, stored strictly as SHA-256 hashes, bound to `intended_email`, and expire after `HARVESTERHUB_INVITE_EXPIRY_HOURS` (default 168h).
- Change requests strictly prohibit requesters from approving/rejecting their own requests and detect stale optimistic versions (`SUPERSEDED`).

## Database Credentials

- Application reads `HARVESTERHUB_DB_URL`, `HARVESTERHUB_DB_USERNAME`, and `HARVESTERHUB_DB_PASSWORD` from environment variables or git-ignored `application-local.properties`.
- Use the dedicated `harvesterhub_app` account from `database/setup.sql`, not `root`.
