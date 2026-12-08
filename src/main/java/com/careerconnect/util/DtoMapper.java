package com.careerconnect.util;

import com.careerconnect.dto.*;
import com.careerconnect.model.*;

import java.util.List;

public final class DtoMapper {

    private DtoMapper() {}

    public static AuthUserResponse toAuthUser(User u, StudentProfile sp, RecruiterProfile rp) {
        AuthUserResponse dto = new AuthUserResponse();
        dto.setId(u.getId());
        dto.setName(u.getName());
        dto.setEmail(u.getEmail());
        dto.setRole(u.getRole());
        dto.setPhone(u.getPhone());
        dto.setActive(u.isActive());
        if (sp != null) {
            dto.setProfileCompletion(sp.getProfileCompletion());
        }
        if (rp != null) {
            dto.setVerifiedRecruiter(rp.isVerified());
            dto.setCompanyName(rp.getCompanyName());
        }
        return dto;
    }

    public static ResumeResponse toResumeResponse(Resume r) {
        if (r == null) return null;
        ResumeResponse dto = new ResumeResponse();
        dto.setId(r.getId());
        dto.setOriginalFilename(r.getOriginalFilename());
        dto.setContentType(r.getContentType());
        dto.setFileSize(r.getFileSize());
        dto.setActive(r.isActive());
        dto.setUploadedAt(r.getUploadedAt());
        return dto;
    }

    public static StudentProfileDto toStudentProfileDto(User u, StudentProfile sp, Resume activeResume) {
        StudentProfileDto dto = new StudentProfileDto();
        dto.setUserId(u.getId());
        dto.setName(u.getName());
        dto.setEmail(u.getEmail());
        dto.setPhone(u.getPhone());
        if (sp != null) {
            dto.setCollege(sp.getCollege());
            dto.setDegree(sp.getDegree());
            dto.setBranch(sp.getBranch());
            dto.setGraduationYear(sp.getGraduationYear());
            dto.setCgpa(sp.getCgpa());
            dto.setSkills(sp.getSkills());
            dto.setBio(sp.getBio());
            dto.setPortfolioUrl(sp.getPortfolioUrl());
            dto.setLinkedinUrl(sp.getLinkedinUrl());
            dto.setGithubUrl(sp.getGithubUrl());
            dto.setProfileCompletion(sp.getProfileCompletion());
        } else {
            dto.setProfileCompletion(0);
        }
        dto.setActiveResume(toResumeResponse(activeResume));
        return dto;
    }

    public static RecruiterProfileDto toRecruiterProfileDto(User u, RecruiterProfile rp) {
        RecruiterProfileDto dto = new RecruiterProfileDto();
        dto.setUserId(u.getId());
        dto.setName(u.getName());
        dto.setEmail(u.getEmail());
        dto.setPhone(u.getPhone());
        if (rp != null) {
            dto.setCompanyName(rp.getCompanyName());
            dto.setCompanyWebsite(rp.getCompanyWebsite());
            dto.setIndustry(rp.getIndustry());
            dto.setCompanySize(rp.getCompanySize());
            dto.setLocation(rp.getLocation());
            dto.setDesignation(rp.getDesignation());
            dto.setDescription(rp.getDescription());
            dto.setVerified(rp.isVerified());
            dto.setVerifiedAt(rp.getVerifiedAt());
        }
        return dto;
    }

    public static JobResponse toJobResponse(Job j, long applicantCount, boolean recruiterVerified,
                                            boolean alreadyApplied, EligibilityResultDto eligibility) {
        JobResponse dto = new JobResponse();
        dto.setId(j.getId());
        dto.setRecruiterId(j.getRecruiter().getId());
        dto.setRecruiterName(j.getRecruiter().getName());
        dto.setRecruiterVerified(recruiterVerified);
        dto.setTitle(j.getTitle());
        dto.setCompany(j.getCompany());
        dto.setLocation(j.getLocation());
        dto.setJobType(j.getJobType());
        dto.setDescription(j.getDescription());
        dto.setRequiredSkills(j.getRequiredSkills());
        dto.setMinCgpa(j.getMinCgpa());
        dto.setEligibleGraduationYear(j.getEligibleGraduationYear());
        dto.setRequiredDegree(j.getRequiredDegree());
        dto.setRequiredBranch(j.getRequiredBranch());
        dto.setSalaryOrStipend(j.getSalaryOrStipend());
        dto.setOpenings(j.getOpenings());
        dto.setDeadline(j.getDeadline());
        dto.setStatus(j.getStatus());
        dto.setApprovalNote(j.getApprovalNote());
        dto.setApplicantCount(applicantCount);
        dto.setAlreadyApplied(alreadyApplied);
        dto.setEligibility(eligibility);
        dto.setCreatedAt(j.getCreatedAt());
        dto.setUpdatedAt(j.getUpdatedAt());
        return dto;
    }

    public static InterviewResponse toInterviewResponse(Interview i) {
        InterviewResponse dto = new InterviewResponse();
        Application a = i.getApplication();
        Job j = a.getJob();
        User s = a.getStudent();
        dto.setId(i.getId());
        dto.setApplicationId(a.getId());
        dto.setJobId(j.getId());
        dto.setJobTitle(j.getTitle());
        dto.setCompany(j.getCompany());
        dto.setStudentId(s.getId());
        dto.setStudentName(s.getName());
        dto.setStudentEmail(s.getEmail());
        dto.setInterviewDate(i.getInterviewDate());
        dto.setInterviewTime(i.getInterviewTime());
        dto.setInterviewType(i.getInterviewType());
        dto.setMeetingLinkOrLocation(i.getMeetingLinkOrLocation());
        dto.setInstructions(i.getInstructions());
        dto.setStatus(i.getStatus());
        dto.setReminderSent(i.isReminderSent());
        dto.setCreatedAt(i.getCreatedAt());
        return dto;
    }

    public static ApplicationResponse toApplicationResponse(Application a, StudentProfileDto studentDto,
                                                            JobResponse jobDto, List<InterviewResponse> interviews) {
        ApplicationResponse dto = new ApplicationResponse();
        dto.setId(a.getId());
        dto.setStatus(a.getStatus());
        dto.setCoverLetter(a.getCoverLetter());
        dto.setRecruiterNote(a.getRecruiterNote());
        dto.setEligibleAtApply(a.isEligibleAtApply());
        dto.setEligibilitySummary(a.getEligibilitySummary());
        dto.setAppliedAt(a.getAppliedAt());
        dto.setUpdatedAt(a.getUpdatedAt());
        dto.setJob(jobDto);
        dto.setStudent(studentDto);
        dto.setResume(toResumeResponse(a.getResume()));
        dto.setInterviews(interviews);
        return dto;
    }

    public static NotificationResponse toNotificationResponse(Notification n) {
        NotificationResponse dto = new NotificationResponse();
        dto.setId(n.getId());
        dto.setTitle(n.getTitle());
        dto.setMessage(n.getMessage());
        dto.setType(n.getType());
        dto.setReferenceId(n.getReferenceId());
        dto.setReadFlag(n.isReadFlag());
        dto.setCreatedAt(n.getCreatedAt());
        return dto;
    }
}
