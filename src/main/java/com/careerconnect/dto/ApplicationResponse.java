package com.careerconnect.dto;

import com.careerconnect.model.ApplicationStatus;
import java.time.LocalDateTime;
import java.util.List;

public class ApplicationResponse {
    private Long id;
    private ApplicationStatus status;
    private String coverLetter;
    private String recruiterNote;
    private boolean eligibleAtApply;
    private String eligibilitySummary;
    private LocalDateTime appliedAt;
    private LocalDateTime updatedAt;
    private JobResponse job;
    private StudentProfileDto student;
    private ResumeResponse resume;
    private List<InterviewResponse> interviews;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public ApplicationStatus getStatus() { return status; }
    public void setStatus(ApplicationStatus status) { this.status = status; }
    public String getCoverLetter() { return coverLetter; }
    public void setCoverLetter(String coverLetter) { this.coverLetter = coverLetter; }
    public String getRecruiterNote() { return recruiterNote; }
    public void setRecruiterNote(String recruiterNote) { this.recruiterNote = recruiterNote; }
    public boolean isEligibleAtApply() { return eligibleAtApply; }
    public void setEligibleAtApply(boolean eligibleAtApply) { this.eligibleAtApply = eligibleAtApply; }
    public String getEligibilitySummary() { return eligibilitySummary; }
    public void setEligibilitySummary(String eligibilitySummary) { this.eligibilitySummary = eligibilitySummary; }
    public LocalDateTime getAppliedAt() { return appliedAt; }
    public void setAppliedAt(LocalDateTime appliedAt) { this.appliedAt = appliedAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    public JobResponse getJob() { return job; }
    public void setJob(JobResponse job) { this.job = job; }
    public StudentProfileDto getStudent() { return student; }
    public void setStudent(StudentProfileDto student) { this.student = student; }
    public ResumeResponse getResume() { return resume; }
    public void setResume(ResumeResponse resume) { this.resume = resume; }
    public List<InterviewResponse> getInterviews() { return interviews; }
    public void setInterviews(List<InterviewResponse> interviews) { this.interviews = interviews; }
}
