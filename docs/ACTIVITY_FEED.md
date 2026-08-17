# Saathi Activity Feed System

## 1. Overview

The **Saathi Activity Feed System** provides a chronological, verified chronicle of significant productivity events:
- Completed focus sessions (with duration & subject)
- Completed goals
- Completed and skipped scheduled routine blocks
- Newly connected study partners
- Shared study sessions completed together
- Study streak milestones

The Activity Feed answers: **"What actually happened across my study journey and my partner network?"**

---

## 2. Decoupling: Notification vs Activity

| Concern | Notifications | Activity Feed |
|---|---|---|
| **Purpose** | Immediate alerts requiring user attention or action | Historical chronicle of completed study achievements |
| **Lifecycle** | Ephemeral, read/unread states, dismissible/deletable | Permanent, immutable ledger of accomplished work |
| **Delivery** | Direct user targeting + real-time WebSocket push | Paginated timeline queries + partner streams |
| **Privacy Scope** | Private to the recipient user | Visible to user & privacy-governed active study partners |

---

## 3. Database Schema (`activity_events`)

```sql
CREATE TABLE activity_events (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    actor_id UUID REFERENCES users(id) ON DELETE SET NULL,
    event_type VARCHAR(50) NOT NULL,
    description TEXT NOT NULL,
    entity_type VARCHAR(50),
    entity_id UUID,
    metadata TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_activity_user_created ON activity_events(user_id, created_at DESC);
CREATE INDEX idx_activity_actor_created ON activity_events(actor_id, created_at DESC);
CREATE INDEX idx_activity_event_type ON activity_events(event_type);
```

---

## 4. Deduplication Strategy

To prevent spam or duplicate entries on re-running or idempotent state updates:
1. **Entity-Level Guard**: Before inserting an event with a non-null `entity_id` (e.g. `study_session_id`, `goal_id`, `schedule_id`), the server checks `existsByUserIdAndEventTypeAndEntityId`.
2. **Streak Milestone Key**: Streak milestones use metadata keys (e.g. `STREAK_7`) checked via `existsByUserIdAndEventTypeAndMetadata`.

---

## 5. Partner Privacy Governance

When a partner queries `GET /api/activity/partner/{partnerId}`:
1. Active partnership status is verified (`status == ACTIVE`).
2. Partner's `UserPrivacySettings` are evaluated server-side:
   - If `sessionVisibility == PRIVATE`: Session descriptions are sanitized to generic text (e.g., *"Completed a study session."*), hiding subject and duration.
   - If `scheduleVisibility == PRIVATE`: Routine descriptions are sanitized to *"Completed a planned schedule block."*
3. Private metadata and internal IDs are masked.

---

## 6. REST API Endpoints

### 1. Get User Activity Timeline
`GET /api/activity?type={type}&startDate={date}&endDate={date}&page={page}&size={size}`
- Returns paginated list of `ActivityEventDto`.

### 2. Get Recent Activities
`GET /api/activity/recent?limit=5`
- Returns compact list of recent activities for dashboard widgets.

### 3. Get Partner Activity Stream
`GET /api/activity/partner/{partnerId}?page={page}&size={size}`
- Returns privacy-sanitized activity stream of an active study partner.
