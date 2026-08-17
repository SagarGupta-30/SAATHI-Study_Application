# Saathi Real-Time Presence Architecture

## 1. Overview & Principles

Saathi employs a strict dual-tier data architecture to decouple permanent business records from ephemeral real-time state:

- **PostgreSQL 16**: Primary permanent business data source of truth (users, subjects, goals, individual sessions, timetable, partner connections).
- **Redis**: Ephemeral presence and heartbeat store (`saathi:presence:{userId}`, `saathi:heartbeat:{userId}`).
- **WebSocket / STOMP**: Low-latency bi-directional messaging protocol for presence broadcasts, study status transitions, and invitations.

---

## 2. Presence State Machine

```
               [ User Connects ]
                       ↓
                   +--------+
      +----------->| ONLINE |<-----------+
      |            +--------+            |
      |                 |                |
[ Finish / Cancel ]     | [ Start Study ]| [ Finish / Leave ]
      |                 ↓                |
      |           +----------+           |
      |           | STUDYING |           |
      |           +----------+           |
      |             |      ↑             |
      |     [ Pause ]      [ Resume ]    |
      |             ↓      |             |
      |            +--------+            |
      +------------| PAUSED |------------+
                   +--------+
                        |
            [ Disconnect / Timeout ]
                        ↓
                   +---------+
                   | OFFLINE |
                   +---------+
```

### States:
1. `ONLINE`: User is authenticated and active on the platform.
2. `STUDYING`: User is actively running an individual or shared study session.
3. `PAUSED`: User has temporarily paused their focus timer.
4. `OFFLINE`: User has disconnected or heartbeats have expired.

---

## 3. Ephemeral Redis Key Schema & TTL

- `saathi:presence:{userId}`: Serialized `UserPresenceDto` (`userId`, `displayName`, `status`, `lastSeen`, `currentSubjectName`, `currentSubjectColor`, `sharedSessionId`).
- `saathi:heartbeat:{userId}`: Timestamp key with a 60-second TTL.
- **Heartbeat Interval**: Frontend dispatches heartbeat ping to `POST /api/presence/heartbeat` every 30 seconds.
- **Resilience**: In test or standalone environments without Redis, `PresenceService` transparently degrades to a thread-safe `ConcurrentHashMap` cache.

---

## 4. WebSocket & STOMP Endpoints

### Endpoint:
- `/ws` (with fallback support).
- Authenticated via STOMP `CONNECT` frame containing `Authorization: Bearer <jwt_token>` header or `token` query param.

### Subscriptions:
- `/user/queue/presence`: Private 1:1 real-time presence events from connected partners.
- `/user/queue/invitations`: Real-time Start Together study invitations from partners.
- `/topic/presence`: System-wide presence updates (subject to privacy filters).
- `/topic/shared-sessions/{sessionId}`: Synchronized shared session events (`STARTED`, `PAUSED`, `RESUMED`, `COMPLETED`, `CANCELLED`, `PARTICIPANT_JOINED`, `PARTICIPANT_LEFT`).

---

## 5. Privacy Enforcement

Before any presence event is broadcast to partners:
- If the student's privacy setting `sessionVisibility == PRIVATE`, the system automatically masks `STUDYING` and `PAUSED` states to `ONLINE`, and clears subject details (`currentSubjectName = null`, `currentSubjectColor = null`).
- The student can always see their own actual status.
