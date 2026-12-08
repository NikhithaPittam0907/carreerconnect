package com.careerconnect.controller;

import com.careerconnect.dto.EligibilityResultDto;
import com.careerconnect.dto.JobRequest;
import com.careerconnect.dto.JobResponse;
import com.careerconnect.model.Role;
import com.careerconnect.security.CustomUserDetails;
import com.careerconnect.service.ApplicationService;
import com.careerconnect.service.JobService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/jobs")
public class JobController {

    private final JobService jobService;
    private final ApplicationService applicationService;

    public JobController(JobService jobService, ApplicationService applicationService) {
        this.jobService = jobService;
        this.applicationService = applicationService;
    }

    @GetMapping
    public ResponseEntity<Page<JobResponse>> searchJobs(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String company,
            @RequestParam(required = false) String location,
            @RequestParam(required = false) String jobType,
            @RequestParam(required = false) String skill,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size,
            @AuthenticationPrincipal CustomUserDetails user) {
        Long uid = user != null ? user.getId() : null;
        Role role = user != null ? user.getRole() : null;
        return ResponseEntity.ok(jobService.searchPublicJobs(keyword, company, location, jobType, skill, page, size, uid, role));
    }

    @GetMapping("/{id}")
    public ResponseEntity<JobResponse> getJob(@PathVariable Long id,
                                              @AuthenticationPrincipal CustomUserDetails user) {
        Long uid = user != null ? user.getId() : null;
        Role role = user != null ? user.getRole() : null;
        return ResponseEntity.ok(jobService.getJobById(id, uid, role));
    }

    @GetMapping("/{id}/eligibility")
    public ResponseEntity<EligibilityResultDto> checkEligibility(@PathVariable Long id,
                                                                 @AuthenticationPrincipal CustomUserDetails user) {
        return ResponseEntity.ok(applicationService.checkEligibility(id, user.getId()));
    }

    @GetMapping("/mine")
    public ResponseEntity<Page<JobResponse>> myJobs(@AuthenticationPrincipal CustomUserDetails user,
                                                    @RequestParam(defaultValue = "0") int page,
                                                    @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(jobService.getRecruiterJobs(user.getId(), page, size));
    }

    @PostMapping
    public ResponseEntity<JobResponse> createJob(@Valid @RequestBody JobRequest request,
                                                 @AuthenticationPrincipal CustomUserDetails user) {
        return ResponseEntity.status(HttpStatus.CREATED).body(jobService.createJob(user.getId(), request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<JobResponse> updateJob(@PathVariable Long id,
                                                 @Valid @RequestBody JobRequest request,
                                                 @AuthenticationPrincipal CustomUserDetails user) {
        return ResponseEntity.ok(jobService.updateJob(id, user.getId(), request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> deleteJob(@PathVariable Long id,
                                                         @AuthenticationPrincipal CustomUserDetails user) {
        jobService.deleteJob(id, user.getId(), user.getRole());
        return ResponseEntity.ok(Map.of("message", "Job deleted successfully"));
    }
}
