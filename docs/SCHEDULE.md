# Saathi Schedule & Timetable Architecture

## 1. Product Identity & Philosophy

**Brand:** Saathi  
**Tagline:** Study together. Grow together.

The Schedule & Timetable system in Saathi powers the core productivity loop:
$$\text{Weekly Timetable} \longrightarrow \text{Daily Plan} \longrightarrow \text{Actual Focus Sessions} \longrightarrow \text{Planned vs Actual Tracking} \longrightarrow \text{Schedule Adherence}$$

It answers three fundamental questions for learners:
1. *"What did I plan to do?"*
2. *"What did I actually do?"*
3. *"How consistently did I follow my plan?"*

---

## 2. Two-Layer Schedule Architecture

Saathi separates recurring routines from concrete daily executions using two distinct concepts:

### A. Weekly Timetable Entry (`timetable_entries`)
Represents recurring weekly schedules (e.g., *“Every Monday 09:00–10:30 Operating Systems Lecture”*, *“Every weekday 18:00–19:00 DSA Practice”*).

Key properties:
- `user_id` (UUID, owner)
- `day_of_week` (`MONDAY`, `TUESDAY`, ..., `SUNDAY`)
- `start_time` & `end_time` (`LocalTime`, e.g., `09:00`, `10:30`)
- `title` (max 150 chars)
- `activity_type` (`STUDY`, `CLASS`, `ASSIGNMENT`, `BREAK`, `MEAL`, `EXERCISE`, `SLEEP`, `PERSONAL`, `OTHER`)
- `subject_id` (optional, foreign key to user's subjects)
- `is_active` (`BOOLEAN`, default `true` — can be paused/resumed without deletion)
- `notes` (optional text)

### B. Daily Schedule Entry (`daily_schedules`)
Represents a concrete scheduled activity block for a specific calendar date (e.g., *“August 18, 2026 18:00–19:00 DSA Practice”*).

Key properties:
- `user_id` (UUID, owner)
- `schedule_date` (`LocalDate`, e.g., `2026-08-18`)
- `start_time` & `end_time` (`LocalTime`)
- `title` (max 150 chars)
- `activity_type` (`STUDY`, `CLASS`, `ASSIGNMENT`, etc.)
- `status` (`PLANNED`, `IN_PROGRESS`, `COMPLETED`, `SKIPPED`, `CANCELLED`)
- `subject_id` (optional foreign key)
- `goal_id` (optional foreign key to `goals`)
- `source_timetable_entry_id` (optional foreign key tracking the originating timetable entry)
- `notes` (optional text)

---

## 3. Daily Schedule Generation Strategy

When a user views their daily schedule for a date (`GET /api/schedule/daily?date=YYYY-MM-DD`), Saathi automatically generates missing daily schedule entries from active timetable routines.

### Generation Rules:
1. **Day-of-Week Resolution:** The calendar date is resolved to its corresponding day-of-week (`date.getDayOfWeek()`).
2. **Active Routines Retrieval:** All active (`is_active = true`) timetable entries for that user and weekday are retrieved in chronological order.
3. **Idempotency & Duplicate Prevention:**
   - If a daily schedule entry with `source_timetable_entry_id == timetable.id` already exists on that date, it is **never duplicated**.
   - If a manual entry occupies the exact time slot, generation gracefully avoids conflicts.
4. **Preservation of User Modifications:** If a user edits the title, times, notes, or status of an auto-generated daily schedule item, their edits remain completely preserved on subsequent page loads and refreshes.

---

## 4. Conflict & Overlap Prevention (409 Conflict)

To maintain realistic and actionable study plans, Saathi strictly prevents overlapping schedules for the same user:

- **Timetable Overlaps:** Any attempt to create or update an active timetable entry that overlaps with an existing active routine on the same weekday for the same user is rejected with **HTTP 409 Conflict**.
- **Daily Schedule Overlaps:** Any attempt to create or update a daily schedule block that overlaps with an existing non-cancelled daily activity on the same date for the same user is rejected with **HTTP 409 Conflict**.
- **Adjacent Blocks Permitted:** Contiguous schedule blocks (e.g., `09:00–10:00` and `10:00–11:00`) do not overlap and are fully supported.
- **Overlap Logic:**
  $$\text{Overlap} \iff \text{start}_1 < \text{end}_2 \land \text{start}_2 < \text{end}_1$$

---

## 5. Daily Schedule State Machine

```
               ┌───────────────┐
               │    PLANNED    │
               └──┬───┬───┬───┬┘
                  │   │   │   │
        start()   │   │   │   │ cancel()
       ┌──────────┘   │   │   └──────────┐
       │              │   │              │
       ▼              │   │ complete()   ▼
┌─────────────┐       │   └─────────▶ ┌───────────┐
│ IN_PROGRESS │───────┼──────────────▶│ COMPLETED │
└──────┬──────┘       │               └───────────┘
       │              │ skip()
       │              ▼
       │       ┌─────────────┐
       └──────▶│   SKIPPED   │
               └─────────────┘
```

- `PLANNED` $\rightarrow$ `IN_PROGRESS` (via `/start` API or starting a linked focus session)
- `IN_PROGRESS` $\rightarrow$ `COMPLETED` (via `/complete` API or completing a linked focus session)
- `PLANNED` / `IN_PROGRESS` $\rightarrow$ `SKIPPED` (via `/skip` API)
- `PLANNED` / `IN_PROGRESS` $\rightarrow$ `CANCELLED` (via `/cancel` API)
- `COMPLETED`, `SKIPPED`, and `CANCELLED` are terminal states. Invalid transitions return **HTTP 409 Conflict**.

---

## 6. Planned vs Actual Tracking & Adherence Formula

### Planned Study Duration
The total scheduled duration of all non-cancelled study-related activities (`STUDY`, `CLASS`, `ASSIGNMENT`) on a given date:
$$\text{Planned Study Duration} = \sum_{s \in \text{Study Schedules}} (\text{end}_s - \text{start}_s)$$

### Actual Study Duration
The total time spent in completed focus study sessions on that date, combined with completed scheduled study blocks:
$$\text{Actual Study Duration} = \max\left(\sum \text{Session Actual Seconds} / 60, \sum_{s \in \text{Completed Study Schedules}} \text{Planned Mins}_s\right)$$

### Schedule Adherence Percentage
$$\text{Adherence \%} = \frac{\text{Completed Planned Study Duration}}{\text{Planned Study Duration}} \times 100$$

- Non-study activities (`BREAK`, `MEAL`, `EXERCISE`, `SLEEP`, `PERSONAL`, `OTHER`) are excluded from the adherence calculation.
- If $\text{Planned Study Duration} = 0$, adherence is safely reported as $0.0\%$ (avoiding division by zero).

---

## 7. Study Session Integration

When starting an individual focus session via `/api/study/sessions`, the user can optionally link the session to an existing scheduled study block (`dailyScheduleId`):
1. **Ownership Validation:** Server validates that the referenced `dailyScheduleId` belongs to the authenticated user.
2. **Auto-Start:** The linked daily schedule item transitions from `PLANNED` to `IN_PROGRESS`.
3. **Auto-Completion:** When the focus session is marked `COMPLETED`, the linked daily schedule item is automatically transitioned to `COMPLETED`.

---

## 8. REST API Summary

### Timetable (`/api/schedule/timetable`)
| Method | Path | Description |
|---|---|---|
| `GET` | `/api/schedule/timetable` | Get all timetable routines sorted by weekday & start time |
| `POST` | `/api/schedule/timetable` | Create a new recurring routine (overlap checked) |
| `GET` | `/api/schedule/timetable/{id}` | Get single routine by ID |
| `PATCH` | `/api/schedule/timetable/{id}` | Update routine fields |
| `DELETE` | `/api/schedule/timetable/{id}` | Delete routine |
| `PATCH` | `/api/schedule/timetable/{id}/toggle` | Toggle active/inactive state |

### Daily Schedule (`/api/schedule/daily`)
| Method | Path | Description |
|---|---|---|
| `GET` | `/api/schedule/daily?date=YYYY-MM-DD` | Get daily schedule & adherence summary (auto-generates missing routines) |
| `POST` | `/api/schedule/daily` | Create custom daily activity block (overlap checked) |
| `GET` | `/api/schedule/daily/{id}` | Get single daily schedule item |
| `PATCH` | `/api/schedule/daily/{id}` | Update daily schedule item |
| `DELETE` | `/api/schedule/daily/{id}` | Delete daily schedule item |
| `POST` | `/api/schedule/daily/{id}/start` | Transition to `IN_PROGRESS` |
| `POST` | `/api/schedule/daily/{id}/complete` | Transition to `COMPLETED` |
| `POST` | `/api/schedule/daily/{id}/skip` | Transition to `SKIPPED` |
| `POST` | `/api/schedule/daily/{id}/cancel` | Transition to `CANCELLED` |
| `GET` | `/api/schedule/daily/summary?date=YYYY-MM-DD` | Get planned-vs-actual adherence summary |

---

## 9. Security & Privacy Preparation

- **Zero-Trust Frontend:** User IDs are never accepted from request payloads; the authenticated user is strictly derived from Spring Security JWT principal.
- **Cross-Entity Guards:** Subjects, Goals, and Daily Schedules referenced in any request are validated server-side to guarantee ownership by the authenticated user.
- **Privacy Architecture:** Data retrieval services are designed so future partner-facing APIs can cleanly inspect the user's `scheduleVisibility` setting before exposing schedules.
