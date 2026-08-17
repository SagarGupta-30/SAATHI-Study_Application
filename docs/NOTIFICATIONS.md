# Saathi Notifications System

## 1. Overview

The **Saathi Notifications System** provides real-time, actionable alerts to users regarding:
- Study partner requests and acceptances
- Real-time study invitations (Start Together)
- Goal reminders & completions
- Schedule reminders & skipped routines
- Streak & study milestone recognitions

Notifications answer the student's core question: **"What needs my immediate attention or action?"**

---

## 2. Notification Data Model

Notifications are persisted permanently in PostgreSQL:

| Column | Type | Description |
|---|---|---|
| `id` | `UUID` | Primary Key |
| `user_id` | `UUID` | Recipient user ID (indexed) |
| `actor_id` | `UUID` | Triggering user ID (e.g. partner who sent request) |
| `type` | `VARCHAR(50)` | `NotificationType` enum |
| `title` | `VARCHAR(255)` | Short, bold notification headline |
| `message` | `TEXT` | Descriptive action message |
| `reference_id` | `UUID` | Context ID (e.g. session ID, partner request ID) |
| `reference_type` | `VARCHAR(50)` | Context entity type (`PARTNER_REQUEST`, `SHARED_STUDY_SESSION`, etc.) |
| `is_read` | `BOOLEAN` | Read status (`false` by default) |
| `read_at` | `TIMESTAMP` | Timestamp when marked as read |
| `created_at` | `TIMESTAMP` | Timestamp when notification was created |

---

## 3. Supported Notification Types

- `PARTNER_REQUEST`: Inbound study partner request received.
- `PARTNER_ACCEPTED`: Outbound partner request accepted by partner.
- `PARTNER_REMOVED`: Study partner disconnected.
- `STUDY_INVITATION`: Real-time Start Together study session invitation.
- `STUDY_STARTED`: Shared study session started by partner.
- `STUDY_PAUSED`: Shared study session paused by partner.
- `STUDY_COMPLETED`: Shared study session completed by partner.
- `GOAL_REMINDER`: Approaching target date for planned goal.
- `GOAL_COMPLETED`: Milestone reached on goal completion.
- `SCHEDULE_REMINDER`: Upcoming planned timetable block.
- `SCHEDULE_COMPLETED`: Successful finish of a scheduled block.
- `SCHEDULE_SKIPPED`: Notification of a missed/skipped block.
- `STREAK_MILESTONE`: Recognition of 3, 7, 14, 30, 60, 100-day streaks.
- `ENCOURAGEMENT`: Motivational reminders.

---

## 4. REST API Endpoints

### 1. List Notifications
`GET /api/notifications?unread={boolean}&page={page}&size={size}`
- Returns paginated list of `NotificationDto` items ordered by `createdAt DESC`.

### 2. Get Unread Count
`GET /api/notifications/unread-count`
- Returns `{ unreadCount: number }` for the header badge counter.

### 3. Mark Notification as Read
`POST /api/notifications/{id}/read`
- Marks a single notification as read.

### 4. Mark All Notifications as Read
`POST /api/notifications/read-all`
- Bulk updates all unread notifications for the authenticated user to read.

### 5. Delete Notification
`DELETE /api/notifications/{id}`
- Permanently deletes a single notification owned by the authenticated user.

---

## 5. Real-Time WebSocket Delivery

- **STOMP Destination**: `/user/{userId}/queue/notifications`
- Upon new notification creation, the server pushes the `NotificationDto` payload over WebSocket.
- The frontend context updates the unread badge count and displays a live dropdown item.
- On reconnect, the frontend reconciles with `GET /api/notifications/unread-count`.
