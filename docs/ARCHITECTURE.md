# Saathi System Architecture Specification

## 1. System Overview & Product Identity

**Saathi** ("Study together. Grow together.") is a modern SaaS study accountability platform. The application empowers students, exam aspirants, developers, and mentors to systematically structure their study lifecycle:

```
  PLAN  ➜  SCHEDULE  ➜  STUDY  ➜  TRACK  ➜  ANALYZE  ➜  IMPROVE
```

The system adds a human accountability layer throughout this process, focusing on subtle buddy interactions (start-together sessions, study streaks, schedule adherence, encouragement alerts) rather than romantic or social media distractions.

---

## 2. High-Level System Architecture

```
                                  ┌────────────────────────┐
                                  │ Next.js Frontend App   │
                                  │ (Vercel Deployment)    │
                                  └───────────┬────────────┘
                                              │
                                   HTTP REST  │  WebSockets / STOMP
                                  /api/*      │  /ws-saathi
                                              ▼
                                  ┌────────────────────────┐
                                  │ Spring Boot Backend    │
                                  │ Java 21 + Security 6   │
                                  │ (Render Deployment)    │
                                  └────┬──────────────┬────┘
                                       │              │
                    Spring Data JPA /  │              │ Redis Lettuce /
                    HikariCP           │              │ Presence State
                                       ▼              ▼
                          ┌────────────────┐    ┌────────────────┐
                          │ PostgreSQL 16  │    │ Redis Cache    │
                          │ (Supabase)     │    │ (Upstash)      │
                          └────────────────┘    └────────────────┘
```

---

## 3. Tier Responsibilities & Layout Architecture

### 3.1 Frontend Tier (`frontend/`)
- **Framework**: Next.js 16 (App Router), TypeScript, Tailwind CSS, shadcn/ui.
- **Theme Provider**: `ThemeProvider.tsx` with Light / Dark / System modes and `localStorage` persistence (`saathi_theme`).
- **App Layout Shell**: `AppLayout.tsx` wrapping Sidebar (`Sidebar.tsx`), Header (`Header.tsx`), and main workspace content.
- **Routes**:
  - `/` — Landing page shell with live API health status ping.
  - `/login` — Sign-in page.
  - `/register` — Account registration page.
  - `/account` — Legacy account verification profile page.
  - `/dashboard` — Authenticated dashboard with live focus session metrics, What's Next action card, and functional feature cards.
  - `/planning` — Daily Planning Command Center (What's Next priority hierarchy, progress tracking, interactive goal checklist, daily routine schedule, and inline single-day rescheduling).
  - `/analytics` — Study analytics and evidence-based insights dashboard.
  - `/notifications` — Notifications center with All/Unread filtering, mark as read, delete, and real-time alerts.
  - `/activity` — Chronological day-grouped study and accountability activity timeline feed.
  - `/profile` — Profile management, partner privacy controls, and smart reminder preferences / quiet hours.
  - `/subjects` — Custom subject CRUD management.
  - `/focus` — Interactive Focus Timer with Pomodoro presets, circular SVG countdown, pause/resume/finish controls, and active session recovery.
  - `/focus/history` — Paginated study session history log.
  - `/focus/shared/[sessionId]` — Start Together synchronized focus room.
  - `/partner` — Partner hub with live presence, search, and connections.
  - `/partner/[userId]` — Partner profile, schedule, accountability stats, and privacy-filtered activity feed.
  - `/goals` — Goal management.
  - `/schedule` — Daily timeline and weekly timetable.

### 3.2 Backend Tier (`backend/`)
- **Framework**: Java 21 LTS, Spring Boot 3.4, Spring Security 6, Spring Data JPA, Hibernate.
- **Migration Engine**: Flyway (`db/migration/V1`–`V9`).
- **Focus Engine**: Timestamp-validated active duration calculator, interval auditor (`study_session_intervals`), state machine (`PLANNED`, `RUNNING`, `PAUSED`, `COMPLETED`, `CANCELLED`), active session conflict guard (`409 CONFLICT`).
- **Real-Time Engine**: Spring WebSocket STOMP broker (`/topic`, `/queue`, `/user`) + Redis ephemeral presence storage.
- **Analytics Engine**: On-demand timezone-aware metrics aggregation, study streak computation, schedule adherence formula, and evidence-based insight generators (`com.saathi.analytics.service.AnalyticsService`).
- **Notification & Activity Engine**: Decoupled persistent actionable notifications (`NotificationService`) with WebSocket dispatch, and tamper-proof immutable timeline chronicle (`ActivityService`) with deduplication and partner privacy governance.
- **Smart Reminders & Planning Engine**: Idempotent, deterministic candidate-driven background scheduler (`ReminderService`, `ReminderSchedulerService`), quiet hours enforcement, timezone calculations, and Daily Planning Command Center service (`DailyPlanningService`).

---

## 4. Modular Backend Package Breakdown

```
com.saathi/
├── common/             # Global DTOs (ApiResponse), GlobalExceptionHandler, WebConfig CORS, Enums
├── health/             # Operational health check endpoint (GET /api/health)
├── auth/               # Registration, Login, JWT verification, Refresh tokens, Security Filters
├── user/               # User, UserPrivacySettings Entities, UserService, UserPrivacyService, UserController
├── subject/            # Subject Entity, SubjectService, SubjectController, Subject DTOs
├── session/            # StudySession, StudySessionInterval, SharedStudySession Entities & Services
├── presence/           # PresenceService (Redis + Fallback), WebSocketConfig, WebSocketAuthChannelInterceptor
├── partner/            # PartnerConnection & PartnerRequest Entities, Repositories & Services
├── goal/               # Goal & SharedGoalParticipant Entities & Repositories
├── schedule/           # TimetableEntry & DailySchedule Entities & Repositories
├── planning/           # DailyPlanningService, DailyPlanningController, What's Next & Planning DTOs
├── reminder/           # UserReminderPreferences Entity & Repo, ReminderService, ReminderSchedulerService, ReminderController
├── analytics/          # StudyStreak, Achievement Entities, AnalyticsService, StudyStreakService, AnalyticsController
├── notification/       # Notification Entity, Repository, Service, Controller & DTOs
├── activity/           # ActivityEvent Entity, Repository, Service, Controller & DTOs
└── chat/               # ChatMessage & Encouragement Entities & Repositories
```
