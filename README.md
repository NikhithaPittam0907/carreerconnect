# CareerConnect – Java-Based Job Portal & Applicant Management System

A full-stack campus placement and applicant tracking web application built with **Java 21, Spring Boot 3.4, Spring Security, Spring Data JPA, Hibernate, MySQL 8, HTML5, CSS3, and JavaScript**.

---

## Key Features
- **Student Module**: Registration & login, academic/skills profile with completion meter, PDF resume upload/replacement/download, paginated job & internship search, multi-criterion eligibility checker with clear pass/fail reasons, duplicate-safe job application, live 6-stage progress tracking, interview schedule view, and in-app notifications.
- **Recruiter Module**: Company profile, create/edit/delete job postings with eligibility criteria, filter applicants by CGPA/batch/skills/status, authorized PDF resume downloads, status management (`UNDER_REVIEW`, `SHORTLISTED`, `INTERVIEW_SCHEDULED`, `SELECTED`, `REJECTED`), interview scheduling, and interactive pipeline analytics.
- **Administrator Module**: Platform statistics & interactive charts, user search & activation control, recruiter verification, job moderation (approve/reject/remove), and application monitoring.
- **Email & Reminders**: `JavaMailSender` SMTP integration via environment variables with automatic fallback to in-app notifications + hourly scheduled interview reminders.

---

## Project Structure

```text
careerconnect-job-portal/
├── database/
│   └── schema.sql
├── docs/
│   └── PROJECT_REPORT.md
├── src/
│   ├── main/
│   │   ├── java/com/careerconnect/
│   │   │   ├── CareerConnectApplication.java
│   │   │   ├── config/          (AppConfig, DataSeeder)
│   │   │   ├── controller/      (Auth, Profile, Resume, Job, Application, Interview, Notification, Admin)
│   │   │   ├── dto/             (Request & Response DTOs)
│   │   │   ├── exception/       (GlobalExceptionHandler & custom exceptions)
│   │   │   ├── model/           (8 JPA Entities + Enums)
│   │   │   ├── repository/      (8 Spring Data JPA Repositories)
│   │   │   ├── security/        (SecurityConfig, CustomUserDetails, CsrfCookieFilter)
│   │   │   ├── service/         (Auth, Profile, Resume, Job, Application, Interview, Notification, Admin, Email)
│   │   │   └── util/            (EligibilityCalculator, DtoMapper, FileValidationUtil)
│   │   └── resources/
│   │       ├── application.properties
│   │       └── static/          (12 HTML pages, css/styles.css, js/api.js, js/charts.js, images/logo.svg)
│   └── test/
│       ├── java/com/careerconnect/
│       │   ├── unit/            (6 JUnit 5 + Mockito test suites)
│       │   └── integration/     (Security, Database, and 20-step End-to-End tests)
│       └── resources/
│           └── application-test.properties
├── .env.example
├── .gitignore
├── pom.xml
└── README.md
```

---

## Prerequisites
- **JDK 21+** (`JAVA_HOME` configured)
- **Apache Maven 3.8+**
- **MySQL 8+**
- **Visual Studio Code** with *Extension Pack for Java* and *Spring Boot Extension Pack* (optional)

---

## Installation & Execution

### 1. Create MySQL Database (Optional – Auto-created on Startup)
Run `database/schema.sql` in MySQL Workbench or CLI, or let Hibernate create tables automatically:
```sql
CREATE DATABASE IF NOT EXISTS careerconnect;
```

### 2. Configure Environment Variables
Copy `.env.example` or set environment variables in PowerShell before running:
```powershell
$env:DB_USERNAME="root"
$env:DB_PASSWORD="your_mysql_password"
# Optional SMTP Email Configuration:
$env:MAIL_ENABLED="false"
```

### 3. Build & Run Tests
```powershell
cd D:\Manvitha\careerconnect-job-portal
mvn test
```

### 4. Run Spring Boot Application
```powershell
mvn spring-boot:run
```
Wait for `Started CareerConnectApplication`, then open:
**http://localhost:8080**

---

## Demo Accounts (Seeded in Dev Mode)
| Role | Email | Password |
|---|---|---|
| **Administrator** | `admin@careerconnect.com` | `Admin@123` |
| **Recruiter** | `recruiter@techcorp.com` | `Recruiter@123` |
| **Student** | `student@college.edu` | `Student@123` |

*(Override admin credentials via `APP_ADMIN_EMAIL` and `APP_ADMIN_PASSWORD`, or disable demo seeding via `APP_SEED_DEMO=false`.)*

---

## Postman API Testing Instructions
Spring Security CSRF cookie protection (`XSRF-TOKEN`) is enabled:
1. Send `GET http://localhost:8080/api/auth/csrf` in Postman (Postman saves the `XSRF-TOKEN` cookie automatically).
2. On `POST` / `PUT` / `DELETE` requests, add header:
   `X-XSRF-TOKEN: <value-from-XSRF-TOKEN-cookie>`
3. Call `POST /api/auth/login` with JSON `{ "email": "...", "password": "..." }` — Postman stores `JSESSIONID` automatically for subsequent authenticated calls.

---

## GitHub Setup Instructions
```bash
git init
git add .
git commit -m "Complete CareerConnect Job Portal (Stages 1-6)"
git branch -M main
git remote add origin https://github.com/<your-username>/careerconnect-job-portal.git
git push -u origin main
```

---

## Documentation
See [docs/PROJECT_REPORT.md](docs/PROJECT_REPORT.md) for the complete 19-section project report including Mermaid architecture, use-case, ER, and data-flow diagrams, API reference, and test results.
