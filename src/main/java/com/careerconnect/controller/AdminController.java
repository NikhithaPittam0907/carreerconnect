package com.careerconnect.controller;

import com.careerconnect.dto.AdminJobDecisionRequest;
import com.careerconnect.dto.ApplicationResponse;
import com.careerconnect.dto.JobResponse;
import com.careerconnect.model.Role;
import com.careerconnect.security.CustomUserDetails;
import com.careerconnect.service.AdminService;
import com.careerconnect.service.JobService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AdminService adminService;
    private final JobService jobService;

    public AdminController(AdminService adminService, JobService jobService) {
        this.adminService = adminService;
        this.jobService = jobService;
    }

    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> stats() {
        return ResponseEntity.ok(adminService.getPlatformStats());
    }

    @GetMapping("/users")
    public ResponseEntity<Page<Map<String, Object>>> users(
            @RequestParam(required = false) String role,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(adminService.listUsers(role, keyword, page, size));
    }

    @PutMapping("/users/{id}/toggle-active")
    public ResponseEntity<Map<String, Object>> toggleActive(@PathVariable Long id,
                                                            @AuthenticationPrincipal CustomUserDetails admin) {
        return ResponseEntity.ok(adminService.toggleUserActive(id, admin.getId()));
    }

    @PutMapping("/recruiters/{id}/verify")
    public ResponseEntity<Map<String, Object>> verifyRecruiter(@PathVariable Long id,
                                                               @RequestParam(defaultValue = "true") boolean verified) {
        return ResponseEntity.ok(adminService.verifyRecruiter(id, verified));
    }

    @GetMapping("/jobs")
    public ResponseEntity<Page<JobResponse>> jobs(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(adminService.listAllJobs(status, page, size));
    }

    @PutMapping("/jobs/{id}/decision")
    public ResponseEntity<JobResponse> decideJob(@PathVariable Long id,
                                                 @Valid @RequestBody AdminJobDecisionRequest request) {
        return ResponseEntity.ok(adminService.decideJob(id, request));
    }

    @DeleteMapping("/jobs/{id}")
    public ResponseEntity<Map<String, String>> removeJob(@PathVariable Long id,
                                                         @AuthenticationPrincipal CustomUserDetails admin) {
        jobService.deleteJob(id, admin.getId(), Role.ADMIN);
        return ResponseEntity.ok(Map.of("message", "Job removed by administrator"));
    }

    @GetMapping("/applications")
    public ResponseEntity<Page<ApplicationResponse>> applications(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(adminService.listAllApplications(page, size));
    }
}
