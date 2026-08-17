# Saathi Focus & Study Session Engine Specification

> **Product Identity**: Saathi ("Study together. Grow together.")  
> **Backend Engine**: Java 21, Spring Boot 3.4, Spring Security 6, PostgreSQL 16  
> **Frontend Engine**: Next.js 16 (App Router), TypeScript, Tailwind CSS

---

## 1. Overview & Core Philosophy

The Focus & Individual Study Session Engine records and validates student study focus time.

```
       [ PLANNED ]
            │
            ▼ (startSession)
       [ RUNNING ] ◄────────┐
         │     │            │
 (pause) │     │ (complete) │ (resume)
         ▼     │            │
       [ PAUSED ] ──────────┘
         │     │
         │     └────────────┐
         ▼ (cancel)         ▼ (complete)
    [ CANCELLED ]      [ COMPLETED ]
```

---

## 2. Server-Validated Time Calculation & Recovery

### 2.1 Server Source of Truth
Frontend timers are visual representation overlays. The backend server tracks timestamps (`started_at`, `last_resumed_at`, `accumulated_seconds`) and `study_session_intervals` (`started_at`, `ended_at`, `duration_seconds`) to calculate active elapsed study time.

- When `RUNNING`: `current_elapsed = accumulated_seconds + (now - last_resumed_at)`.
- When `PAUSED`: `current_elapsed = accumulated_seconds`.
- When `COMPLETED`: `actual_duration_seconds = accumulated_seconds + final_segment`.

### 2.2 Active Session Conflict Guard (`409 CONFLICT`)
A user can have at most **one active session** (`status == RUNNING || status == PAUSED`).
Attempting to start another session while an active session exists returns:
- **HTTP Status**: `409 CONFLICT`
- **JSON Error**: `"You already have an active study session. Complete or cancel it before starting a new one."`

### 2.3 Active Session Recovery
`GET /api/study/sessions/active` returns the current active session (`RUNNING` or `PAUSED`). On browser refresh or page load, `/focus` queries this endpoint to restore active session state and resume the visual timer.

---

## 3. Database Architecture (`V3__study_sessions.sql`)

### 3.1 `study_sessions` Table Enhancements
- `last_resumed_at`: `TIMESTAMP WITH TIME ZONE`
- `accumulated_seconds`: `INT NOT NULL DEFAULT 0`
- `planned_duration_seconds`: `INT NOT NULL DEFAULT 1500`
- `actual_duration_seconds`: `INT NOT NULL DEFAULT 0`
- `objective`: `TEXT`

### 3.2 `study_session_intervals` Supporting Table
- `id`: `UUID PRIMARY KEY`
- `session_id`: `UUID REFERENCES study_sessions(id) ON DELETE CASCADE`
- `started_at`: `TIMESTAMP WITH TIME ZONE NOT NULL`
- `ended_at`: `TIMESTAMP WITH TIME ZONE`
- `duration_seconds`: `INT DEFAULT 0`

### 3.3 Database Indexes
- `idx_study_sessions_user_created` (`user_id`, `created_at DESC`)
- `idx_study_sessions_user_status` (`user_id`, `status`)
- `idx_study_sessions_user_subject` (`user_id`, `subject_id`, `created_at DESC`)
- `idx_session_intervals_session` (`session_id`)

---

## 4. REST API Endpoint Contracts

- `POST /api/study/sessions` — Start new study session (`201 CREATED`).
- `GET /api/study/sessions/active` — Active session recovery (`200 OK`).
- `GET /api/study/sessions/today` — Summary for dashboard metrics (`200 OK`).
- `GET /api/study/sessions` — Paginated history (`page`, `size`, `subjectId`, `status`).
- `GET /api/study/sessions/{id}` — Get single session details.
- `POST /api/study/sessions/{id}/pause` — Pause running session.
- `POST /api/study/sessions/{id}/resume` — Resume paused session.
- `POST /api/study/sessions/{id}/complete` — Complete session & save actual duration.
- `POST /api/study/sessions/{id}/cancel` — Cancel session.
