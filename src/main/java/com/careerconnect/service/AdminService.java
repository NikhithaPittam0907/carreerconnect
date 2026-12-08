package com.careerconnect.service;

import com.careerconnect.dto.AdminJobDecisionRequest;
import com.careerconnect.dto.ApplicationResponse;
import com.careerconnect.dto.JobResponse;
import com.careerconnect.exception.BadRequestException;
import com.careerconnect.exception.ResourceNotFoundException;
import com.careerconnect.model.*;
import com.careerconnect.repository.*;
import com.careerconnect.util.DtoMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class AdminService {

    private final UserRepository userRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final RecruiterProfileRepository recruiterProfileRepository;
    private final JobRepository jobRepository;
    private final ApplicationRepository applicationRepository;
    private final InterviewRepository interviewRepository;
    private final ApplicationService applicationService;
    private final NotificationService notificationService;

    public AdminService(UserRepository userRepository,
                        StudentProfileRepository studentProfileRepository,
                        RecruiterProfileRepository recruiterProfileRepository,
                        JobRepository jobRepository,
                        ApplicationRepository applicationRepository,
                        InterviewRepository interviewRepository,
                        ApplicationService applicationService,
                        NotificationService notificationService) {
        this.userRepository = userRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.recruiterProfileRepository = recruiterProfileRepository;
        this.jobRepository = jobRepository;
        this.applicationRepository = applicationRepository;
        this.interviewRepository = interviewRepository;
        this.applicationService = applicationService;
        this.notificationService = notificationService;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getPlatformStats() {
        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("totalStudents", userRepository.countByRole(Role.STUDENT));
        stats.put("totalRecruiters", userRepository.countByRole(Role.RECRUITER));
        stats.put("verifiedRecruiters", recruiterProfileRepository.countByVerifiedTrue());
        stats.put("totalJobs", jobRepository.count());
        stats.put("openJobs", jobRepository.countByStatus(JobStatus.OPEN));
        stats.put("pendingJobs", jobRepository.countByStatus(JobStatus.PENDING_APPROVAL));
        stats.put("totalApplications", applicationRepository.count());
        stats.put("totalInterviews", interviewRepository.count());

        Map<String, Long> appsByStatus = new LinkedHashMap<>();
        for (ApplicationStatus st : ApplicationStatus.values()) {
            appsByStatus.put(st.name(), applicationRepository.countByStatus(st));
        }
        stats.put("applicationsByStatus", appsByStatus);

        Map<String, Long> jobsByStatus = new LinkedHashMap<>();
        for (JobStatus js : JobStatus.values()) {
            jobsByStatus.put(js.name(), jobRepository.countByStatus(js));
        }
        stats.put("jobsByStatus", jobsByStatus);

        return stats;
    }

    @Transactional(readOnly = true)
    public Page<Map<String, Object>> listUsers(String roleStr, String keyword, int page, int size) {
        Role role = null;
        if (roleStr != null && !roleStr.isBlank()) {
            try {
                role = Role.valueOf(roleStr.trim().toUpperCase());
            } catch (IllegalArgumentException ex) {
                throw new BadRequestException("Invalid role filter.");
            }
        }
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50));
        return userRepository.searchUsers(role, (keyword == null || keyword.isBlank()) ? null : keyword.trim(), pageable)
            .map(u -> {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("id", u.getId());
                row.put("name", u.getName());
                row.put("email", u.getEmail());
                row.put("role", u.getRole());
                row.put("phone", u.getPhone());
                row.put("active", u.isActive());
                row.put("createdAt", u.getCreatedAt());
                if (u.getRole() == Role.RECRUITER) {
                    RecruiterProfile rp = recruiterProfileRepository.findByUserId(u.getId()).orElse(null);
                    row.put("companyName", rp != null ? rp.getCompanyName() : null);
                    row.put("verified", rp != null && rp.isVerified());
                } else if (u.getRole() == Role.STUDENT) {
                    StudentProfile sp = studentProfileRepository.findByUserId(u.getId()).orElse(null);
                    row.put("college", sp != null ? sp.getCollege() : null);
                    row.put("cgpa", sp != null ? sp.getCgpa() : null);
                    row.put("graduationYear", sp != null ? sp.getGraduationYear() : null);
                }
                return row;
            });
    }

    @Transactional
    public Map<String, Object> toggleUserActive(Long userId, Long adminId) {
        if (userId.equals(adminId)) {
            throw new BadRequestException("You cannot deactivate your own administrator account.");
        }
        User u = userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("User not found."));
        u.setActive(!u.isActive());
        userRepository.save(u);
        return Map.of("id", u.getId(), "active", u.isActive());
    }

    @Transactional
    public Map<String, Object> verifyRecruiter(Long recruiterUserId, boolean verified) {
        User u = userRepository.findById(recruiterUserId)
            .orElseThrow(() -> new ResourceNotFoundException("Recruiter not found."));
        if (u.getRole() != Role.RECRUITER) {
            throw new BadRequestException("Selected user is not a recruiter.");
        }
        RecruiterProfile rp = recruiterProfileRepository.findByUserId(recruiterUserId)
            .orElseThrow(() -> new ResourceNotFoundException("Recruiter profile not found."));
        rp.setVerified(verified);
        rp.setVerifiedAt(verified ? LocalDateTime.now() : null);
        recruiterProfileRepository.save(rp);

        notificationService.createNotification(
            u,
            verified ? "Recruiter Account Verified" : "Recruiter Verification Revoked",
            verified ? "Your recruiter profile has been verified by the CareerConnect administrator."
                : "Your recruiter verification status was updated by the administrator.",
            NotificationType.ACCOUNT,
            u.getId()
        );

        return Map.of("userId", u.getId(), "verified", rp.isVerified());
    }

    @Transactional(readOnly = true)
    public Page<JobResponse> listAllJobs(String statusStr, int page, int size) {
        JobStatus status = null;
        if (statusStr != null && !statusStr.isBlank()) {
            try {
                status = JobStatus.valueOf(statusStr.trim().toUpperCase());
            } catch (IllegalArgumentException ex) {
                throw new BadRequestException("Invalid job status filter.");
            }
        }
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50));
        return jobRepository.searchJobs(status, null, null, null, null, null, pageable)
            .map(job -> {
                boolean verified = recruiterProfileRepository.findByUserId(job.getRecruiter().getId())
                    .map(RecruiterProfile::isVerified)
                    .orElse(false);
                return DtoMapper.toJobResponse(job, applicationRepository.countByJobId(job.getId()), verified, false, null);
            });
    }

    @Transactional
    public JobResponse decideJob(Long jobId, AdminJobDecisionRequest req) {
        Job job = jobRepository.findById(jobId)
            .orElseThrow(() -> new ResourceNotFoundException("Job posting not found."));
        JobStatus target;
        try {
            target = JobStatus.valueOf(req.getStatus().trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Invalid job status. Use OPEN, REJECTED, or CLOSED.");
        }
        job.setStatus(target);
        job.setApprovalNote(req.getNote() != null ? req.getNote().trim() : null);
        job = jobRepository.save(job);

        notificationService.createNotification(
            job.getRecruiter(),
            "Job Posting Update: " + target.name(),
            "Administrator set your job '" + job.getTitle() + "' to " + target.name()
                + (job.getApprovalNote() != null && !job.getApprovalNote().isBlank() ? ". Note: " + job.getApprovalNote() : "."),
            NotificationType.SYSTEM,
            job.getId()
        );

        boolean verified = recruiterProfileRepository.findByUserId(job.getRecruiter().getId())
            .map(RecruiterProfile::isVerified)
            .orElse(false);
        return DtoMapper.toJobResponse(job, applicationRepository.countByJobId(job.getId()), verified, false, null);
    }

    @Transactional(readOnly = true)
    public Page<ApplicationResponse> listAllApplications(int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50),
            Sort.by(Sort.Direction.DESC, "appliedAt"));
        return applicationRepository.findAll(pageable).map(applicationService::toApplicationResponse);
    }
}
