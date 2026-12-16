# Internal Announcement Management System (IAMS)

A full-stack **Internal Announcement Management System** built with **Java Spring Boot**, **MySQL**, **JWT authentication**, and a **HTML / CSS / JavaScript** frontend. It enables administrators to publish, edit, toggle visibility, and manage internal announcements while automatically filtering out expired or hidden announcements for employees.

---

## Project Overview

Organizations need a reliable way to publish internal notices while ensuring outdated announcements do not clutter employee views. This system enforces strict role-based access control (RBAC) across both backend APIs and frontend views:

- **Automatic Expiry Filtering:** Announcements with an `expiry_date` earlier than the current date are automatically excluded from employee queries at the database/API level.
- **Visibility Control:** Administrators can explicitly toggle an announcement's visibility (`visible = true/false`) without deleting it.
- **Admin Full Lifecycle Access:** Administrators can view, edit, toggle visibility, and delete all announcements regardless of whether they are active, hidden, or expired.

---

## Technology Stack

- **Frontend:** HTML5, CSS3, Vanilla JavaScript (Fetch API, `localStorage` JWT session management)
- **Backend:** Java 21+, Spring Boot 4.0.10 (Spring Web MVC, Spring Security, Spring Data JPA, Bean Validation)
- **Database:** MySQL (compatible with MySQL 8+ / MariaDB 10.4+)
- **Authentication:** Stateless JSON Web Tokens (JWT via `jjwt` 0.12.6) + BCrypt password hashing

---

## Project Structure

```text
Internal-Announcement-Management-System/
├── .env.example
├── .gitignore
├── README.md
├── database/
│   └── schema.sql
├── backend/
│   ├── pom.xml
│   ├── mvnw / mvnw.cmd
│   └── src/
│       ├── main/
│       │   ├── java/com/iams/announcement/
│       │   │   ├── config/          # Security, CORS, and Admin seed configuration
│       │   │   ├── controller/      # REST API controllers (Auth, Announcement)
│       │   │   ├── dto/             # Request/Response records with validation
│       │   │   ├── entity/          # JPA entities (User, Announcement, Role)
│       │   │   ├── exception/       # Global exception handler & API error payloads
│       │   │   ├── repository/      # Spring Data JPA repositories
│       │   │   ├── security/        # JWT filter, service, entry point & user principal
│       │   │   └── service/         # Business logic & expiry filtering
│       │   └── resources/
│       │       └── application.properties
│       └── test/                    # Spring Boot + MySQL integration tests
└── frontend/
    ├── index.html                   # Session-based router
    ├── login.html                   # Login page
    ├── register.html                # Employee registration page
    ├── employee-dashboard.html      # Employee active announcements view
    ├── admin-dashboard.html         # Admin creation & management console
    ├── css/styles.css               # Responsive application styles
    └── js/                          # Modular API, auth, and page scripts
```

---

## User Roles and Permissions

| Role | Capabilities | Restricted Actions |
| --- | --- | --- |
| **EMPLOYEE** | Register account, log in, view **active** announcements (`visible = true` and `expiry_date >= today`) | Cannot access admin endpoints (`403 Forbidden`), cannot view hidden/expired announcements, cannot access `admin-dashboard.html` |
| **ADMIN** | Log in, create announcements, edit announcements, toggle visibility (`visible`), delete announcements, view all announcements regardless of expiry status | Cannot be self-registered via public `/api/auth/register` endpoint |

---

## API Endpoints

All endpoints under `/api/announcements/**` and `/api/auth/me` require an `Authorization: Bearer <token>` header.

### Authentication (`/api/auth`)

| Method | Endpoint | Access | Description |
| --- | --- | --- | --- |
| `POST` | `/api/auth/register` | Public | Register a new `EMPLOYEE` account and receive a JWT |
| `POST` | `/api/auth/login` | Public | Authenticate `EMPLOYEE` or `ADMIN` and receive a JWT |
| `GET` | `/api/auth/me` | Authenticated | Get the current authenticated user's profile |

### Announcements (`/api/announcements`)

| Method | Endpoint | Access | Description |
| --- | --- | --- | --- |
| `GET` | `/api/announcements/active` | `EMPLOYEE`, `ADMIN` | List active, visible, non-expired announcements only |
| `GET` | `/api/announcements` | `ADMIN` | List all announcements (active, hidden, and expired) |
| `GET` | `/api/announcements/{id}` | `ADMIN` | Get details of a specific announcement |
| `POST` | `/api/announcements` | `ADMIN` | Create a new announcement (`title`, `description`, `expiryDate`, `visible`) |
| `PUT` | `/api/announcements/{id}` | `ADMIN` | Update an announcement's title, description, expiry date, or visibility |
| `PATCH` | `/api/announcements/{id}/visibility` | `ADMIN` | Toggle/set announcement visibility (`{ "visible": true \| false }`) |
| `DELETE` | `/api/announcements/{id}` | `ADMIN` | Permanently delete an announcement |

---

## Database Schema

Defined in [`database/schema.sql`](database/schema.sql):

### `users`
| Column | Type | Constraints |
| --- | --- | --- |
| `id` | `BIGINT` | `PRIMARY KEY AUTO_INCREMENT` |
| `full_name` | `VARCHAR(100)` | `NOT NULL` |
| `email` | `VARCHAR(150)` | `NOT NULL UNIQUE` |
| `password` | `VARCHAR(255)` | `NOT NULL` (BCrypt hash) |
| `role` | `VARCHAR(20)` | `NOT NULL` (`EMPLOYEE` or `ADMIN`) |
| `created_at` | `TIMESTAMP` | `NOT NULL DEFAULT CURRENT_TIMESTAMP` |

### `announcements`
| Column | Type | Constraints |
| --- | --- | --- |
| `id` | `BIGINT` | `PRIMARY KEY AUTO_INCREMENT` |
| `title` | `VARCHAR(200)` | `NOT NULL` |
| `description` | `TEXT` | `NOT NULL` |
| `expiry_date` | `DATE` | `NOT NULL` |
| `visible` | `BOOLEAN` | `NOT NULL DEFAULT TRUE` |
| `created_by` | `BIGINT` | `NOT NULL`, `FOREIGN KEY REFERENCES users(id)` |
| `created_at` | `TIMESTAMP` | `NOT NULL DEFAULT CURRENT_TIMESTAMP` |
| `updated_at` | `TIMESTAMP` | `NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP` |

---

## Steps to Run Locally

### Prerequisites
- **Java JDK 21+** (tested with JDK 24)
- **MySQL 8+** or **MariaDB 10.4+** (e.g., XAMPP MySQL)
- A static file server for the frontend (e.g., Python `http.server` or VS Code Live Server)

### 1. Configure MySQL Database
Start your MySQL server and run [`database/schema.sql`](database/schema.sql):
```sql
SOURCE database/schema.sql;
```
*(Hibernate `ddl-auto=update` will also create/sync tables if `announcement_db` already exists.)*

### 2. Configure Environment Variables
Copy `.env.example` to `.env` in the repository root and set your sensitive values:
```bash
cp .env.example .env
```
Required variables in `.env` (or OS environment variables):
- `DB_URL` — JDBC connection string for `announcement_db`
- `DB_USERNAME` / `DB_PASSWORD` — MySQL credentials
- `JWT_SECRET` — Secret key (minimum 32 characters) for signing JWTs
- `JWT_EXPIRATION_MS` — Token lifetime in milliseconds (default `86400000` = 24 hours)
- `ADMIN_NAME`, `ADMIN_EMAIL`, `ADMIN_PASSWORD` — Initial `ADMIN` account seeded automatically on first startup
- `CORS_ALLOWED_ORIGINS` — Comma-separated frontend origins (e.g., `http://localhost:5500,http://127.0.0.1:5500`)

### 3. Run the Backend
From the `backend` directory:
```bash
# Windows
.\mvnw.cmd spring-boot:run

# macOS / Linux
./mvnw spring-boot:run
```
The API server starts at `http://localhost:8080`.

### 4. Run the Frontend
From the repository root, serve the `frontend` folder over HTTP:
```bash
python -m http.server 5500 --directory frontend
```
Open `http://localhost:5500/login.html` in your browser.
*(If your backend runs on a non-default URL, update `API_BASE_URL` in [`frontend/js/config.js`](frontend/js/config.js).)*

### 5. Run Backend Integration Tests
Ensure MySQL is running with an empty `announcement_test_db` database:
```sql
CREATE DATABASE IF NOT EXISTS announcement_test_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```
Then run:
```bash
cd backend
.\mvnw.cmd test
```

---

## Live Frontend and Backend Links

- **Local Frontend:** `http://localhost:5500/login.html`
- **Local Backend API:** `http://localhost:8080/api`
- **Deployed Frontend URL (Netlify):** https://website-url-a291ba.netlify.app/login.html
- **Deployed Backend URL (Render):** https://internal-announcement-management-system-rz34.onrender.com
- **Source code:** [`frontend/`](https://github.com/hari44110388/Internal-Announcement-Management-System/tree/main/frontend) and [`backend/`](https://github.com/hari44110388/Internal-Announcement-Management-System/tree/main/backend)

> The backend runs on Render's free plan and sleeps when idle, so the first request after a while can take up to a minute.
