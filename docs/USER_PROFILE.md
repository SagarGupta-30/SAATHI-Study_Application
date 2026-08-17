# Saathi User Profile, Privacy & Subject Specification

> **Product Identity**: Saathi ("Study together. Grow together.")  
> **Backend Engines**: Java 21, Spring Boot 3.4, Spring Security 6, PostgreSQL 16  
> **Frontend Engine**: Next.js 16 (App Router), TypeScript, Tailwind CSS

---

## 1. User Profile & Privacy Architecture

Saathi enforces strict separation between user-modifiable display profile attributes and server-managed account metadata.

### 1.1 Modifiable Profile Fields
- `firstName`: User's first name (Max 100 chars).
- `lastName`: User's last name (Max 100 chars).
- `displayName`: User's public handle / display name (Max 150 chars).
- `institution`: College, university, or organization name (Max 200 chars).
- `timezone`: UTC timezone string (e.g. `America/New_York`, `Asia/Kolkata`).

### 1.2 Immutable Account Attributes
- `id`: System-assigned UUID primary key.
- `email`: Normalized email address (email changes require future email verification workflow).
- `passwordHash`: BCrypt password hash.
- `status`: Account status enum (`ACTIVE`, `SUSPENDED`, `PENDING_VERIFICATION`).
- `role`: System authority enum (`ROLE_USER`, `ROLE_ADMIN`).
- `createdAt`: UTC creation timestamp.

---

## 2. API Endpoint Contracts

### 2.1 Get Authenticated User Profile
- **Endpoint**: `GET /api/users/me`
- **Access**: Protected (Requires `Authorization: Bearer <access_token>`)
- **Response** (`200 OK`):
  ```json
  {
    "success": true,
    "message": "User profile retrieved successfully",
    "data": {
      "id": "c1f7b8d4-5e92-4f32-8e11-1a2b3c4d5e6f",
      "email": "student@university.edu",
      "firstName": "Alex",
      "lastName": "Morgan",
      "displayName": "AlexM",
      "institution": "MIT",
      "timezone": "America/New_York",
      "status": "ACTIVE",
      "role": "ROLE_USER",
      "createdAt": "2026-08-17T17:00:00Z",
      "privacySettings": {
        "id": "9a8b7c6d-5e4f-3a2b-1c0d-9e8f7a6b5c4d",
        "scheduleVisibility": "PARTNERS_ONLY",
        "sessionVisibility": "PARTNERS_ONLY",
        "statsVisibility": "PARTNERS_ONLY"
      }
    }
  }
  ```

### 2.2 Update Profile Information
- **Endpoint**: `PATCH /api/users/me`
- **Access**: Protected
- **Request Body**:
  ```json
  {
    "firstName": "Alexander",
    "lastName": "Morgan-Smith",
    "displayName": "AlexMS",
    "institution": "Stanford University",
    "timezone": "America/Los_Angeles"
  }
  ```
- **Response** (`200 OK`): Returns updated `UserProfileResponse`.

### 2.3 Read & Update Privacy Settings
- **Endpoints**: `GET /api/users/me/privacy` & `PATCH /api/users/me/privacy`
- **Access**: Protected
- **Supported Visibilities**: `PRIVATE` (Only Me), `PARTNERS_ONLY` (Study Partners), `PUBLIC` (All Users).
- **Request Body**:
  ```json
  {
    "scheduleVisibility": "PUBLIC",
    "sessionVisibility": "PARTNERS_ONLY",
    "statsVisibility": "PRIVATE"
  }
  ```

---

## 3. Subject Management System

The Subject system allows users to categorize their learning material across four categories: `ACADEMIC`, `COMPETITIVE`, `SKILL`, and `PERSONAL`.

### 3.1 Subject Endpoints
- `GET /api/subjects` — Returns list of subjects owned by authenticated user.
- `POST /api/subjects` — Creates custom subject assigned to authenticated user.
- `PATCH /api/subjects/{id}` — Updates custom subject properties (name, code, colorCode, category).
- `DELETE /api/subjects/{id}` — Deletes custom subject.

### 3.2 Server-Side Ownership Rules
- Server verifies `subject.getUser().getId().equals(authenticatedUser.getId())` for all update and delete requests.
- Attempting to modify or delete another user's subject results in a `400 Bad Request` or `403 Forbidden` response. Cross-user data leakage is strictly prevented.
