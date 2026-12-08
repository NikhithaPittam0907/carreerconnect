package com.careerconnect.controller;

import com.careerconnect.dto.ApplicationResponse;
import com.careerconnect.dto.ApplyRequest;
import com.careerconnect.dto.UpdateApplicationStatusRequest;
import com.careerconnect.security.CustomUserDetails;
import com.careerconnect.service.ApplicationService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ApplicationController {

    private final ApplicationService applicationService;

    public ApplicationController(ApplicationService applicationService) {
        this.applicationService = applicationService;
    }

    @PostMapping("/jobs/{jobId}/apply")
    public ResponseEntity<ApplicationResponse> apply(@PathVariable Long jobId,
                                                     @RequestBody(required = false) ApplyRequest request,
                                                     @AuthenticationPrincipal CustomUserDetails user) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(applicationService.applyForJob(jobId, user.getId(), request));
    }

    @GetMapping("/applications/mine")
    public ResponseEntity<List<ApplicationResponse>> myApplications(@AuthenticationPrincipal CustomUserDetails user) {
        return ResponseEntity.ok(applicationService.getStudentApplications(user.getId()));
    }

    @GetMapping("/applications/{id}")
    public ResponseEntity<ApplicationResponse> getMyApplication(@PathVariable Long id,
                                                                @AuthenticationPrincipal CustomUserDetails user) {
        return ResponseEntity.ok(applicationService.getStudentApplicationById(id, user.getId()));
    }

    @GetMapping("/recruiter/applications")
    public ResponseEntity<Page<ApplicationResponse>> recruiterApplications(
            @AuthenticationPrincipal CustomUserDetails user,
            @RequestParam(required = false) Long jobId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Double minCgpa,
            @RequestParam(required = false) Integer graduationYear,
            @RequestParam(required = false) String skill,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(applicationService.getRecruiterApplicants(
            user.getId(), jobId, status, minCgpa, graduationYear, skill, page, size
        ));
    }

    @PutMapping("/applications/{id}/status")
    public ResponseEntity<ApplicationResponse> updateStatus(@PathVariable Long id,
                                                            @Valid @RequestBody UpdateApplicationStatusRequest request,
                                                            @AuthenticationPrincipal CustomUserDetails user) {
        return ResponseEntity.ok(applicationService.updateApplicationStatus(id, user.getId(), request));
    }

    @GetMapping("/recruiter/stats")
    public ResponseEntity<Map<String, Object>> recruiterStats(@AuthenticationPrincipal CustomUserDetails user) {
        return ResponseEntity.ok(applicationService.getRecruiterStats(user.getId()));
    }
}
