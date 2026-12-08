package com.careerconnect.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDate;

public class JobRequest {
    @NotBlank(message = "Job title is required")
    @Size(max = 200)
    private String title;

    @Size(max = 200)
    private String company;

    @Size(max = 150)
    private String location;

    @NotBlank(message = "Job type is required")
    private String jobType;

    @NotBlank(message = "Job description is required")
    @Size(max = 4000)
    private String description;

    private String requiredSkills;

    @DecimalMin(value = "0.0", message = "Minimum CGPA cannot be negative")
    @DecimalMax(value = "10.0", message = "Minimum CGPA cannot exceed 10.0")
    private Double minCgpa;

    @Min(value = 2000, message = "Graduation year must be valid")
    @Max(value = 2035, message = "Graduation year must be valid")
    private Integer eligibleGraduationYear;

    private String requiredDegree;
    private String requiredBranch;
    private String salaryOrStipend;

    @Min(value = 1, message = "Openings must be at least 1")
    private Integer openings;

    private LocalDate deadline;
    private String status;

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getCompany() { return company; }
    public void setCompany(String company) { this.company = company; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public String getJobType() { return jobType; }
    public void setJobType(String jobType) { this.jobType = jobType; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getRequiredSkills() { return requiredSkills; }
    public void setRequiredSkills(String requiredSkills) { this.requiredSkills = requiredSkills; }
    public Double getMinCgpa() { return minCgpa; }
    public void setMinCgpa(Double minCgpa) { this.minCgpa = minCgpa; }
    public Integer getEligibleGraduationYear() { return eligibleGraduationYear; }
    public void setEligibleGraduationYear(Integer eligibleGraduationYear) { this.eligibleGraduationYear = eligibleGraduationYear; }
    public String getRequiredDegree() { return requiredDegree; }
    public void setRequiredDegree(String requiredDegree) { this.requiredDegree = requiredDegree; }
    public String getRequiredBranch() { return requiredBranch; }
    public void setRequiredBranch(String requiredBranch) { this.requiredBranch = requiredBranch; }
    public String getSalaryOrStipend() { return salaryOrStipend; }
    public void setSalaryOrStipend(String salaryOrStipend) { this.salaryOrStipend = salaryOrStipend; }
    public Integer getOpenings() { return openings; }
    public void setOpenings(Integer openings) { this.openings = openings; }
    public LocalDate getDeadline() { return deadline; }
    public void setDeadline(LocalDate deadline) { this.deadline = deadline; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
