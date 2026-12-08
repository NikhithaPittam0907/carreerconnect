CREATE DATABASE IF NOT EXISTS careerconnect
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE careerconnect;

-- 1. Users
CREATE TABLE IF NOT EXISTS users (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  name VARCHAR(120) NOT NULL,
  email VARCHAR(180) NOT NULL,
  password VARCHAR(255) NOT NULL,
  role VARCHAR(30) NOT NULL,
  phone VARCHAR(30),
  active BOOLEAN NOT NULL DEFAULT TRUE,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT uk_users_email UNIQUE (email),
  INDEX idx_users_role (role),
  INDEX idx_users_active (active)
) ENGINE=InnoDB;

-- 2. Student Profiles
CREATE TABLE IF NOT EXISTS student_profiles (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL,
  college VARCHAR(200),
  degree VARCHAR(120),
  branch VARCHAR(120),
  graduation_year INT,
  cgpa DOUBLE,
  skills VARCHAR(1000),
  bio VARCHAR(2000),
  portfolio_url VARCHAR(300),
  linkedin_url VARCHAR(300),
  github_url VARCHAR(300),
  profile_completion INT NOT NULL DEFAULT 0,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT uk_student_profiles_user UNIQUE (user_id),
  CONSTRAINT fk_student_profiles_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
  INDEX idx_student_cgpa_grad (cgpa, graduation_year)
) ENGINE=InnoDB;

-- 3. Recruiter Profiles
CREATE TABLE IF NOT EXISTS recruiter_profiles (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL,
  company_name VARCHAR(200) NOT NULL,
  company_website VARCHAR(300),
  industry VARCHAR(120),
  company_size VARCHAR(80),
  location VARCHAR(150),
  designation VARCHAR(120),
  description VARCHAR(2000),
  verified BOOLEAN NOT NULL DEFAULT FALSE,
  verified_at DATETIME,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT uk_recruiter_profiles_user UNIQUE (user_id),
  CONSTRAINT fk_recruiter_profiles_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
  INDEX idx_recruiter_verified (verified)
) ENGINE=InnoDB;

-- 4. Jobs
CREATE TABLE IF NOT EXISTS jobs (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  recruiter_id BIGINT NOT NULL,
  title VARCHAR(200) NOT NULL,
  company VARCHAR(200) NOT NULL,
  location VARCHAR(150),
  job_type VARCHAR(30) NOT NULL,
  description VARCHAR(4000) NOT NULL,
  required_skills VARCHAR(1000),
  min_cgpa DOUBLE,
  eligible_graduation_year INT,
  required_degree VARCHAR(120),
  required_branch VARCHAR(120),
  salary_or_stipend VARCHAR(120),
  openings INT NOT NULL DEFAULT 1,
  deadline DATE,
  status VARCHAR(30) NOT NULL DEFAULT 'OPEN',
  approval_note VARCHAR(500),
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_jobs_recruiter FOREIGN KEY (recruiter_id) REFERENCES users(id) ON DELETE CASCADE,
  INDEX idx_jobs_status_type (status, job_type),
  INDEX idx_jobs_recruiter (recruiter_id),
  INDEX idx_jobs_title_company (title, company)
) ENGINE=InnoDB;

-- 5. Resumes
CREATE TABLE IF NOT EXISTS resumes (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  student_id BIGINT NOT NULL,
  original_filename VARCHAR(255) NOT NULL,
  stored_filename VARCHAR(255) NOT NULL,
  content_type VARCHAR(100) NOT NULL,
  file_size BIGINT NOT NULL,
  storage_path VARCHAR(500) NOT NULL,
  active BOOLEAN NOT NULL DEFAULT TRUE,
  uploaded_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT uk_resumes_stored_filename UNIQUE (stored_filename),
  CONSTRAINT fk_resumes_student FOREIGN KEY (student_id) REFERENCES users(id) ON DELETE CASCADE,
  INDEX idx_resumes_student_active (student_id, active)
) ENGINE=InnoDB;

-- 6. Applications
CREATE TABLE IF NOT EXISTS applications (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  student_id BIGINT NOT NULL,
  job_id BIGINT NOT NULL,
  resume_id BIGINT,
  status VARCHAR(40) NOT NULL DEFAULT 'APPLIED',
  cover_letter VARCHAR(2000),
  recruiter_note VARCHAR(1000),
  eligible_at_apply BOOLEAN NOT NULL DEFAULT TRUE,
  eligibility_summary VARCHAR(1000),
  applied_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT uk_application_student_job UNIQUE (student_id, job_id),
  CONSTRAINT fk_applications_student FOREIGN KEY (student_id) REFERENCES users(id) ON DELETE CASCADE,
  CONSTRAINT fk_applications_job FOREIGN KEY (job_id) REFERENCES jobs(id) ON DELETE CASCADE,
  CONSTRAINT fk_applications_resume FOREIGN KEY (resume_id) REFERENCES resumes(id) ON DELETE SET NULL,
  INDEX idx_applications_job_status (job_id, status),
  INDEX idx_applications_student (student_id)
) ENGINE=InnoDB;

-- 7. Interviews
CREATE TABLE IF NOT EXISTS interviews (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  application_id BIGINT NOT NULL,
  interview_date DATE NOT NULL,
  interview_time TIME NOT NULL,
  interview_type VARCHAR(30) NOT NULL,
  meeting_link_or_location VARCHAR(500) NOT NULL,
  instructions VARCHAR(2000),
  status VARCHAR(30) NOT NULL DEFAULT 'SCHEDULED',
  reminder_sent BOOLEAN NOT NULL DEFAULT FALSE,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_interviews_application FOREIGN KEY (application_id) REFERENCES applications(id) ON DELETE CASCADE,
  INDEX idx_interviews_date_reminder (interview_date, reminder_sent),
  INDEX idx_interviews_application (application_id)
) ENGINE=InnoDB;

-- 8. Notifications
CREATE TABLE IF NOT EXISTS notifications (
  id BIGINT AUTO_INCREMENT PRIMARY KEY,
  user_id BIGINT NOT NULL,
  title VARCHAR(200) NOT NULL,
  message VARCHAR(1000) NOT NULL,
  type VARCHAR(30) NOT NULL DEFAULT 'SYSTEM',
  reference_id BIGINT,
  read_flag BOOLEAN NOT NULL DEFAULT FALSE,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_notifications_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
  INDEX idx_notifications_user_read (user_id, read_flag, created_at)
) ENGINE=InnoDB;
