# Saathi Start Together — Shared Study Sessions

## 1. Overview

"Start Together" allows connected study partners to initiate synchronized focus sessions, stay accountable, and study simultaneously.

---

## 2. Shared Session Lifecycle

```
[ Host sends Invite ]
        ↓
     WAITING  ────────(Decline / Cancel)────────> CANCELLED
        ↓
 (Partner Accepts)
        ↓
     ACTIVE <======(Pause / Resume)======> PAUSED
        ↓                                     ↓
 (Finish / Time Up)                    (Finish / Time Up)
        ↓                                     ↓
    COMPLETED                             COMPLETED
```

---

## 3. Authoritative Server-Side Timing & Individual Participation

1. **Authoritative Server Clock**:
   - The server maintains `plannedDurationSeconds`, `actualStartTime`, `totalPausedDurationSeconds`, and `lastPausedAt`.
   - Remaining time is calculated dynamically:
     $$\text{remaining} = \max(0, \text{planned} - (\text{now} - \text{actualStart} - \text{totalPaused}))$$
   - The browser calculates display time locally using server timestamps and synchronizes state over `/topic/shared-sessions/{sessionId}`.

2. **Individual Participation & PostgreSQL Persistence**:
   - When an invitation is accepted, individual `StudySession` records are created in PostgreSQL for both host and partner.
   - When a participant leaves early or finishes the session, their exact join-to-leave duration (minus pauses) is computed and saved in `shared_session_participants.participation_duration_seconds` and updated in their individual `study_sessions` record.
   - Shared study sessions seamlessly contribute to the student's individual study history, daily stats, and goal tracking.

---

## 4. REST API Reference

| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/api/shared-sessions/invite` | Host invites an active study partner |
| `POST` | `/api/shared-sessions/{id}/accept` | Partner accepts invitation; starts session & creates individual sessions |
| `POST` | `/api/shared-sessions/{id}/decline` | Partner declines invitation; cancels session |
| `POST` | `/api/shared-sessions/{id}/pause` | Host pauses synchronized timer |
| `POST` | `/api/shared-sessions/{id}/resume` | Host resumes synchronized timer |
| `POST` | `/api/shared-sessions/{id}/finish` | Host completes and saves session metrics |
| `POST` | `/api/shared-sessions/{id}/leave` | Participant leaves session early; records individual study duration |
| `GET` | `/api/shared-sessions/{id}` | Get full session state and participant roster |
