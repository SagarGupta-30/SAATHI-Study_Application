# Saathi Analytics & Productivity Insights Specification

## 1. Overview & Philosophy

The **Saathi Analytics Engine** gives students and study partners clear, evidence-based visibility into their study volume, daily trends, subject distribution, schedule adherence, and consistency streaks.

### Core Architectural Principles
1. **Zero Redundancy & No Table Bloat**: Metrics are calculated dynamically from primary relational tables (`study_sessions`, `study_session_intervals`, `goals`, `daily_schedules`, `shared_study_sessions`, `shared_session_participants`, `study_streaks`).
2. **Timezone Accuracy**: All day boundaries and study streak calculations strictly respect the student's profile timezone (`ZoneId`).
3. **Evidence-Based Insights**: Real metrics back every recommendation without speculative or hallucinated claims.
4. **Partner Privacy Enforcement**: Partner analytics endpoints enforce strict authorization and user privacy settings (`statsVisibility != PRIVATE`).

---

## 2. API Endpoints Reference

All endpoints are rooted under `/api/analytics` and require JWT authentication (`Authorization: Bearer <token>`).

| Method | Endpoint | Description | Query Parameters |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/analytics/overview` | Total study time, sessions count, avg duration, goal progress, schedule adherence %, streak, shared study time, and period-over-period comparisons. | `range=TODAY \| 7D \| 30D \| 90D` (default `7D`) |
| `GET` | `/api/analytics/study-trend` | Array of daily study volume and session counts for trend visualization. | `range=TODAY \| 7D \| 30D \| 90D` (default `7D`) |
| `GET` | `/api/analytics/subjects` | Breakdown of focus time and percentage distribution across user subjects. | `range=TODAY \| 7D \| 30D \| 90D` (default `30D`) |
| `GET` | `/api/analytics/sessions` | Deep dive into session metrics: completed, cancelled, average, longest, shortest, sessions/day, and shared session time. | `range=TODAY \| 7D \| 30D \| 90D` (default `30D`) |
| `GET` | `/api/analytics/goals` | Goals created, completed, active, overdue, cancelled, and completion rate. | `range=TODAY \| 7D \| 30D \| 90D` (default `30D`) |
| `GET` | `/api/analytics/schedule` | Planned study time, completed planned time, actual focus time, and adherence %. | `range=TODAY \| 7D \| 30D \| 90D` (default `7D`) |
| `GET` | `/api/analytics/streak` | Current streak, longest streak, last study date, and active status today. | None |
| `GET` | `/api/analytics/insights` | 2–5 evidence-based productivity insights (top subject, growth, adherence, streaks). | `range=TODAY \| 7D \| 30D \| 90D` (default `30D`) |
| `GET` | `/api/analytics/partner/{id}` | Privacy-governed partner analytics summary for active study partners. | `range=TODAY \| 7D \| 30D \| 90D` (default `30D`) |

---

## 3. Mathematical Formulations

### 3.1 Schedule Adherence
Only study-related timetable activities (`STUDY`, `CLASS`, `ASSIGNMENT`) are evaluated:
$$\text{Schedule Adherence (\%)} = \left( \frac{\sum \text{Planned Duration of Completed Study Blocks}}{\sum \text{Planned Duration of All Scheduled Study Blocks}} \right) \times 100$$

### 3.2 Study Streak
A qualifying study day is defined as a unique calendar date (within the student's configured timezone) having:
$$\ge 1 \text{ session with status } = \text{COMPLETED} \quad\text{OR}\quad \text{actualDurationSeconds} > 0$$
- If the last study date was **today** or **yesterday**, the streak is active and counts backwards across consecutive dates.
- If the last study date is older than yesterday, the current streak resets to 0 while preserving the longest streak record.

---

## 4. Frontend Architecture

- **Route**: `/analytics`
- **Component**: `AnalyticsDashboardPage` (`frontend/src/app/analytics/page.tsx`)
- **Key Widgets**:
  - Time range selector (`Today`, `7 Days`, `30 Days`, `90 Days`).
  - Top 6 KPI summary cards with period-over-period percentage delta indicators.
  - Interactive Daily Study Trend bar chart with hover tooltips.
  - Subject breakdown with colored progress bars and percentage tags.
  - Schedule performance & Goal progress cards.
  - Evidence-based productivity insight cards (`IMPROVEMENT`, `HIGHLIGHT`, `SCHEDULE`, `STREAK`).
