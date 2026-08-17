# Saathi Smart Reminders & Preferences Specification

## 1. Overview & Architecture

The **Smart Reminders System** (`com.saathi.reminder`) periodically evaluates existing business entities (`DailySchedule`, `Goal`, `StudyStreak`) and dispatches deterministic, timezone-aware notifications across REST and live WebSockets (`/user/{userId}/queue/notifications`).

---

## 2. Supported Reminder Types & Timing

| Reminder Type | Timing / Trigger Condition | Target Entity |
|---|---|---|
| `SCHEDULE_UPCOMING` | 15 minutes before study/class start time | `DailySchedule` (`PLANNED`) |
| `SCHEDULE_STARTING` | At start time of scheduled block | `DailySchedule` (`PLANNED`) |
| `SCHEDULE_MISSED` | After end time if block remained `PLANNED` | `DailySchedule` (`PLANNED`) |
| `GOAL_DUE_SOON` | 24 hours before target deadline | `Goal` (`TODO`, `IN_PROGRESS`) |
| `GOAL_OVERDUE` | Target deadline has passed without completion | `Goal` (`TODO`, `IN_PROGRESS`) |
| `DAILY_PLAN_SUMMARY` | Morning briefing window (08:00–12:00 local time) | Daily Plan Summary |
| `STUDY_STREAK` | Evening reminder (>= 19:00 local time) if streak active & 0 focus today | `StudyStreak` |

---

## 3. Idempotency & Duplicate Prevention

To prevent repetitive spam if the reminder evaluator runs multiple times, every reminder generates a unique, deterministic **Reminder Key**:

```
REMINDER:{type}:{entity_id}:{date_or_time_str}
```

### Examples:
- `REMINDER:SCHEDULE_UPCOMING:123e4567-...:2026-08-17T18:00`
- `REMINDER:SCHEDULE_STARTING:123e4567-...:2026-08-17T18:00`
- `REMINDER:SCHEDULE_MISSED:123e4567-...:2026-08-17`
- `REMINDER:GOAL_DUE_SOON:456e7890-...:2026-08-18`
- `REMINDER:GOAL_OVERDUE:456e7890-...`
- `REMINDER:DAILY_PLAN_SUMMARY:USER_UUID:2026-08-17`
- `REMINDER:STUDY_STREAK:USER_UUID:2026-08-17`

Before insertion, `NotificationService` checks:
```java
if (reminderKey != null && notificationRepository.existsByUserIdAndReminderKey(userId, reminderKey)) {
    return null; // Skip duplicate
}
```

---

## 4. User Preferences & Quiet Hours

User reminder preferences and quiet hours are persisted in the `user_reminder_preferences` table.

### Schema:
```sql
CREATE TABLE user_reminder_preferences (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL UNIQUE REFERENCES users(id) ON DELETE CASCADE,
    schedule_reminders_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    goal_reminders_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    daily_summary_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    streak_reminders_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    quiet_hours_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    quiet_hours_start TIME NOT NULL DEFAULT '22:00:00',
    quiet_hours_end TIME NOT NULL DEFAULT '07:00:00',
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);
```

### Quiet Hours Logic:
- Handles standard windows (`start < end`) and overnight windows (`start > end`, e.g. 22:00 → 07:00).
- Non-critical reminders are suppressed during quiet hours.

---

## 5. Timezone Handling

All time calculations resolve the student's stored `timezone` (`ZoneId.of(user.getTimezone())`, defaulting to `UTC` if unset). Scheduled blocks at 18:00 evaluate against 18:00 in the student's local region.

---

## 6. REST API Endpoints

| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/api/reminders/preferences` | Retrieve user's reminder preferences and quiet hours |
| `PUT` | `/api/reminders/preferences` | Update reminder preferences and quiet hours |
