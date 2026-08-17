# Saathi Security Architecture & Threat Model

## 1. Authentication & Session Management

- **Access Tokens**: Short-lived JSON Web Tokens (JWT) signed with HMAC-SHA256 (default expiry: 15 minutes). Sent via `Authorization: Bearer <token>` in stateless mode.
- **Refresh Tokens**: Long-lived (7 days) cryptographic tokens stored only as SHA-256 hashes in PostgreSQL (`refresh_tokens` table) with mandatory revocation on logout or rotation.
- **Cookie Security**:
  - `HttpOnly`: Prevents client-side script / XSS access to refresh tokens.
  - `Secure`: Enforced in production (`COOKIE_SECURE=true`) over TLS/HTTPS.
  - `SameSite`: Configured to `Lax` to safeguard against cross-site request forgery.

---

## 2. CSRF & State-Modifying Protection

- **Stateless Bearer Authorization**: Because all state-modifying API requests require an explicit `Authorization: Bearer <JWT>` header in memory, cross-origin form submissions or image tags cannot trigger state changes, neutralizing standard browser CSRF attacks.
- **Cookie Scope**: Refresh cookies are restricted to `/api/auth/refresh` and `/api/auth/logout`.

---

## 3. Rate Limiting

Sensitive endpoints are protected against credential stuffing and denial of service via `RateLimitingFilter`:

| Endpoint | Method | Rate Limit Window | Storage | Action on Exceed |
|---|---|---|---|---|
| `/api/auth/login` | `POST` | 15 reqs / minute | Redis / In-Memory Fallback | HTTP 429 Too Many Requests |
| `/api/auth/register` | `POST` | 10 reqs / minute | Redis / In-Memory Fallback | HTTP 429 Too Many Requests |
| `/api/auth/refresh` | `POST` | 30 reqs / minute | Redis / In-Memory Fallback | HTTP 429 Too Many Requests |
| `/api/partners/requests` | `POST` | 25 reqs / minute | Redis / In-Memory Fallback | HTTP 429 Too Many Requests |
| `/api/sessions/shared/invite` | `POST` | 25 reqs / minute | Redis / In-Memory Fallback | HTTP 429 Too Many Requests |

---

## 4. Authorization & Cross-User Security Matrix

All private endpoints extract user identity authoritatively from `SecurityContextHolder.getContext().getAuthentication().getPrincipal()`. Client-supplied user IDs in request bodies or query params are never trusted.

| Resource | Ownership Enforcement | Access Denied Behavior |
|---|---|---|
| Subjects | `user_id` query match | HTTP 403 Forbidden |
| Goals | `user_id` query match | HTTP 403 Forbidden |
| Schedules | `user_id` query match | HTTP 403 Forbidden |
| Study Sessions | `user_id` query match | HTTP 403 Forbidden |
| Notifications | `user_id` query match | HTTP 404 / 403 |
| Activity Feed | `user_id` / Privacy policy check | HTTP 403 / Sanitized Payload |
| Partner Connections | User participation in connection | HTTP 403 Forbidden |
| Shared Study Sessions | Host / Participant membership | HTTP 403 Forbidden |
| Reminders & Planning | `user_id` query match | HTTP 403 Forbidden |

---

## 5. Focus Engine Server Authority

- Study durations, pause intervals, and completions are calculated server-side from immutable timestamp audits (`study_session_intervals`).
- Manipulating client timers or local machine clocks has zero effect on recorded focus time.

---

## 6. Real-Time WebSocket Security

- WebSocket connections to `/ws-saathi` authenticate via `WebSocketAuthChannelInterceptor` validating the JWT token during STOMP `CONNECT`.
- Private notification queues (`/user/{userId}/queue/notifications`) and invitation queues (`/user/{userId}/queue/invitations`) reject unauthorized cross-user subscriptions.

---

## 7. Security Response Headers

Spring Security enforces the following production HTTP headers:
- `X-Frame-Options: DENY`
- `X-Content-Type-Options: nosniff`
- `X-XSS-Protection: 0` (modern browser standard)
- `Strict-Transport-Security: max-age=31536000 ; includeSubDomains`
- `Referrer-Policy: strict-origin-when-cross-origin`

---

## 8. Request Tracing & Observability

- Every HTTP request receives or generates a unique correlation ID via `CorrelationIdFilter` (`X-Request-ID`).
- Logged across SLF4J MDC (`[correlationId=...]`).
- Production 500 error responses are sanitized to prevent leaking database credentials, SQL statements, filesystem paths, or internal class names.
