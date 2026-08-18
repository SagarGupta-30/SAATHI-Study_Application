# Saathi Production Cloud Deployment Guide

## 1. Target Deployment Topology

```
                       ┌────────────────────────┐
                       │ Vercel (Frontend)      │
                       │ Next.js 16 App Router  │
                       └───────────┬────────────┘
                                   │
                         HTTP REST │ WebSockets / STOMP
                         (HTTPS)   │ (WSS)
                                   ▼
                       ┌────────────────────────┐
                       │ Render (Backend)       │
                       │ Spring Boot 3.4 Java 21│
                       └────┬──────────────┬────┘
                            │              │
        PostgreSQL Relational│              │ Redis Ephemeral Presence & Rate Limiting
        (SSL / TLS)         │              │ (TLS / Upstash)
                            ▼              ▼
              ┌──────────────────┐   ┌──────────────────┐
              │ Supabase Managed │   │ Upstash Managed  │
              │ PostgreSQL 16    │   │ Redis (TLS)      │
              └──────────────────┘   └──────────────────┘
```

---

## 2. Deployment Rollout Order

To ensure a seamless zero-downtime deployment, deploy services in the following order:

1. **Step 1 — Managed PostgreSQL (Supabase)**:
   - Create a Supabase project (PostgreSQL 16).
   - Obtain the direct/transaction connection pooler JDBC URL: `jdbc:postgresql://<host>:5432/<database>?sslmode=require`.
2. **Step 2 — Managed Redis (Upstash)**:
   - Create an Upstash Redis database.
   - Obtain host, port (6379), and password. Ensure TLS is active.
3. **Step 3 — Deploy Backend Service (Render)**:
   - Create a Web Service on Render from the GitHub repository (`backend/Dockerfile` or Maven runtime).
   - Configure all required backend environment variables (listed below).
   - Render will build and launch Spring Boot with `SPRING_PROFILES_ACTIVE=prod`.
   - On first startup, **Flyway automatically executes migrations V1 through V9**.
   - Configure Health Check path: `/api/health`.
4. **Step 4 — Deploy Frontend Application (Vercel)**:
   - Import the `frontend` directory in Vercel.
   - Configure `NEXT_PUBLIC_API_URL` pointing to the live Render backend URL (`https://<render-backend-domain>`).
   - Configure `NEXT_PUBLIC_WS_URL` (`wss://<render-backend-domain>/ws`).
   - Deploy Next.js 16 frontend.
5. **Step 5 — Update Backend CORS on Render**:
   - Set `CORS_ALLOWED_ORIGINS` on Render to match the production Vercel domain (`https://saathi.app,https://<project>.vercel.app`).
   - Re-deploy/restart Render backend.

---

## 3. Required Environment Variables Specification

### Backend Configuration (Render / Container Runtime)

| Variable | Description | Example / Format |
|---|---|---|
| `PORT` | HTTP port assigned by Render | `8080` |
| `SPRING_PROFILES_ACTIVE` | Spring Boot active profile | `prod` |
| `DB_URL` | PostgreSQL JDBC Connection URL | `jdbc:postgresql://db.xxx.supabase.co:5432/postgres?sslmode=require` |
| `DB_USERNAME` | Database username | `postgres` |
| `DB_PASSWORD` | Database password | `<supabase-db-password>` |
| `SPRING_DATA_REDIS_HOST` | Redis host | `us1-xxx.upstash.io` |
| `SPRING_DATA_REDIS_PORT` | Redis port | `6379` |
| `SPRING_DATA_REDIS_PASSWORD` | Redis password | `<upstash-redis-password>` |
| `SPRING_DATA_REDIS_SSL_ENABLED` | Enable SSL/TLS for Redis | `true` |
| `JWT_SECRET` | 64+ char Hex Secret for HMAC-SHA256 (256-bit key) | `openssl rand -hex 32` |
| `JWT_ACCESS_EXPIRATION_MS` | JWT expiration (ms) | `900000` (15 min) |
| `JWT_REFRESH_EXPIRATION_MS`| Refresh token expiration (ms) | `604800000` (7 days) |
| `COOKIE_SECURE` | HTTPS cookie secure flag | `true` |
| `COOKIE_SAME_SITE` | Cookie SameSite policy | `Lax` |
| `CORS_ALLOWED_ORIGINS` | Permitted frontend domains (comma-separated) | `https://saathi.app,https://<project>.vercel.app` |

### Frontend Configuration (Vercel)

| Variable | Description | Example |
|---|---|---|
| `NEXT_PUBLIC_API_URL` | Public backend REST API base URL | `https://<render-backend-domain>` |
| `NEXT_PUBLIC_API_BASE_URL` | Optional alternate base API URL | `https://<render-backend-domain>/api` |
| `NEXT_PUBLIC_WS_URL` | Public WebSocket endpoint | `wss://<render-backend-domain>/ws` |

---

## 4. Generating Strong Production Secrets

To generate a secure 256-bit hexadecimal string for `JWT_SECRET`:
```bash
openssl rand -hex 32
```
Example output:
`d3b07384d113edec49eaa6238ad5ff00f8983fb9e9f6bfbfb677a2886f4a867c`

---

## 5. Database Migration Strategy

- Migrations are managed automatically on backend startup via **Flyway** (`classpath:db/migration/V1` to `V9`).
- `baseline-on-migrate` is enabled to ensure zero downtime on existing databases.
- Hibernate `ddl-auto` is set to `validate` in production — Hibernate will never execute DDL queries or alter tables automatically.
- Migrations are versioned and immutable.

---

## 6. Health & Readiness Probes

| Endpoint | Type | Check Performed | Expected Response |
|---|---|---|---|
| `GET /api/health` | Liveness Probe | Service uptime | `HTTP 200` (`status: UP`) |
| `GET /api/health/ready` | Readiness Probe | Database connectivity + Redis status | `HTTP 200` (`database: UP`, `redis: UP` or `DEGRADED`) |

If PostgreSQL is down, `/api/health/ready` returns `HTTP 503 Service Unavailable`. If Redis is down, the system continues serving requests in graceful fallback mode (`status: DEGRADED_READY`).

---

## 7. Rollback & Disaster Recovery Strategy

1. **Database Backups**:
   - Supabase automatically provides Point-In-Time Recovery (PITR) and daily automated snapshots.
2. **Zero Downtime Deployments**:
   - Blue-Green container deployments on Render ensure the new version passes `/api/health/ready` before routing live traffic.
3. **Rollback**:
   - Rollback is executed by reverting the deployment artifact in Render / Vercel to the previous stable release commit.
