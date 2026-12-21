# AI-Powered Support Ticket System

A full-stack customer support ticket system built with **Java 17, Spring Boot 3, MySQL 8, React (Vite)**, and **Google Gemini AI**. Users can raise support tickets, agents can triage and respond, admins can manage users and view dashboard analytics, and Gemini AI automatically suggests ticket categories, priorities, and draft replies with safe fallbacks.

---

## Features

- **JWT Authentication & Security** — Register, login, BCrypt password hashing, stateless JWT Bearer authentication, and protected React routes.
- **Role-Based Access Control (RBAC)** — Distinct permissions for `USER`, `AGENT`, and `ADMIN` enforced on both the backend (`@PreAuthorize` + ownership checks) and frontend UI.
- **Ticket Management & Search** — Create, view, edit, update status, assign agents, delete safely (cascading comments inside a transaction), filter by `status`, `priority`, and case-insensitive `category`, and search by `keyword` across title and description.
- **Threaded Comments** — Nested discussion thread per ticket (`/api/tickets/{ticketId}/comments`) ordered oldest-first.
- **AI-Powered Triage & Draft Replies (Google Gemini)** — If `category` or `priority` is omitted when creating a ticket, Gemini suggests them (normalized strictly to `GENERAL`, `BILLING`, `TECHNICAL`, `ACCOUNT`, `OTHER` and `LOW`, `MEDIUM`, `HIGH`). If Gemini is unavailable, times out, or returns invalid output, it logs one safe warning and falls back to `GENERAL` / `MEDIUM`. Agents/Admins can also request human-in-the-loop draft replies.
- **Admin Dashboard & User Management** — List/filter users, promote/demote roles (with self-demotion protection), and view live ticket counts by status and priority.
- **Responsive React Frontend** — Clean, mobile-friendly UI with Axios interceptors (auto-attaching JWT and redirecting to `/login` on `401`), loading/empty states, and pagination.
- **Unit Tests** — Service-layer JUnit 5 + Mockito tests covering auth, AI triage/fallback, and ownership rules.

---

## Tech Stack

| Layer | Technology |
|---|---|
| Backend | Java 17, Spring Boot 3.4.5, Spring Web, Spring Data JPA, Spring Security, Validation, Lombok, Maven |
| Authentication | JJWT `0.12.6` (HMAC-SHA256 stateless JWT) + BCrypt |
| Database | MySQL 8 |
| AI Integration | Google Gemini REST API (`gemini-3.5-flash-lite` via Spring `RestClient`) |
| Frontend | React 18, Vite 6, React Router 6, Axios, Plain Responsive CSS |
| Testing | JUnit 5, Mockito |

---

## Architecture & Request Flow

```text
React Frontend (http://localhost:5173)
   │  Axios attaches: Authorization: Bearer <JWT>
   ▼
Spring Boot Backend (http://localhost:8080)
   ├── CorsConfig + SecurityConfig (allows localhost:5173, stateless)
   ├── JwtAuthenticationFilter (verifies JWT signature & loads user from DB)
   ├── Controllers (Auth, Ticket, Comment, Admin, Ai, Health)
   ├── Services (business rules, ownership checks, @Transactional)
   │      ├── Repositories (Spring Data JPA) ──► MySQL 8 (ticket_db)
   │      └── AiService (RestClient + x-goog-api-key header) ──► Google Gemini API
   └── GlobalExceptionHandler (returns consistent JSON errors)
```

**Example flow (`POST /api/tickets` with only `title` and `description`):**
1. React sends the JSON request through `axiosClient` with `Authorization: Bearer <token>`.
2. Spring Security validates the JWT via `JwtAuthenticationFilter` and sets the logged-in user.
3. `TicketController` validates input (`@Valid`) and calls `TicketService.createTicket(...)`.
4. Since `category` and `priority` are empty, `TicketService` calls `AiService.triageTicket(...)` (outside `@Transactional` so no DB connection is held open during the HTTP call).
5. `AiService` calls Google Gemini using the `x-goog-api-key` header, normalizes the response to uppercase allowed values, or falls back to `GENERAL` / `MEDIUM` on any error.
6. `TicketRepository.save(...)` inserts the new `OPEN` ticket into MySQL, and the backend returns `201 Created` JSON to React.

---

## User Roles

| Role | Capabilities |
|---|---|
| `USER` | Register/login, create tickets, view/edit **own** tickets, search/filter own tickets, comment on own tickets, delete own comments, call `/api/ai/triage`. |
| `AGENT` | Everything `USER` can do, plus view **all** tickets, search/filter all tickets, update ticket status, assign tickets to agents/admins, comment on any ticket, generate AI draft replies. |
| `ADMIN` | Full access: everything `AGENT` can do, plus delete any ticket or comment, list/filter all users, change user roles (cannot self-demote), and access the Admin Dashboard stats. |

---

## Windows Setup Guide

### Prerequisites
- **JDK 17** (recommended for Spring Boot 3.4 + Lombok)
- **MySQL 8** running on `localhost:3306`
- **Maven** (or IntelliJ IDEA's bundled Maven)
- **Node.js 18+**

### 1. Create the MySQL Database
Open MySQL Workbench or the MySQL CLI and run:
```sql
CREATE DATABASE ticket_db;
```
Hibernate automatically creates/updates the `users`, `tickets`, and `comments` tables when the backend starts (`ddl-auto=update`).

### 2. Generate a Base64 JWT Secret
Run this in **PowerShell** (generates a strong 256-bit random key):
```powershell
$bytes = New-Object byte[] 32
[System.Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
[Convert]::ToBase64String($bytes)
```
Copy the output string — never commit it to Git.

### 3. Set Environment Variables (Windows)

| Variable | Required? | Default / Example |
|---|---|---|
| `DB_USERNAME` | Yes | `<your-mysql-username>` |
| `DB_PASSWORD` | Yes | `<your-mysql-password>` |
| `JWT_SECRET` | Yes | `<base64-string-from-step-2>` |
| `GEMINI_API_KEY` | Optional | `<your-google-ai-studio-key>` *(if unset, AI falls back to `GENERAL` / `MEDIUM`)* |
| `DB_URL` | Optional | `jdbc:mysql://localhost:3306/ticket_db` |
| `JWT_EXPIRATION_MS` | Optional | `86400000` (24 hours) |
| `GEMINI_MODEL` | Optional | `gemini-3.5-flash-lite` |
| `GEMINI_BASE_URL` | Optional | `https://generativelanguage.googleapis.com/v1beta` |

**PowerShell (current terminal session):**
```powershell
$env:DB_USERNAME="<your-mysql-username>"
$env:DB_PASSWORD="<your-mysql-password>"
$env:JWT_SECRET="<your-base64-jwt-secret>"
$env:GEMINI_API_KEY="<your-gemini-api-key>"
```

**Or in IntelliJ IDEA:**
Go to **Run → Edit Configurations → TicketSystemApplication → Environment variables** and paste:
```text
DB_USERNAME=<your-mysql-username>;DB_PASSWORD=<your-mysql-password>;JWT_SECRET=<your-base64-jwt-secret>;GEMINI_API_KEY=<your-gemini-api-key>
```

### 4. Run the Backend
- **IntelliJ IDEA:** Open the project folder (Project SDK = **JDK 17**), reload Maven, and run `TicketSystemApplication`.
- **Terminal:**
  ```powershell
  mvn spring-boot:run
  ```
Verify at `http://localhost:8080/api/health` → `Application is running`.

### 5. Run the Frontend
Open a second terminal:
```powershell
cd frontend
npm.cmd install
npm.cmd run dev
```
*(Use `npm` instead of `npm.cmd` in Command Prompt or if PowerShell script execution is enabled.)*

Open `http://localhost:5173` in your browser.

### 6. Run Unit Tests
```powershell
mvn test
```
Or right-click `src/test/java/com/ticketsystem/service` in IntelliJ IDEA → **Run 'Tests in service'**.

---

## How to Make a User an Admin

1. Register a normal account via the React app (or `POST /api/auth/register`). Public signup always assigns `ROLE_USER` for security.
2. Promote the first admin in MySQL:
   ```sql
   USE ticket_db;
   UPDATE users SET role = 'ADMIN' WHERE email = 'your-email@example.com';
   ```
3. Log out and log back in on the frontend so the UI picks up the `ADMIN` role.
4. From then on, that admin can promote other users to `AGENT` or `ADMIN` via `PATCH /api/admin/users/{id}/role`.

---

## API Endpoints

All endpoints except `/api/health`, `/api/auth/register`, and `/api/auth/login` require header:
`Authorization: Bearer <jwt_token>`

### Health & Auth
| Method | Endpoint | Access | Description |
|---|---|---|---|
| `GET` | `/api/health` | Public | Health check (`"Application is running"`) |
| `POST` | `/api/auth/register` | Public | Register a new `USER` and return JWT |
| `POST` | `/api/auth/login` | Public | Login with email/password and return JWT |
| `GET` | `/api/auth/me` | Authenticated | Get logged-in user's profile |

### Tickets
| Method | Endpoint | Access | Description |
|---|---|---|---|
| `POST` | `/api/tickets` | Authenticated | Create ticket (`category` & `priority` optional — Gemini auto-fills) |
| `GET` | `/api/tickets` | Authenticated | List/search tickets (`?keyword=&status=&priority=&category=`); `USER` sees own only |
| `GET` | `/api/tickets/{id}` | Owner / `AGENT` / `ADMIN` | Get ticket details |
| `PUT` | `/api/tickets/{id}` | Owner / `ADMIN` | Edit ticket title, description, category, priority |
| `PATCH` | `/api/tickets/{id}/status` | `AGENT` / `ADMIN` | Update ticket status |
| `PATCH` | `/api/tickets/{id}/assign` | `AGENT` / `ADMIN` | Assign ticket to an `AGENT` or `ADMIN` |
| `DELETE` | `/api/tickets/{id}` | `ADMIN` | Delete ticket and its comments |

### Comments
| Method | Endpoint | Access | Description |
|---|---|---|---|
| `POST` | `/api/tickets/{ticketId}/comments` | Owner / `AGENT` / `ADMIN` | Add a comment to a ticket |
| `GET` | `/api/tickets/{ticketId}/comments` | Owner / `AGENT` / `ADMIN` | List ticket comments (oldest first) |
| `DELETE` | `/api/tickets/{ticketId}/comments/{commentId}` | Author / `ADMIN` | Delete a comment |

### AI Assistance
| Method | Endpoint | Access | Description |
|---|---|---|---|
| `POST` | `/api/ai/triage` | Authenticated | Preview AI-suggested category & priority |
| `POST` | `/api/tickets/{ticketId}/ai-reply` | `AGENT` / `ADMIN` | Generate a draft reply for human review |

### Admin
| Method | Endpoint | Access | Description |
|---|---|---|---|
| `GET` | `/api/admin/users` | `ADMIN` | List all users (optional `?role=AGENT`) |
| `PATCH` | `/api/admin/users/{id}/role` | `ADMIN` | Promote/demote a user role (blocks self-demotion) |
| `GET` | `/api/admin/stats` | `ADMIN` | Dashboard counts (totals, status, priority) |

---

## Screenshots

> Add your screenshots inside a `docs/screenshots/` folder and replace the placeholders below:

- **Login & Register:** `![Login Page](docs/screenshots/login.png)`
- **Ticket List & Filters:** `![Ticket List](docs/screenshots/tickets.png)`
- **Create Ticket (AI Auto-Triage):** `![Create Ticket](docs/screenshots/create-ticket.png)`
- **Ticket Detail & Comments:** `![Ticket Detail](docs/screenshots/ticket-detail.png)`
- **Admin Dashboard:** `![Admin Dashboard](docs/screenshots/admin-dashboard.png)`
