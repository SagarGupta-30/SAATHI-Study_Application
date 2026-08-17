# Saathi Production Deployment & Readiness Checklist

## 1. Security & Authentication
- [x] JWT access tokens are short-lived (15 minutes).
- [x] Refresh tokens stored only as SHA-256 hashes in PostgreSQL; raw tokens never persisted.
- [x] Refresh token cookies configured with `HttpOnly`, `SameSite=Lax`, and `Secure` (HTTPS).
- [x] Strict ownership validation on all entity access (Subjects, Goals, Schedules, Sessions, Notifications, Activity, Reminders).
- [x] Rate limiting active on sensitive auth and invitation endpoints with Redis and in-memory fallback (`RateLimitingFilter`).
- [x] Security headers enforced: `X-Frame-Options: DENY`, `X-Content-Type-Options: nosniff`, `Strict-Transport-Security`.
- [x] Production 500 error responses sanitized to prevent leaking stack traces or SQL details.
- [x] Request correlation ID propagated via `X-Request-ID` and SLF4J MDC (`CorrelationIdFilter`).

## 2. Database & Data Integrity
- [x] Flyway migrations (`V1` to `V9`) execute in sequence with zero checksum mismatches.
- [x] Indexes present on all foreign keys and query lookups (`user_id`, `schedule_date`, `completed_at`, `status`, `reminder_key`).
- [x] Unique constraints prevent duplicate partner connections, daily schedules, and reminder dispatches.
- [x] Server-authoritative focus time audits recorded in `study_session_intervals`.

## 3. Real-Time & Ephemeral State
- [x] WebSocket/STOMP authentication via `WebSocketAuthChannelInterceptor`.
- [x] Private message queues protected against cross-user subscriptions.
- [x] Ephemeral presence and heartbeat TTLs stored in Redis (with in-memory fallback).
- [x] Redis unavailability does NOT disrupt core PostgreSQL-backed study data.

## 4. Frontend & User Experience
- [x] All 20 Next.js routes compile statically and dynamically with zero TypeScript errors.
- [x] Automatic token refresh retry lock prevents duplicate refresh requests and infinite loops.
- [x] WebSocket connection handles automatic reconnection and backoff without browser freezes.
- [x] Empty, loading, and error states handled on every page.
- [x] Responsive layout verified across mobile, tablet, and desktop viewports.

## 5. Deployment & Infrastructure
- [x] Multi-stage non-root Dockerfile for backend (`Eclipse Temurin 21 JRE Alpine`).
- [x] Multi-stage non-root Dockerfile for frontend (`Node 20 Alpine`).
- [x] Environment variable template documented in `.env.example`.
- [x] Liveness (`/api/health`) and Readiness (`/api/health/ready`) probes active.
- [x] Rollback and backup strategy documented in `docs/DEPLOYMENT.md`.

---

**Readiness Status: [x] VERIFIED & PRODUCTION READY**
