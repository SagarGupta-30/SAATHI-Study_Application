# Saathi Authentication Architecture Specification

> **Product Identity**: Saathi ("Study together. Grow together.")  
> **Security Stack**: Spring Security 6, JJWT 0.12.6, BCrypt Password Encoding  
> **Token Strategy**: Short-lived JWT Access Tokens + Revocable Refresh Tokens via HttpOnly Cookies  
> **Database Engine**: PostgreSQL 16 (Flyway `V1__initial_schema.sql` + `V2__authentication.sql`)

---

## 1. Authentication Overview & Token Strategy

Saathi utilizes a stateless JWT access token architecture paired with secure, revocable refresh tokens stored in HttpOnly cookies:

```
                          ┌───────────────────────────┐
                          │ Next.js Client Application│
                          └─────────────┬─────────────┘
                                        │
           HTTP Authorization Header    │    HttpOnly Cookie
           "Bearer <access_token>"      │    "saathi_refresh_token"
           (Stored in JS Memory)        │    (Path=/api/auth)
                                        ▼
                          ┌───────────────────────────┐
                          │   Spring Boot Backend     │
                          │   Spring Security 6       │
                          └───────────────────────────┘
```

### 1.1 Access Tokens
- **Lifetime**: 15 minutes (`saathi.jwt.access-token-expiration-ms=900000`).
- **Signature**: HMAC-SHA256 with 256-bit secret key.
- **Storage**: Maintained strictly in JavaScript memory on the frontend (`memoryToken` in `client.ts`). **Never stored in `localStorage` or `sessionStorage`** to eliminate XSS vulnerability vectors.
- **Claims**:
  - `sub`: User ID (UUID string)
  - `email`: Normalized email string
  - `role`: Granted authority (e.g. `ROLE_USER`)
  - `iat` / `exp`: Issued-at and expiration timestamps

### 1.2 Refresh Tokens
- **Lifetime**: 7 days (`saathi.jwt.refresh-token-expiration-ms=604800000`).
- **Storage**: Transmitted as an `HttpOnly`, `SameSite=Lax` (or `Strict`), `Path=/api/auth` cookie named `saathi_refresh_token`.
- **Database Hashing**: Raw refresh tokens are **never stored in the database**. A SHA-256 hash (`token_hash`) is persisted in the `refresh_tokens` table.
- **Revocation**: Refresh tokens can be individually or globally revoked (`is_revoked = true`).

---

## 2. API Endpoints Contract

### 2.1 Register User
- **Endpoint**: `POST /api/auth/register`
- **Access**: Public
- **Request Body**:
  ```json
  {
    "email": "student@university.edu",
    "password": "Password123!",
    "firstName": "Jane",
    "lastName": "Doe",
    "displayName": "JaneD",
    "institution": "MIT",
    "timezone": "America/New_York"
  }
  ```
- **Response** (`201 Created`):
  ```json
  {
    "success": true,
    "message": "User registered successfully",
    "data": {
      "id": "c1f7b8d4-5e92-4f32-8e11-1a2b3c4d5e6f",
      "email": "student@university.edu",
      "firstName": "Jane",
      "lastName": "Doe",
      "displayName": "JaneD",
      "institution": "MIT",
      "timezone": "America/New_York",
      "status": "ACTIVE",
      "role": "ROLE_USER",
      "createdAt": "2026-08-17T17:00:00Z"
    }
  }
  ```
- **Error Response** (`400 Bad Request`): If email already exists or validation fails.

### 2.2 Login User
- **Endpoint**: `POST /api/auth/login`
- **Access**: Public
- **Request Body**:
  ```json
  {
    "email": "student@university.edu",
    "password": "Password123!"
  }
  ```
- **Response Header**: `Set-Cookie: saathi_refresh_token=<raw_token>; Path=/api/auth; HttpOnly; SameSite=Lax`
- **Response Body** (`200 OK`):
  ```json
  {
    "success": true,
    "message": "Login successful",
    "data": {
      "accessToken": "eyJhbGciOiJIUzI1NiJ9...",
      "tokenType": "Bearer",
      "expiresIn": 900,
      "user": {
        "id": "c1f7b8d4-5e92-4f32-8e11-1a2b3c4d5e6f",
        "email": "student@university.edu",
        "firstName": "Jane",
        "lastName": "Doe",
        "displayName": "JaneD",
        "status": "ACTIVE",
        "role": "ROLE_USER"
      }
    }
  }
  ```

### 2.3 Refresh Access Token
- **Endpoint**: `POST /api/auth/refresh`
- **Access**: Public (Requires `saathi_refresh_token` cookie)
- **Response Body** (`200 OK`):
  ```json
  {
    "success": true,
    "message": "Token refreshed successfully",
    "data": {
      "accessToken": "eyJhbGciOiJIUzI1NiJ9...",
      "tokenType": "Bearer",
      "expiresIn": 900,
      "user": { ... }
    }
  }
  ```

### 2.4 Logout
- **Endpoint**: `POST /api/auth/logout`
- **Access**: Public (Cookie cleared)
- **Behavior**: Marks active refresh token as revoked in database (`is_revoked = true`) and sends `Set-Cookie` with `Max-Age=0`.

### 2.5 Current Authenticated User (`/me`)
- **Endpoint**: `GET /api/auth/me`
- **Access**: Protected (Requires `Authorization: Bearer <access_token>`)
- **Response Body** (`200 OK`): Returns `UserDto` without password hash or internal credentials.

---

## 3. Security & Environmental Configuration

### 3.1 Local Development
- `COOKIE_SECURE=false` (Allows HttpOnly cookies over `http://localhost:3000` / `http://localhost:8080`).
- `COOKIE_SAME_SITE=Lax`

### 3.2 Production Deployment (Vercel + Render + Supabase)
- `COOKIE_SECURE=true` (Forces HTTPS transmission).
- `COOKIE_SAME_SITE=Strict` or `Lax`.
- `JWT_SECRET`: Overridden via Render secret environment variable.
