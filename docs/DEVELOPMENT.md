# Saathi Developer Onboarding & Local Setup Guide

This guide describes how to run and develop the **Saathi** application locally.

---

## 1. Prerequisites

Ensure your machine has the following tools installed:

- **Java Development Kit (JDK)**: Java 21 or higher (`java -version`)
- **Apache Maven**: 3.9+ (`mvn -v`) or use `./mvnw` inside `backend/`
- **Node.js**: v20+ (`node -v`)
- **npm**: v10+ (`npm -v`)

---

## 2. Port Allocation & Application Routes

| Service / Endpoint | Port / Path | Description | Access |
| :--- | :--- | :--- | :--- |
| **Next.js Landing** | `3000` | `http://localhost:3000` | Public |
| **Login Page** | `3000` | `http://localhost:3000/login` | Public |
| **Register Page** | `3000` | `http://localhost:3000/register` | Public |
| **Dashboard** | `3000` | `http://localhost:3000/dashboard` | Protected |
| **User Profile** | `3000` | `http://localhost:3000/profile` | Protected |
| **Subjects** | `3000` | `http://localhost:3000/subjects` | Protected |
| **Focus Timer** | `3000` | `http://localhost:3000/focus` | Protected |
| **Session History** | `3000` | `http://localhost:3000/focus/history` | Protected |
| **Spring Boot Service** | `8080` | `http://localhost:8080` | Service Base |
| **Health Check** | `8080` | `GET /api/health` | Public |
| **Auth APIs** | `8080` | `POST /api/auth/*` | Mixed |
| **User Profile API** | `8080` | `GET / PATCH /api/users/me` | Protected |
| **User Privacy API** | `8080` | `GET / PATCH /api/users/me/privacy` | Protected |
| **Subjects API** | `8080` | `GET / POST / PATCH / DELETE /api/subjects` | Protected |
| **Study Sessions API** | `8080` | `POST / GET /api/study/sessions/*` | Protected |
| **PostgreSQL Database** | `5432` | `localhost:5432` | Database |

---

## 3. Running Backend (Spring Boot)

Navigate to `backend/` directory:

```bash
cd backend
```

### Build and Run Unit/Integration Tests
```bash
./mvnw clean test
```

### Start Spring Boot Application
```bash
./mvnw spring-boot:run
```

---

## 4. Running Frontend (Next.js)

Navigate to `frontend/` directory:

```bash
cd frontend
npm install
npm run dev
```

Open `http://localhost:3000/login` to sign in, explore the `/dashboard`, configure `/subjects`, start a focus timer on `/focus`, and view session history logs on `/focus/history`.
