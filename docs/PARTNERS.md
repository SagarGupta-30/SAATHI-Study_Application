# Saathi — Study Partner & Connection System Architecture

## 1. Overview & Philosophy

Saathi's **Study Partner & Connection System** provides a professional, distraction-free study and accountability layer for students, classmates, exam prep partners, mentors, and peers.

Saathi is strictly a study and productivity platform. Relationships are structured for mutual academic progress, scheduled focus sessions, and transparent daily accountability.

```
       [ User Search / Discovery ]
                   │
                   ▼
       [ Send Partner Request ] ──(Cancel)──> [ CANCELLED ]
                   │
                   ▼
         [ PENDING REQUEST ]
           │             │
       (Accept)       (Reject)
           │             │
           ▼             ▼
  [ ACTIVE CONNECTION ] [ REJECTED ]
           │
       (Remove)
           │
           ▼
      [ REMOVED ]
```

---

## 2. Relational Schema & Migration

### PostgreSQL 16 Tables (`V1__initial_schema.sql` & `V6__partner_connections.sql`)

```sql
-- Partner Requests Table
CREATE TABLE partner_requests (
    id UUID PRIMARY KEY,
    sender_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    receiver_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_request_not_self CHECK (sender_id <> receiver_id)
);

-- Partner Connections Table
CREATE TABLE partner_connections (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    partner_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    established_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_partner_connection_pair UNIQUE (user_id, partner_id),
    CONSTRAINT chk_partner_not_self CHECK (user_id <> partner_id)
);
```

### Composite Indexes (`V6__partner_connections.sql`)
- `idx_partner_conn_user_status`: `(user_id, status)` for instantaneous retrieval of a student's active study partners.
- `idx_partner_conn_pair_status`: `(user_id, partner_id, status)` for O(1) partner authorization checks.
- `idx_partner_req_pair_status`: `(sender_id, receiver_id, status)` for request state verification and duplicate prevention.

---

## 3. Privacy & Access Control Model

Every user controls access to their study footprint via `UserPrivacySettings`:

| Field | Enum Values | Description |
|---|---|---|
| `schedule_visibility` | `PUBLIC`, `PARTNERS_ONLY`, `PRIVATE` | Governs access to planned daily timetable and scheduled study blocks. |
| `session_visibility` | `PUBLIC`, `PARTNERS_ONLY`, `PRIVATE` | Governs real-time focus snapshot (e.g., "Focusing on Algorithms"). |
| `stats_visibility` | `PUBLIC`, `PARTNERS_ONLY`, `PRIVATE` | Governs aggregated focus seconds, adherence %, and completed goals. |

### Server-Side Privacy Evaluation Rules
1. **Unconnected User Access**: Returns `403 Forbidden` if an unconnected user queries another user's schedule, stats, or detailed profile.
2. **Private Settings**: If an active partner queries a resource set to `PRIVATE`, the server returns `403 Forbidden` for schedules/stats, or a masked payload `{ "status": "PRIVATE" }` for live study presence.
3. **Partners Only**: Active partners receive full planned timetable data and daily adherence summaries.

---

## 4. REST API Specification

### User Discovery
- `GET /api/partners/search?q={query}&page=0&size=10`: Search students by display name, real name, institution, or email (excluding self and omitting sensitive credentials). Each result includes current relationship status (`NONE`, `REQUEST_SENT`, `REQUEST_RECEIVED`, `CONNECTED`).

### Request Lifecycle
- `POST /api/partners/requests`: Send a study partner request (`{ "userId": "..." }`).
- `GET /api/partners/requests/incoming`: List pending requests received by authenticated student.
- `GET /api/partners/requests/outgoing`: List pending requests sent by authenticated student.
- `POST /api/partners/requests/{id}/accept`: Accept request (transactionally establishes bidirectional active connection).
- `POST /api/partners/requests/{id}/reject`: Decline pending request.
- `POST /api/partners/requests/{id}/cancel`: Cancel pending outgoing request.

### Partner Management & Accountability
- `GET /api/partners`: List authenticated student's active study partners.
- `DELETE /api/partners/{partnerId}`: Disconnect study partnership.
- `GET /api/partners/{partnerId}`: Detailed profile with privacy-filtered data.
- `GET /api/partners/{partnerId}/schedule?date=YYYY-MM-DD`: Privacy-gated daily schedule.
- `GET /api/partners/{partnerId}/stats/today`: Privacy-gated focus stats and adherence percentage.
- `GET /api/partners/{partnerId}/study-status`: Live study session state snapshot (`STUDYING`, `OFFLINE`, or `PRIVATE`).

---

## 5. Security & Edge Case Handling

1. **Self Request Prevention**: Database CHECK constraint `chk_request_not_self` + server-side validation rejecting requests to self with `400 Bad Request`.
2. **Duplicate Prevention**: Rejects duplicate pending requests in either direction with `409 Conflict`.
3. **Authorized Transitions**: Only the target recipient can accept or reject an incoming request; only the original sender can cancel an outgoing request.
4. **Bidirectional Consistency**: When a request is accepted, connections in both directions (`A -> B` and `B -> A`) are written within an atomic `@Transactional` boundary.
