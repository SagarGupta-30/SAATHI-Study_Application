# Saathi Daily Planning Command Center Specification

## 1. Objective & Philosophy

The **Daily Planning Command Center** (`/planning`, `GET /api/planning/today`) serves as Saathi's proactive daily operational hub. While the **Analytics** subsystem answers *"How did I perform in the past?"*, the **Planning** subsystem answers:

> **"What should I study next?"**
> **"What did I miss?"**
> **"What is due soon?"**
> **"What did I plan for today?"**
> **"Did I complete today's study plan?"**

---

## 2. Next-Activity Determination Algorithm

The `DailyPlanningService` evaluates the student's current local state and selects the single most urgent, actionable next step using a strict **Priority Hierarchy**:

```
Priority 1: IN_PROGRESS Schedule Block
             └─ "Currently in progress" ➜ [OPEN_FOCUS]

Priority 2: Active Running/Paused Study Session
             └─ "Active study session running" ➜ [OPEN_FOCUS]

Priority 3: Upcoming Scheduled Study/Class Block (ending > localTime)
             └─ "Starts in X minutes" / "Starts now" ➜ [START_FOCUS]

Priority 4: Overdue Incomplete Goal
             └─ "Overdue goal requiring attention" ➜ [OPEN_GOALS]

Priority 5: Next Upcoming Routine Activity (e.g. personal/exercise)
             └─ "Upcoming scheduled activity" ➜ [NONE]

Priority 6: All Scheduled Study Blocks Completed
             └─ "All Planned Study Completed" ➜ [NONE]

Priority 7: No Study Blocks Scheduled
             └─ "Plan your study schedule" ➜ [PLAN_SCHEDULE]
```

### JSON Response Schema (`NextActivityDto`)

```json
{
  "type": "UPCOMING_STUDY",
  "title": "DSA Practice",
  "subjectName": "Computer Science",
  "subjectColor": "#4F46E5",
  "startTime": "18:00:00",
  "endTime": "19:00:00",
  "durationMinutes": 60,
  "entityId": "123e4567-e89b-12d3-a456-426614174000",
  "actionType": "START_FOCUS",
  "reason": "Starts in 15 minutes"
}
```

---

## 3. Daily Briefing & Summary Metrics

The endpoint `GET /api/planning/today/summary` provides a concise executive summary for dashboards and morning briefings:

```json
{
  "date": "2026-08-17",
  "plannedStudyMinutes": 180,
  "completedStudyMinutes": 80,
  "remainingStudyMinutes": 100,
  "totalGoals": 4,
  "completedGoals": 2,
  "nextActivityTitle": "DSA Practice",
  "nextActivityTime": "18:00:00",
  "nextActivityAction": "START_FOCUS",
  "adherencePercentage": 67
}
```

---

## 4. Timetable Generation & Rescheduling Rules

1. **Idempotent Day Generation**:
   - On first access to a date, `ScheduleService.generateDailyScheduleForDate(user, date)` inspects active `TimetableEntry` records for that day of week.
   - Generates missing `DailySchedule` rows with `PLANNED` status.
   - Skips time slots occupied by manual entries.
2. **Safe Rescheduling (`POST /api/planning/reschedule/{id}`)**:
   - Rescheduling a daily block modifies **only** the `DailySchedule` record for that specific date.
   - **The underlying recurring `TimetableEntry` is left completely unchanged.**
   - Validates that `startTime < endTime` and checks for overlap against other scheduled blocks on that date.

---

## 5. REST API Endpoints

| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/api/planning/today` | Comprehensive Daily Command Center payload |
| `GET` | `/api/planning/today/summary` | Compact daily briefing metrics |
| `POST` | `/api/planning/reschedule/{id}` | Reschedule a daily block without altering weekly timetable |
