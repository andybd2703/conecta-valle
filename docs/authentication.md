# Authentication and Authorization

## Architecture

- Angular with Signals and functional interceptors.
- Spring Boot and Spring Security.
- PostgreSQL and Flyway migrations.
- JWT authentication using HS256.
- BCrypt password hashing.
- Role-based access control (RBAC).
- HttpOnly refresh token cookies.
- CSRF and CORS protection.

## API Endpoints

| Method | Endpoint | Access |
|--------|----------|--------|
| GET | /api/v1/auth/csrf | Public |
| POST | /api/v1/auth/register | Public |
| POST | /api/v1/auth/login | Public |
| POST | /api/v1/auth/refresh | Refresh cookie |
| POST | /api/v1/auth/logout | Public |
| POST | /api/v1/auth/logout-all | Authenticated |
| GET | /api/v1/users/me | Authenticated |
| GET | /api/v1/admin/access | ADMIN |

Authentication POST endpoints require CSRF protection.

## Session Management

- Access token lifetime: 15 minutes.
- Refresh session lifetime: 7 days.
- Refresh tokens stored as SHA-256 hashes.
- Refresh token rotation and reuse detection.
- Pessimistic locking for concurrent renewal.
- Single-flight refresh within Angular.
- Cross-tab refresh coordination using Web Locks.
- Session restoration after page reload.
- Individual and global session revocation.

## Frontend Routes

- / - Public homepage.
- /login - Login.
- /register - User registration.
- /profile - Authenticated user profile.
- /admin - Administrative access.

## Validation

- Authentication and registration: verified.
- Frontend functional scenarios: 10/10.
- Frontend session security scenarios: 12/12.
- Final browser and RBAC scenarios: 8/8.
- Concurrent refresh requests: verified.
- Refresh token reuse detection: verified.

## Technical Debt

- Immediate access token revocation.
- Cross-tab logout and account synchronization.
- Expired session cleanup.
- Email verification.
- Password recovery.
- Rate limiting.
- Expanded automated integration tests.
- Production HTTPS configuration.
- Administrative role management with auditing.
