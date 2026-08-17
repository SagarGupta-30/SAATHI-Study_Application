# Saathi Production Cloud Deployment Guide

## 1. Target Architecture

```
                       ┌────────────────────────┐
                       │ Vercel (Frontend)      │
                       │ Next.js 16 App Router  │
                       └───────────┬────────────┘
                                   │
                         HTTP REST │ WebSockets / STOMP
                                   ▼
                       ┌────────────────────────┐
                       │ Render (Backend)       │
                       │ Spring Boot 3.4 Java 21│
                       └────┬──────────────┬────┘
                            │              │
        PostgreSQL Relational│              │ Redis Ephemeral Presence
                            ▼              ▼
              ┌──────────────────┐   ┌──────────────────┐
              │ Supabase Managed │   │ Upstash Managed  │
              │ PostgreSQL 16    │   │ Redis (TLS)      │
              └──────────────────┘   └──────────────────┘
```

---

## 2. Environment Variables Specification

### Backend Configuration (Render / Container Runtime)

| Variable | Description | Example |
|---|---|---|
| `PORT` | HTTP port | `8080` |
| `SPRING_PROFILES_ACTIVE` | Spring Boot active profile | `prod` |
| `DB_URL` | PostgreSQL JDBC Connection URL | `jdbc:postgresql://db.xxx.supabase.co:5432/postgres?sslmode=require` |
| `DB_USERNAME` | Database username | `postgres` |
| `DB_PASSWORD` | Database password | `secret_db_password` |
| `SPRING_DATA_REDIS_HOST` | Redis host | `us1-xxx.upstash.io` |
| `SPRING_DATA_REDIS_PORT` | Redis port | `6379` |
| `SPRING_DATA_REDIS_PASSWORD` | Redis password | `secret_redis_password` |
| `SPRING_DATA_REDIS_SSL_ENABLED` | Enable SSL for Redis | `true` |
| `JWT_SECRET` | 64+ char Hex Secret for HMAC-SHA256 | `d3b07384d113edec49eaa6238ad5ff00...` |
| `JWT_ACCESS_EXPIRATION_MS` | JWT expiration (ms) | `900000` (15 min) |
| `JWT_REFRESH_EXPIRATION_MS`| Refresh token expiration (ms) | `604800000` (7 days) |
| `COOKIE_SECURE` | Enable HTTPS cookie secure flag | `true` |
| `COOKIE_SAME_SITE` | Cookie SameSite policy | `Lax` |
| `CORS_ALLOWED_ORIGINS` | Permitted frontend domains | `https://saathi.app,https://www.saathi.app` |

### Frontend Configuration (Vercel)

| Variable | Description | Example |
|---|---|---|
| `NEXT_PUBLIC_API_BASE_URL` | Public backend REST API base URL | `https://api.saathi.app/api` |
| `NEXT_PUBLIC_WS_URL` | Public WebSocket endpoint | `wss://api.saathi.app/ws-saathi` |

---

## 3. Database Migration Strategy

- Migrations are managed automatically on backend startup via **Flyway** (`classpath:db/migration/V1` to `V9`).
- `baseline-on-migrate` is enabled to ensure zero downtime on existing databases.
- Flyway migrations are versioned and immutable.

---

## 4. Health & Readiness Probes

| Endpoint | Type | Check Performed | Expected Response |
|---|---|---|---|
| `GET /api/health` | Liveness Probe | Service uptime | `HTTP 200` (`status: UP`) |
| `GET /api/health/ready` | Readiness Probe | Database connectivity + Redis status | `HTTP 200` (`database: UP`, `redis: UP` or `DEGRADED`) |

If PostgreSQL is down, `/api/health/ready` returns `HTTP 503 Service Unavailable`. If Redis is down, the system continues serving requests in graceful fallback mode (`status: DEGRADED_READY`).

---

## 5. Rollback & Disaster Recovery Strategy

1. **Database Backups**:
   - Supabase automatically provides Point-In-Time Recovery (PITR) and daily automated snapshots.
2. **Zero Downtime Deployments**:
   - Blue-Green container deployments on Render ensure the new version passes `/api/health/ready` before routing live traffic.
3. **Rollback**:
   - Rollback is executed by reverting the deployment artifact in Render / Vercel to the previous stable release commit.
