# Saathi

> **Study together. Grow together.**

Saathi is a professional study and accountability platform designed for friends, classmates, siblings, study partners, mentors and students, exam preparation partners, university students, and professionals.

---

## 🚀 Product Philosophy

Saathi revolves around a continuous study execution cycle enhanced by a human accountability layer:

```
  PLAN  ➜  SCHEDULE  ➜  STUDY  ➜  TRACK  ➜  ANALYZE  ➜  IMPROVE
```

- **PLAN**: Define target subjects, daily objectives, and study milestones.
- **SCHEDULE**: Construct weekly timetables and structured focus blocks.
- **STUDY**: Maintain focus with Pomodoro timers and real-time partner presence.
- **TRACK**: Automatically log focus hours, active sessions, and study habits.
- **ANALYZE**: Review study breakdowns, schedule adherence, and productivity trends.
- **IMPROVE**: Refine routines with partner feedback and encouragement.

---

## 🛠️ Technology Stack

| Tier | Technologies |
| :--- | :--- |
| **Frontend** | Next.js 16, TypeScript, Tailwind CSS, STOMP / WebSocket client |
| **Backend** | Java 21, Spring Boot 3.4, Spring Security 6, Spring Data JPA, Spring WebSocket, Spring Data Redis, REST APIs |
| **Authentication** | JWT Access Tokens, SHA-256 Revocable Refresh Tokens via HttpOnly Cookies |
| **Database & Cache** | PostgreSQL 16 (Flyway Migrations `V1`–`V9`), Redis (Ephemeral Presence & Heartbeats) |
| **Real-Time** | WebSocket / STOMP protocol, Server-Authoritative Synchronized Timing, Smart Reminders Queue |
| **Deployment** | Vercel (Frontend), Render (Backend), Supabase (PostgreSQL), Upstash (Redis) |

---

## 🏗️ Project Architecture

```
saathi/
├── frontend/             # Next.js 16 (App Router + TypeScript + Tailwind CSS)
│   ├── src/app/
│   │   ├── dashboard/    # Authenticated Dashboard Shell (Live Focus, Schedule, What's Next & Activity)
│   │   ├── planning/     # Daily Planning Command Center (What's Next, Progress, Checklist & Rescheduling)
│   │   ├── analytics/    # Analytics & Evidence-Based Insights Dashboard
│   │   ├── notifications/# Notifications Center (All, Unread, Actionable Alerts)
│   │   ├── activity/     # Activity Feed Timeline (Day-Grouped Chronicle)
│   │   ├── focus/        # Interactive Focus Timer & Session Recovery
│   │   │   ├── history/  # Session History Log
│   │   │   └── shared/[sessionId]/ # Synchronized Shared Study Room (Start Together)
│   │   ├── goals/        # Personal, Daily & Weekly Learning Goals
│   │   ├── schedule/     # Daily Timeline & Planned vs Actual Tracking
│   │   │   └── timetable/# Weekly 7-Day Recurring Timetable
│   │   ├── partner/      # Study Partner Hub (Search, Requests, Live Presence Badges)
│   │   │   └── [userId]/ # Partner Profile & Accountability (Schedule, Stats, Activity & Start Together)
│   │   ├── profile/      # User Profile, Privacy Controls & Smart Reminders / Quiet Hours
│   │   ├── subjects/     # Subject Management CRUD Page
│   │   ├── login/        # Login Page
│   │   └── register/     # Registration Page
│   └── src/components/
│       ├── layout/       # Sidebar, Header (Notification Bell & Live Panel), and AppLayout Shell
│       └── shared/       # StudyInvitationModal (Non-intrusive Live Invitation Alerts)
├── backend/              # Spring Boot 3.4 REST API Service (Java 21)
├── docs/                 # System Architecture & Development Documentation
│   ├── ARCHITECTURE.md
│   ├── AUTHENTICATION.md # JWT & Refresh Token Security Specification
│   ├── DATABASE.md       # PostgreSQL Relational Data Model Specification
│   ├── USER_PROFILE.md   # User Profile, Privacy & Subject API Specification
│   ├── STUDY_SESSIONS.md # Focus & Study Session Engine Specification
│   ├── GOALS.md          # Goals & Planning Specification
│   ├── SCHEDULE.md       # Timetable & Planned-vs-Actual Specification
│   ├── PARTNERS.md       # Study Partner & Accountability Specification
│   ├── REALTIME.md       # Real-Time Presence & Heartbeat Specification
│   ├── SHARED_SESSIONS.md# Start Together Synchronized Session Specification
│   ├── ANALYTICS.md      # Analytics, Streaks & Evidence-Based Insights Specification
│   ├── NOTIFICATIONS.md  # Notifications API & WebSocket Specification
│   ├── ACTIVITY_FEED.md  # Activity Feed & Timeline Specification
│   ├── PLANNING.md       # Daily Planning & Next-Activity Algorithm Specification
│   ├── REMINDERS.md      # Smart Reminders, Idempotency & Quiet Hours Specification
│   ├── SECURITY.md       # Production Security Architecture & Threat Model
│   ├── DEPLOYMENT.md     # Production Cloud Deployment Guide
│   ├── PRODUCTION_CHECKLIST.md # Final Production Readiness Verification Checklist
│   └── DEVELOPMENT.md
└── README.md             # Project documentation
```

---

## ⚙️ Quick Start (Local Setup)

### 1. Run Backend (Spring Boot - Java 21)
```bash
cd backend
./mvnw spring-boot:run
```

### 2. Run Frontend (Next.js)
```bash
cd frontend
npm install
npm run dev
```
Visit `http://localhost:3000/login` to sign in, explore `/dashboard`, configure `/subjects`, start a focus session on `/focus`, and inspect logs on `/focus/history`.

---

## 📄 License
Production Architecture — Saathi Platform
