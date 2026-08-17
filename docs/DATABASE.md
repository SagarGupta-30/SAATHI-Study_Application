# Saathi Database Architecture Specification

> **Product Identity**: Saathi ("Study together. Grow together.")  
> **Database Engine**: PostgreSQL 16  
> **ORM & Persistence**: Spring Data JPA / Hibernate  
> **Migration Tool**: Flyway (`db/migration/V1__initial_schema.sql`)

---

## 1. Entity Overview & Schema Design

The Saathi relational database is structured into 18 core domain entities across 9 functional modules.

### 1.1 Users & Privacy Module
- **`users`**: Master user store. Contains `id` (UUID), `email` (UNIQUE), `password_hash`, `first_name`, `last_name`, `display_name`, `profile_image_url`, `institution`, `timezone`, `status`, `created_at`, `updated_at`.
- **`user_privacy_settings`**: Granular visibility controls (`schedule_visibility`, `session_visibility`, `stats_visibility`: `PRIVATE`, `PARTNERS_ONLY`, `PUBLIC`).

### 1.2 Partner Management Module
- **`partner_connections`**: Active buddy relationships between two users. Has unique constraint `(user_id, partner_id)` and check constraint `user_id <> partner_id`.
- **`partner_requests`**: Connection invite requests between a `sender_id` and `receiver_id` with statuses (`PENDING`, `ACCEPTED`, `REJECTED`, `CANCELLED`).

### 1.3 Subject Management Module
- **`subjects`**: User-custom or global academic/competitive subjects (`id`, `user_id`, `name`, `code`, `color_code`, `category`, `is_custom`).

### 1.4 Goals & Shared Goals Module
- **`goals`**: Personal and shared study targets (`id`, `user_id`, `subject_id`, `title`, `description`, `target_date`, `status`, `priority`, `goal_type`).
- **`shared_goal_participants`**: Join table mapping multiple participants to a shared goal (`goal_id`, `user_id`, `status`, `joined_at`).

### 1.5 Schedule System (Timetables & Daily Schedules)
- **`timetable_entries`**: Recurring weekly template entries (`day_of_week`, `start_time`, `end_time`, `title`, `activity_type`, `visibility`).
- **`daily_schedules`**: Actual planned daily activities for specific calendar dates (`schedule_date`, `start_time`, `end_time`, `status`, `source_timetable_entry_id`). Enables comparison between **Planned Time** vs **Actual Study Time**.

### 1.6 Study Sessions & Shared Focus Module
- **`study_sessions`**: Individual focus sessions (`user_id`, `subject_id`, `goal_id`, `daily_schedule_id`, `start_time`, `end_time`, `planned_duration_minutes`, `actual_duration_minutes`, `session_type`, `status`, `notes`).
- **`shared_study_sessions`**: Multi-participant focus rooms (`host_id`, `subject_id`, `title`, `session_type`, `session_state`).
- **`shared_session_participants`**: Individual participation records (`shared_session_id`, `user_id`, `joined_at`, `left_at`, `participation_duration_minutes`).

### 1.7 Notifications Module
- **`notifications`**: Targeted user alerts (`user_id`, `actor_id`, `type`, `title`, `message`, `reference_id`, `reference_type`, `is_read`, `read_at`).

### 1.8 Communication & Encouragement Module
- **`chat_messages`**: Partner study messages (`sender_id`, `receiver_id`, `content`, `is_read`).
- **`encouragements`**: Lightweight session focus boosts (`sender_id`, `receiver_id`, `session_id`, `preset_key`, `custom_note`).

### 1.9 Analytics & Achievements Module
- **`study_streaks`**: Active study streak counters (`user_id`, `current_streak_days`, `longest_streak_days`, `last_study_date`).
- **`achievements`**: Gamification badges (`code`, `title`, `description`, `category`, `badge_level`).
- **`user_achievements`**: Unlocked user milestones (`user_id`, `achievement_id`, `progress`, `is_unlocked`, `earned_at`).

---

## 2. Database Relationships

```
User (1) ─── (1) UserPrivacySettings
User (1) ─── (N) PartnerConnection
User (1) ─── (N) PartnerRequest
User (1) ─── (N) Subject
Subject (1) ─── (N) Goal ─── (N) SharedGoalParticipant
Subject (1) ─── (N) TimetableEntry ─── (N) DailySchedule
Subject (1) ─── (N) StudySession
User (1) ─── (N) SharedStudySession ─── (N) SharedSessionParticipant
User (1) ─── (N) Notification
User (1) ─── (N) ChatMessage
User (1) ─── (N) Encouragement
User (1) ─── (1) StudyStreak
User (1) ─── (N) UserAchievement ─── (1) Achievement
```

---

## 3. Important Constraints & Rules

1. **UUID Primary Keys**: All tables use 128-bit UUID primary keys (`UUID` type in PostgreSQL).
2. **UTC Timestamps**: All timestamp columns are stored as `TIMESTAMP WITH TIME ZONE` in UTC.
3. **Foreign Key Integrity**: All relationships enforce clear foreign key integrity with explicit cascade deletion rules (`ON DELETE CASCADE` for parent-child ownership, `ON DELETE SET NULL` for optional references).
4. **Partner Self-Connection Prevention**: Check constraint `user_id <> partner_id` prevents self-connections.
5. **Pair Uniqueness**: Unique index `(user_id, partner_id)` prevents duplicate active connections between the same pair of users.

---

## 4. Indexing Strategy

Multi-column indexes are placed on primary query paths:
- `idx_users_email`: Fast lookup by email address during authentication/login.
- `idx_partner_conn_user` & `idx_partner_conn_partner`: Partner buddy list lookups.
- `idx_daily_sched_user_date`: Efficient daily timetable rendering for a user on a given date.
- `idx_sessions_user_start`: Date-range queries for study time aggregations and session history.
- `idx_notifications_user_read`: Unread notification badge queries.
- `idx_chat_conversation`: Sequential conversation rendering by `(sender_id, receiver_id, created_at)`.

---

## 5. Planned Analytics Derivation Strategy

To avoid redundant data duplication and stale aggregated counters, Saathi derives analytics dynamically from core transactional records:

1. **Daily / Weekly Focus Time**: `SUM(actual_duration_minutes)` from `study_sessions` grouped by `user_id` and date range (`start_time BETWEEN :start AND :end`) where `status = 'COMPLETED'`.
2. **Subject-wise Breakdown**: `SUM(actual_duration_minutes)` from `study_sessions` grouped by `subject_id`.
3. **Schedule Adherence Rate**: Ratio of completed `daily_schedules` to total planned `daily_schedules` for a date range.
4. **Goal Completion Rate**: Percentage of completed `goals` vs total `goals` target.

---

## 6. Migration Strategy

- **Tool**: Flyway
- **Location**: `backend/src/main/resources/db/migration`
- **Initial Version**: `V1__initial_schema.sql`
- **Rule**: DDL changes are strictly versioned via sequential Flyway migrations (`V2__...`, `V3__...`). Manual DDL execution on production databases is forbidden.
