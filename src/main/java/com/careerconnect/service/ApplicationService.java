package com.careerconnect.service;

import com.careerconnect.dto.*;
import com.careerconnect.exception.BadRequestException;
import com.careerconnect.exception.DuplicateResourceException;
import com.careerconnect.exception.ForbiddenException;
import com.careerconnect.exception.ResourceNotFoundException;
import com.careerconnect.model.*;
import com.careerconnect.repository.*;
import com.careerconnect.util.DtoMapper;
import com.careerconnect.util.EligibilityCalculator;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ApplicationService {

    private final ApplicationRepository applicationRepository;
    private final JobRepository jobRepository;
    private final UserRepository userRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final RecruiterProfileRepository recruiterProfileRepository;
    private final ResumeRepository resumeRepository;
    private final InterviewRepository interviewRepository;
    private final EligibilityCalculator eligibilityCalculator;
    private final NotificationService notificationService;
    private final EmailService emailService;

    public ApplicationService(ApplicationRepository applicationRepository,
                              JobRepository jobRepository,
                              UserRepository userRepository,
                              StudentProfileRepository studentProfileRepository,
                              RecruiterProfileRepository recruiterProfileRepository,
                              ResumeRepository resumeRepository,
                              InterviewRepository interviewRepository,
                              EligibilityCalculator eligibilityCalculator,
                              NotificationService notificationService,
                              EmailService emailService) {
        this.applicationRepository = applicationRepository;
        this.jobRepository = jobRepository;
        this.userRepository = userRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.recruiterProfileRepository = recruiterProfileRepository;
        this.resumeRepository = resumeRepository;
        this.interviewRepository = interviewRepository;
        this.eligibilityCalculator = eligibilityCalculator;
        this.notificationService = notificationService;
        this.emailService = emailService;
    }

    @Transactional(readOnly = true)
    public EligibilityResultDto checkEligibility(Long jobId, Long studentId) {
        Job job = jobRepository.findById(jobId)
            .orElseThrow(() -> new ResourceNotFoundException("Job posting not found."));
        StudentProfile sp = studentProfileRepository.findByUserId(studentId).orElse(null);
        return eligibilityCalculator.evaluate(job, sp);
    }

    @Transactional
    public ApplicationResponse applyForJob(Long jobId, Long studentId, ApplyRequest req) {
        User student = userRepository.findById(studentId)
            .orElseThrow(() -> new ResourceNotFoundException("Student account not found."));
        if (student.getRole() != Role.STUDENT) {
            throw new ForbiddenException("Only students can apply for jobs.");
        }

        Job job = jobRepository.findById(jobId)
            .orElseThrow(() -> new ResourceNotFoundException("Job posting not found."));
        if (job.getStatus() != JobStatus.OPEN) {
            throw new BadRequestException("This job posting is currently not accepting applications.");
        }
        if (job.getDeadline() != null && job.getDeadline().isBefore(LocalDate.now())) {
            throw new BadRequestException("The application deadline for this job has passed.");
        }
        if (applicationRepository.existsByStudentIdAndJobId(studentId, jobId)) {
            throw new DuplicateResourceException("You have already applied for this job.");
        }

        StudentProfile sp = studentProfileRepository.findByUserId(studentId).orElse(null);
        EligibilityResultDto eligibility = eligibilityCalculator.evaluate(job, sp);
        if (!eligibility.isEligible()) {
            throw new BadRequestException(eligibility.getSummary());
        }

        Resume activeResume = resumeRepository.findFirstByStudentIdAndActiveTrueOrderByUploadedAtDesc(studentId)
            .orElse(null);

        Application app = new Application();
        app.setStudent(student);
        app.setJob(job);
        app.setResume(activeResume);
        app.setStatus(ApplicationStatus.APPLIED);
        app.setCoverLetter(req != null && req.getCoverLetter() != null ? req.getCoverLetter().trim() : null);
        app.setEligibleAtApply(eligibility.isEligible());
        app.setEligibilitySummary(eligibility.getSummary());
        app = applicationRepository.save(app);

        // Notify student & recruiter
        notificationService.createNotification(
            student,
            "Application Submitted",
            "You applied for " + job.getTitle() + " at " + job.getCompany() + ".",
            NotificationType.APPLICATION,
            app.getId()
        );
        notificationService.createNotification(
            job.getRecruiter(),
            "New Application Received",
            student.getName() + " applied for your job posting: " + job.getTitle() + ".",
            NotificationType.APPLICATION,
            app.getId()
        );
        emailService.sendApplicationConfirmation(student.getEmail(), student.getName(), job.getTitle(), job.getCompany());

        return toApplicationResponse(app);
    }

    @Transactional(readOnly = true)
    public List<ApplicationResponse> getStudentApplications(Long studentId) {
        return applicationRepository.findByStudentIdOrderByAppliedAtDesc(studentId)
            .stream()
            .map(this::toApplicationResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public ApplicationResponse getStudentApplicationById(Long applicationId, Long studentId) {
        Application app = applicationRepository.findById(applicationId)
            .orElseThrow(() -> new ResourceNotFoundException("Application not found."));
        if (!app.getStudent().getId().equals(studentId)) {
            throw new ForbiddenException("You cannot view another student's application.");
        }
        return toApplicationResponse(app);
    }

    @Transactional(readOnly = true)
    public Page<ApplicationResponse> getRecruiterApplicants(Long recruiterId, Long jobId, String statusStr,
                                                            Double minCgpa, Integer graduationYear,
                                                            String skill, int page, int size) {
        if (jobId != null) {
            Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new ResourceNotFoundException("Job posting not found."));
            if (!job.getRecruiter().getId().equals(recruiterId)) {
                throw new ForbiddenException("You can only view applicants for your own job postings.");
            }
        }

        ApplicationStatus status = null;
        if (statusStr != null && !statusStr.isBlank()) {
            try {
                status = ApplicationStatus.valueOf(statusStr.trim().toUpperCase());
            } catch (IllegalArgumentException ex) {
                throw new BadRequestException("Invalid application status filter.");
            }
        }

        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50));
        Page<Application> appsPage = applicationRepository.searchApplicants(
            recruiterId,
            jobId,
            status,
            minCgpa,
            graduationYear,
            (skill == null || skill.isBlank()) ? null : skill.trim(),
            pageable
        );
        return appsPage.map(this::toApplicationResponse);
    }

    @Transactional
    public ApplicationResponse updateApplicationStatus(Long applicationId, Long recruiterId,
                                                     UpdateApplicationStatusRequest req) {
        Application app = applicationRepository.findById(applicationId)
            .orElseThrow(() -> new ResourceNotFoundException("Application not found."));
        Job job = app.getJob();

        if (!job.getRecruiter().getId().equals(recruiterId)) {
            throw new ForbiddenException("You can only manage applications belonging to your own job postings.");
        }

        ApplicationStatus newStatus;
        try {
            newStatus = ApplicationStatus.valueOf(req.getStatus().trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Invalid application status.");
        }

        app.setStatus(newStatus);
        if (req.getNote() != null) {
            app.setRecruiterNote(req.getNote().trim());
        }
        app = applicationRepository.save(app);

        User student = app.getStudent();
        String readableStatus = newStatus.name().replace('_', ' ');
        String message = "Your application for " + job.getTitle() + " at " + job.getCompany()
            + " is now " + readableStatus + ".";
        if (app.getRecruiterNote() != null && !app.getRecruiterNote().isBlank()) {
            message += " Note: " + app.getRecruiterNote();
        }

        notificationService.createNotification(
            student,
            "Application Status: " + readableStatus,
            message,
            NotificationType.STATUS_UPDATE,
            app.getId()
        );

        String studentEmail = student.getEmail();
        String studentName = student.getName();
        String jobTitle = job.getTitle();
        String company = job.getCompany();

        switch (newStatus) {
            case SHORTLISTED -> emailService.sendShortlistedEmail(studentEmail, studentName, jobTitle, company, app.getRecruiterNote());
            case REJECTED -> emailService.sendRejectionEmail(studentEmail, studentName, jobTitle, company, app.getRecruiterNote());
            case SELECTED -> emailService.sendSelectionEmail(studentEmail, studentName, jobTitle, company, app.getRecruiterNote());
            default -> {}
        }

        return toApplicationResponse(app);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getRecruiterStats(Long recruiterId) {
        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("totalJobs", jobRepository.countByRecruiterId(recruiterId));
        stats.put("openJobs", jobRepository.countByRecruiterIdAndStatus(recruiterId, JobStatus.OPEN));
        stats.put("totalApplications", applicationRepository.countByJobRecruiterId(recruiterId));
        stats.put("appliedCount", applicationRepository.countByJobRecruiterIdAndStatus(recruiterId, ApplicationStatus.APPLIED));
        stats.put("underReviewCount", applicationRepository.countByJobRecruiterIdAndStatus(recruiterId, ApplicationStatus.UNDER_REVIEW));
        stats.put("shortlistedCount", applicationRepository.countByJobRecruiterIdAndStatus(recruiterId, ApplicationStatus.SHORTLISTED));
        stats.put("interviewScheduledCount", applicationRepository.countByJobRecruiterIdAndStatus(recruiterId, ApplicationStatus.INTERVIEW_SCHEDULED));
        stats.put("selectedCount", applicationRepository.countByJobRecruiterIdAndStatus(recruiterId, ApplicationStatus.SELECTED));
        stats.put("rejectedCount", applicationRepository.countByJobRecruiterIdAndStatus(recruiterId, ApplicationStatus.REJECTED));
        stats.put("upcomingInterviews", interviewRepository.countByApplicationJobRecruiterIdAndStatus(recruiterId, InterviewStatus.SCHEDULED));
        return stats;
    }

    public ApplicationResponse toApplicationResponse(Application app) {
        User student = app.getStudent();
        StudentProfile sp = studentProfileRepository.findByUserId(student.getId()).orElse(null);
        Resume activeResume = app.getResume() != null
            ? app.getResume()
            : resumeRepository.findFirstByStudentIdAndActiveTrueOrderByUploadedAtDesc(student.getId()).orElse(null);
        StudentProfileDto studentDto = DtoMapper.toStudentProfileDto(student, sp, activeResume);

        Job job = app.getJob();
        boolean verified = recruiterProfileRepository.findByUserId(job.getRecruiter().getId())
            .map(RecruiterProfile::isVerified)
            .orElse(false);
        JobResponse jobDto = DtoMapper.toJobResponse(
            job,
            applicationRepository.countByJobId(job.getId()),
            verified,
            true,
            null
        );

        List<InterviewResponse> interviews = interviewRepository
            .findByApplicationIdOrderByInterviewDateAscInterviewTimeAsc(app.getId())
            .stream()
            .map(DtoMapper::toInterviewResponse)
            .toList();

        return DtoMapper.toApplicationResponse(app, studentDto, jobDto, interviews);
    }
}
