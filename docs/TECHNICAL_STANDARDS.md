# Lexis Diary — Unchanging Technical Standards

**Project:** Secure Legal Case, Client & Court Diary Management System  
**Purpose:** Single source of truth for fixed architectural, security, database, API, and workflow rules across the project.

---

## 1. Locked Technology Stack

| Layer | Technology | Notes |
| :--- | :--- | :--- |
| **Backend** | Java 21, Spring Boot 4.1.1 | Built with Maven Wrapper (`./mvnw` / `mvnw.cmd`) |
| **Security** | Spring Security, BCrypt, JJWT | Stateless JWT Bearer authentication |
| **Database** | PostgreSQL 18 | Relational store; UTC timestamps |
| **Migrations** | Flyway | Versioned SQL migrations under `backend/src/main/resources/db/migration/` |
| **ORM** | Spring Data JPA / Hibernate | `spring.jpa.hibernate.ddl-auto=validate` |
| **Frontend** | React 19, Vite 8, Tailwind CSS 4 | ESLint 10 for lint checks |
| **Containers** | Docker & Docker Compose | `compose.yaml` and `compose.dev.yaml` |

---

## 2. Backend Architecture & Package Conventions

All backend Java code lives under `com.legal.diary_backend` and follows a strict layered structure:

```text
com.legal.diary_backend
├── config/       # SecurityConfig and framework configuration
├── controller/   # REST controllers (HTTP routing, request validation, DTO mapping)
├── dto/          # Request and response records/classes (never expose JPA entities directly)
├── entity/       # JPA entities mapped to Flyway-managed tables
├── exception/    # Custom exceptions and global ApiExceptionHandler
├── repository/   # Spring Data JPA repositories
├── security/     # JWT service, filter, AppRole, AuthenticatedUser, error handlers
└── service/      # Business logic, state transitions, and access-control checks
```

### Layering Rules
- **Controllers** must not contain business logic or direct repository calls; they delegate to **Services** and return **DTOs**.
- **Entities** must never be returned directly in API responses (especially `User` / `password_hash`).

---

## 3. Database & Flyway Migration Rules

- **Schema ownership:** Flyway owns all schema changes. Hibernate is set to `validate` and must never auto-alter tables (`ddl-auto=validate`).
- **Immutability of applied migrations:** Never edit a migration file that has already been committed/applied (such as `V1__create_initial_schema.sql`). Always create a new versioned file (`V2__...sql`, `V3__...sql`).
- **Development seed data:** Test roles and users live only in `backend/src/main/resources/db/dev-seed/R__dev_seed_users.sql` and are loaded **only** when the `dev` profile is active (`SPRING_PROFILES_ACTIVE=dev`). Never enable the `dev` profile in production.
- **Timezone:** Store dates/times consistently in UTC in the database; display and schedule reminders in **Asia/Colombo (`UTC+05:30`)**.

---

## 4. Authentication, Roles & Confidentiality Rules

### Authentication
- **Stateless JWT:** Clients authenticate via `POST /api/v1/auth/login` and send `Authorization: Bearer <token>` on every protected request.
- **Password hashing:** Passwords are always hashed with **BCrypt** and never logged or returned in any response.
- **Secrets management:** `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, and `JWT_SECRET` (minimum 32 characters) must be supplied via environment variables or `application-local.properties` (git-ignored). Never commit secrets.

### Allowed Login Roles (`AppRole`)
- `SENIOR_LAWYER` (`ROLE_SENIOR_LAWYER`) — Chamber Head / full firm oversight (includes Administrator View).
- `JUNIOR_LAWYER` (`ROLE_JUNIOR_LAWYER`) — Assigned cases, hearings, diary notes, and documents.
- `CLERK` (`ROLE_CLERK`) — Client intake, initial case filing, scheduling, and document uploads.

### Case-Level Authorization (Zero-Trust Backend)
- **Never rely on frontend hiding alone.** Every protected endpoint must inject `@AuthenticationPrincipal AuthenticatedUser currentUser`.
- **List endpoints** must filter results by `currentUser.userId()` and `currentUser.role()` at the service/repository layer.
- **Single-record endpoints** (case details, hearings, diary notes, documents) must verify that `currentUser` is either `SENIOR_LAWYER` or assigned to that `caseId` in `case_assignments` (or holds an approved access grant). Unauthorized requests must return `403 Forbidden`.
- **Audit trail (`activity_history`):** Append-only. Application code must only `INSERT` and `SELECT` audit records—never `UPDATE` or `DELETE` them.

---

## 5. API & Error Handling Standards

- **Base URL prefix:** `/api/v1/...`
- **Standard error JSON format:**
  ```json
  {
    "status": 401,
    "error": "Unauthorized",
    "message": "Clear, user-safe message"
  }
  ```
- **No stack traces or internal details** may be leaked in API error responses.
- **Validation:** Use Jakarta Bean Validation (`@Valid`, `@NotBlank`, etc.) on request DTOs.

---

## 6. Git & CI Workflow Rules

- **Protected branches:** Never commit or push directly to `main` or `dev`.
- **Feature branches:** Always branch off an up-to-date `dev` branch using:
  - `feature/<short-name>` for backend/frontend features
  - `docs/<short-name>` for documentation
  - `fix/<short-name>` for bug fixes
- **Before opening a Pull Request to `dev`:**
  - Backend compiles and tests pass (`./mvnw test`).
  - Frontend lint and build pass (`npm run lint`, `npm run build`).
  - GitHub Actions CI checks must pass before merging.
