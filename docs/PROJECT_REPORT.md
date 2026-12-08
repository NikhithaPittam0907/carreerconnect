# CareerConnect – Java-Based Job Portal and Applicant Management System
## B.Tech CSE Final-Year Project Report

---

## 1. Abstract
**CareerConnect** is a full-stack web application built with **Java 21, Spring Boot 3.4, Spring Security, Spring Data JPA/Hibernate, MySQL 8, HTML5, CSS3, and JavaScript**. Designed for college students, fresh graduates, campus recruiters, and placement administrators, CareerConnect digitizes the complete campus recruitment lifecycle—from job discovery and automated eligibility evaluation to PDF resume management, applicant screening, interview scheduling, email/in-app notifications, and platform analytics.

---

## 2. Introduction
Campus placements and entry-level hiring require accurate coordination among three stakeholders: students seeking internships or full-time roles, recruiters evaluating eligible talent, and administrators governing platform quality. CareerConnect replaces fragmented spreadsheets and manual emails with a unified, role-secured applicant tracking system (ATS) tailored for engineering campuses.

---

## 3. Problem Statement
Traditional campus placement tracking suffers from:
- Manual eligibility verification across CGPA, graduation batch, degree, branch, and technical skills.
- Scattered resume files sent over email without access control or versioning.
- Lack of real-time visibility for students into application progress (`APPLIED → UNDER_REVIEW → SHORTLISTED → INTERVIEW_SCHEDULED → SELECTED / REJECTED`).
- No centralized audit, recruiter verification, or analytics for placement cells.

---

## 4. Objectives
1. Provide secure, role-based access for **Students**, **Recruiters**, and **Administrators** using Spring Security and BCrypt.
2. Automate multi-criterion job eligibility checks with clear pass/fail feedback for every condition.
3. Implement secure PDF resume upload, replacement, and authorized download.
4. Track the full 6-state application lifecycle with instant in-app notifications and SMTP email automation.
5. Enable recruiters to filter candidates by CGPA, graduation batch, and skills, and schedule structured interviews.
6. Deliver real-time analytics dashboards and pass comprehensive unit, integration, security, database, and end-to-end tests.

---

## 5. Existing System
Existing manual workflows rely on Google Forms, email attachments, and spreadsheets:
- Duplicate applications are difficult to prevent.
- Ineligible students often apply blindly or get silently rejected without feedback.
- Interview schedules and reminders are communicated manually and prone to error.
- Sensitive resumes stored in shared folders lack role-based authorization.

---

## 6. Proposed System
CareerConnect introduces a layered Spring Boot REST architecture backed by a normalized 8-table MySQL 8 schema and a responsive multi-page frontend:
- **Automated Eligibility Engine**: Evaluates CGPA, graduation year, degree, branch, and skills before applying and reports every unmet condition clearly.
- **Role-Secured Resume Storage**: Validates PDF MIME type, 5 MB limit, and `%PDF-` magic bytes; restricts downloads to the owning student, recruiters of jobs the student applied to, and admins.
- **Live Hiring Pipeline & Interview Scheduler**: Updates status atomically with notifications, email alerts, and hourly interview reminders.
- **Governance & Analytics**: Admin console for recruiter verification, job moderation, and interactive SVG charts.

---

## 7. Functional Requirements
- **Student**: Register/login, update academic profile & skills, view profile completion %, upload/replace/delete PDF resume, search & filter jobs with pagination, inspect eligibility breakdown, apply once per job, track status & interview schedule, read notifications.
- **Recruiter**: Register/login, manage company profile, create/edit/delete job postings with eligibility criteria, filter applicants (job, status, CGPA, batch, skill), download applicant resumes, update application status with notes, schedule/update interviews, view recruitment statistics.
- **Administrator**: Login, view platform-wide metrics & charts, search/activate/deactivate users, verify/unverify recruiters, approve/reject/remove job postings, monitor all applications.

---

## 8. Non-Functional Requirements
- **Security**: BCrypt password hashing, Spring Security session authentication, CSRF protection (`CookieCsrfTokenRepository`), strict ownership authorization, parameterized JPA queries (SQL injection prevention), and DTOs hiding passwords and server file paths.
- **Performance & Scalability**: Indexed MySQL tables and Spring Data `Pageable` pagination for jobs, users, and applicants.
- **Reliability**: `@Transactional` boundaries for multi-step operations and graceful SMTP fallback so in-app notifications continue working even when email is disabled.
- **Usability**: Responsive mobile-friendly SaaS interface with loading states, toast alerts, confirmation dialogs, and empty states.

---

## 9. System Architecture

```mermaid
flowchart LR
    Browser["Frontend (HTML5 / CSS3 / JS / SVG Charts)"] -->|REST JSON + XSRF Cookie| Security["Spring Security Filter Chain (BCrypt + RBAC + CSRF)"]
    Security --> Controllers["REST Controllers (@RestController)"]
    Controllers --> Services["Service Layer (@Transactional / @Async / @Scheduled)"]
    Services --> Repos["Spring Data JPA Repositories"]
    Repos --> MySQL[("MySQL 8 Database (8 Normalized Tables)")]
    Services --> Storage["Local PDF Resume Storage"]
    Services --> Mail["JavaMailSender (SMTP)"]
```

---

## 10. Use Case Diagram

```mermaid
flowchart TD
    Student((Student))
    Recruiter((Recruiter))
    Admin((Administrator))

    UC1["Register & Login"]
    UC2["Manage Profile & Upload PDF Resume"]
    UC3["Search Jobs & Check Eligibility"]
    UC4["Apply & Track Status / Interviews"]
    UC5["Post & Manage Jobs"]
    UC6["Filter Applicants & Download Resumes"]
    UC7["Shortlist / Reject / Select & Schedule Interview"]
    UC8["Verify Recruiters & Moderate Jobs"]
    UC9["View Platform Analytics"]

    Student --> UC1
    Student --> UC2
    Student --> UC3
    Student --> UC4
    Recruiter --> UC1
    Recruiter --> UC5
    Recruiter --> UC6
    Recruiter --> UC7
    Admin --> UC1
    Admin --> UC8
    Admin --> UC9
```

---

## 11. Entity-Relationship (ER) Diagram

```mermaid
erDiagram
    USERS ||--o| STUDENT_PROFILES : has
    USERS ||--o| RECRUITER_PROFILES : has
    USERS ||--o{ JOBS : posts
    USERS ||--o{ RESUMES : uploads
    USERS ||--o{ APPLICATIONS : submits
    USERS ||--o{ NOTIFICATIONS : receives
    JOBS ||--o{ APPLICATIONS : receives
    RESUMES ||--o{ APPLICATIONS : attached_to
    APPLICATIONS ||--o{ INTERVIEWS : schedules

    USERS {
        bigint id PK
        varchar name
        varchar email UK
        varchar password
        varchar role
        boolean active
    }
    STUDENT_PROFILES {
        bigint id PK
        bigint user_id FK
        varchar college
        varchar degree
        varchar branch
        int graduation_year
        double cgpa
        varchar skills
        int profile_completion
    }
    RECRUITER_PROFILES {
        bigint id PK
        bigint user_id FK
        varchar company_name
        boolean verified
    }
    JOBS {
        bigint id PK
        bigint recruiter_id FK
        varchar title
        varchar company
        varchar job_type
        double min_cgpa
        int eligible_graduation_year
        varchar status
    }
    RESUMES {
        bigint id PK
        bigint student_id FK
        varchar original_filename
        varchar stored_filename UK
        bigint file_size
        boolean active
    }
    APPLICATIONS {
        bigint id PK
        bigint student_id FK
        bigint job_id FK
        bigint resume_id FK
        varchar status
        boolean eligible_at_apply
    }
    INTERVIEWS {
        bigint id PK
        bigint application_id FK
        date interview_date
        time interview_time
        varchar interview_type
        varchar status
    }
    NOTIFICATIONS {
        bigint id PK
        bigint user_id FK
        varchar title
        varchar message
        boolean read_flag
    }
```

---

## 12. Data Flow Diagram (Level 1)

```mermaid
flowchart TD
    S[Student] -->|Credentials / Profile / PDF| P1[1. Auth & Profile Service]
    P1 -->|Hash & Store| DB[(MySQL 8)]
    S -->|Search Query| P2[2. Job & Eligibility Engine]
    P2 -->|Reads Jobs & Profile| DB
    P2 -->|Eligibility Result| S
    S -->|Apply Request| P3[3. Application Lifecycle Service]
    P3 -->|Save Application + Notification| DB
    P3 -->|Confirmation Email| Mail[SMTP Mailer]
    R[Recruiter] -->|Filter / Status Update / Interview| P3
    P3 -->|Status Notification & Invite| S
    A[Admin] -->|Verify / Moderate| P4[4. Governance & Analytics]
    P4 -->|Read/Update| DB
```

---

## 13. Database Design
The schema (`database/schema.sql`) defines 8 normalized InnoDB tables with foreign keys, unique constraints (`uk_users_email`, `uk_application_student_job`, `uk_resumes_stored_filename`, `uk_student_profiles_user`, `uk_recruiter_profiles_user`), and composite indexes (`idx_student_cgpa_grad`, `idx_jobs_status_type`, `idx_applications_job_status`, `idx_notifications_user_read`).

---

## 14. API Documentation
| Module | Method | Endpoint | Access |
|---|---|---|---|
| Auth | GET | `/api/auth/csrf` | Public |
| Auth | POST | `/api/auth/register` | Public |
| Auth | POST | `/api/auth/login` | Public |
| Auth | GET | `/api/auth/me` | Authenticated |
| Auth | POST | `/api/auth/logout` | Authenticated |
| Profile | GET / PUT | `/api/student/profile` | STUDENT |
| Profile | GET / PUT | `/api/recruiter/profile` | RECRUITER |
| Resume | POST | `/api/resumes/upload` | STUDENT |
| Resume | GET | `/api/resumes/mine` | STUDENT |
| Resume | DELETE | `/api/resumes/{id}` | STUDENT |
| Resume | GET | `/api/resumes/{id}/download` | Owner / Recruiter / ADMIN |
| Jobs | GET | `/api/jobs` | Public |
| Jobs | GET | `/api/jobs/{id}` | Public |
| Jobs | GET | `/api/jobs/{id}/eligibility` | STUDENT |
| Jobs | GET | `/api/jobs/mine` | RECRUITER |
| Jobs | POST / PUT / DELETE | `/api/jobs`, `/api/jobs/{id}` | RECRUITER (Admin delete) |
| Applications | POST | `/api/jobs/{jobId}/apply` | STUDENT |
| Applications | GET | `/api/applications/mine`, `/api/applications/{id}` | STUDENT |
| Applications | GET | `/api/recruiter/applications` | RECRUITER |
| Applications | PUT | `/api/applications/{id}/status` | RECRUITER |
| Applications | GET | `/api/recruiter/stats` | RECRUITER |
| Interviews | POST / PUT | `/api/interviews`, `/api/interviews/{id}` | RECRUITER |
| Interviews | GET | `/api/interviews/mine`, `/api/interviews/recruiter` | STUDENT / RECRUITER |
| Notifications | GET / PUT | `/api/notifications/**` | Authenticated |
| Admin | GET / PUT / DELETE | `/api/admin/**` | ADMIN |

---

## 15. Implementation Details
- **Backend**: Layered architecture across `config`, `controller`, `service`, `repository`, `model`, `dto`, `security`, `exception`, and `util`.
- **Frontend**: 12 standalone responsive HTML5 pages sharing `css/styles.css`, `js/api.js` (CSRF token automation, error handling, toast & modal dialogs), and `js/charts.js` (interactive SVG charts).
- **Email & Scheduling**: `@Async` email delivery with `@Scheduled` hourly interview reminders (`InterviewService.sendUpcomingInterviewReminders`) and graceful fallback logging when `MAIL_ENABLED=false`.

---

## 16. Testing Methodology
1. **Unit Testing**: JUnit 5 + Mockito testing `AuthService`, `JobService`, `ApplicationService`, `InterviewService`, `NotificationService`, and `EligibilityCalculator`.
2. **API Integration & Security Testing**: `@SpringBootTest` + `MockMvc` testing authentication, role isolation (401/403), resource ownership, CSRF protection, and invalid file rejection.
3. **Database Testing**: `@SpringBootTest` verifying unique constraints and cascading deletes without orphan inconsistency.
4. **End-to-End Testing**: Automated 20-step workflow covering registration, job creation, search, eligibility, resume upload, apply, duplicate block, resume download, shortlist, interview scheduling, notifications, selection, rejection, and admin statistics.

---

## 17. Test Results
Executed via `mvn test` (H2 MySQL compatibility profile):
- **Total Tests**: 26
- **Passed**: 26
- **Failed**: 0
- **Skipped**: 0

**Bugs Identified & Fixed During QA**:
- Fixed `IllegalStateException` (`Illegal pop() with non-matching JdbcValuesSourceProcessingState`) when `@Async` email methods accessed lazy Hibernate entity proxies across threads—refactored `EmailService` to accept plain immutable values.

---

## 18. Conclusion
CareerConnect delivers a complete, production-structured Java full-stack recruitment platform suitable for campus placements, technical interviews, and GitHub portfolios.

---

## 19. Future Enhancements
- JWT stateless mobile API support alongside browser sessions.
- Resume keyword parsing using Apache PDFBox.
- Automated calendar `.ics` attachments for scheduled interviews.
- Exportable placement reports (CSV / PDF) for administrators.
