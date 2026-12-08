package com.careerconnect.service;

import com.careerconnect.dto.EligibilityResultDto;
import com.careerconnect.dto.JobRequest;
import com.careerconnect.dto.JobResponse;
import com.careerconnect.exception.BadRequestException;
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

@Service
public class JobService {

    private final JobRepository jobRepository;
    private final UserRepository userRepository;
    private final RecruiterProfileRepository recruiterProfileRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final ApplicationRepository applicationRepository;
    private final EligibilityCalculator eligibilityCalculator;

    public JobService(JobRepository jobRepository,
                      UserRepository userRepository,
                      RecruiterProfileRepository recruiterProfileRepository,
                      StudentProfileRepository studentProfileRepository,
                      ApplicationRepository applicationRepository,
                      EligibilityCalculator eligibilityCalculator) {
        this.jobRepository = jobRepository;
        this.userRepository = userRepository;
        this.recruiterProfileRepository = recruiterProfileRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.applicationRepository = applicationRepository;
        this.eligibilityCalculator = eligibilityCalculator;
    }

    @Transactional
    public JobResponse createJob(Long recruiterId, JobRequest req) {
        User recruiter = userRepository.findById(recruiterId)
            .orElseThrow(() -> new ResourceNotFoundException("Recruiter account not found."));
        if (recruiter.getRole() != Role.RECRUITER) {
            throw new ForbiddenException("Only recruiters can post jobs.");
        }

        RecruiterProfile rp = recruiterProfileRepository.findByUserId(recruiterId).orElse(null);

        Job job = new Job();
        job.setRecruiter(recruiter);
        applyJobRequest(job, req, rp);
        job.setStatus(JobStatus.OPEN);
        job = jobRepository.save(job);

        return DtoMapper.toJobResponse(job, 0, rp != null && rp.isVerified(), false, null);
    }

    @Transactional
    public JobResponse updateJob(Long jobId, Long recruiterId, JobRequest req) {
        Job job = jobRepository.findById(jobId)
            .orElseThrow(() -> new ResourceNotFoundException("Job posting not found."));
        if (!job.getRecruiter().getId().equals(recruiterId)) {
            throw new ForbiddenException("You can only edit your own job postings.");
        }

        RecruiterProfile rp = recruiterProfileRepository.findByUserId(recruiterId).orElse(null);
        applyJobRequest(job, req, rp);

        if (req.getStatus() != null && !req.getStatus().isBlank()) {
            try {
                JobStatus requested = JobStatus.valueOf(req.getStatus().trim().toUpperCase());
                if (requested == JobStatus.OPEN || requested == JobStatus.CLOSED) {
                    job.setStatus(requested);
                }
            } catch (IllegalArgumentException ex) {
                throw new BadRequestException("Invalid job status.");
            }
        }

        job = jobRepository.save(job);
        long count = applicationRepository.countByJobId(job.getId());
        return DtoMapper.toJobResponse(job, count, rp != null && rp.isVerified(), false, null);
    }

    @Transactional
    public void deleteJob(Long jobId, Long requesterId, Role requesterRole) {
        Job job = jobRepository.findById(jobId)
            .orElseThrow(() -> new ResourceNotFoundException("Job posting not found."));
        if (requesterRole != Role.ADMIN && !job.getRecruiter().getId().equals(requesterId)) {
            throw new ForbiddenException("You can only delete your own job postings.");
        }
        jobRepository.delete(job);
    }

    @Transactional(readOnly = true)
    public Page<JobResponse> searchPublicJobs(String keyword, String company, String location, String jobTypeStr,
                                            String skill, int page, int size, Long currentUserId, Role currentRole) {
        JobType jobType = null;
        if (jobTypeStr != null && !jobTypeStr.isBlank()) {
            try {
                jobType = JobType.valueOf(jobTypeStr.trim().toUpperCase().replace("-", "_").replace(" ", "_"));
            } catch (IllegalArgumentException ex) {
                throw new BadRequestException("Invalid jobType filter. Use INTERNSHIP, FULL_TIME, or PART_TIME.");
            }
        }

        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50));
        Page<Job> jobsPage = jobRepository.searchJobs(
            JobStatus.OPEN,
            blankToNull(keyword),
            blankToNull(company),
            blankToNull(location),
            jobType,
            blankToNull(skill),
            pageable
        );

        StudentProfile studentProfile = (currentUserId != null && currentRole == Role.STUDENT)
            ? studentProfileRepository.findByUserId(currentUserId).orElse(null)
            : null;

        return jobsPage.map(job -> enrichJob(job, currentUserId, currentRole, studentProfile));
    }

    @Transactional(readOnly = true)
    public JobResponse getJobById(Long jobId, Long currentUserId, Role currentRole) {
        Job job = jobRepository.findById(jobId)
            .orElseThrow(() -> new ResourceNotFoundException("Job posting not found."));
        StudentProfile sp = (currentUserId != null && currentRole == Role.STUDENT)
            ? studentProfileRepository.findByUserId(currentUserId).orElse(null)
            : null;
        return enrichJob(job, currentUserId, currentRole, sp);
    }

    @Transactional(readOnly = true)
    public Page<JobResponse> getRecruiterJobs(Long recruiterId, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50));
        RecruiterProfile rp = recruiterProfileRepository.findByUserId(recruiterId).orElse(null);
        boolean verified = rp != null && rp.isVerified();

        return jobRepository.findByRecruiterIdOrderByCreatedAtDesc(recruiterId, pageable)
            .map(job -> DtoMapper.toJobResponse(
                job,
                applicationRepository.countByJobId(job.getId()),
                verified,
                false,
                null
            ));
    }

    private JobResponse enrichJob(Job job, Long currentUserId, Role currentRole, StudentProfile studentProfile) {
        long appCount = applicationRepository.countByJobId(job.getId());
        boolean verified = recruiterProfileRepository.findByUserId(job.getRecruiter().getId())
            .map(RecruiterProfile::isVerified)
            .orElse(false);

        boolean alreadyApplied = false;
        EligibilityResultDto eligibility = null;
        if (currentUserId != null && currentRole == Role.STUDENT) {
            alreadyApplied = applicationRepository.existsByStudentIdAndJobId(currentUserId, job.getId());
            eligibility = eligibilityCalculator.evaluate(job, studentProfile);
        }
        return DtoMapper.toJobResponse(job, appCount, verified, alreadyApplied, eligibility);
    }

    private void applyJobRequest(Job job, JobRequest req, RecruiterProfile rp) {
        job.setTitle(req.getTitle().trim());
        String company = blankToNull(req.getCompany());
        if (company == null && rp != null) {
            company = rp.getCompanyName();
        }
        job.setCompany(company != null ? company : "Company");
        job.setLocation(blankToNull(req.getLocation()));

        try {
            JobType jt = JobType.valueOf(req.getJobType().trim().toUpperCase().replace("-", "_").replace(" ", "_"));
            job.setJobType(jt);
        } catch (IllegalArgumentException ex) {
            throw new BadRequestException("Invalid jobType. Allowed values: INTERNSHIP, FULL_TIME, PART_TIME.");
        }

        job.setDescription(req.getDescription().trim());
        job.setRequiredSkills(blankToNull(req.getRequiredSkills()));
        job.setMinCgpa(req.getMinCgpa());
        job.setEligibleGraduationYear(req.getEligibleGraduationYear());
        job.setRequiredDegree(blankToNull(req.getRequiredDegree()));
        job.setRequiredBranch(blankToNull(req.getRequiredBranch()));
        job.setSalaryOrStipend(blankToNull(req.getSalaryOrStipend()));
        job.setOpenings(req.getOpenings() != null && req.getOpenings() > 0 ? req.getOpenings() : 1);
        job.setDeadline(req.getDeadline());
    }

    private String blankToNull(String s) {
        return (s == null || s.trim().isEmpty()) ? null : s.trim();
    }
}
