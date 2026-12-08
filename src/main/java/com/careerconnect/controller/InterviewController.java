package com.careerconnect.controller;

import com.careerconnect.dto.InterviewRequest;
import com.careerconnect.dto.InterviewResponse;
import com.careerconnect.security.CustomUserDetails;
import com.careerconnect.service.InterviewService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/interviews")
public class InterviewController {

    private final InterviewService interviewService;

    public InterviewController(InterviewService interviewService) {
        this.interviewService = interviewService;
    }

    @PostMapping
    public ResponseEntity<InterviewResponse> schedule(@Valid @RequestBody InterviewRequest request,
                                                      @AuthenticationPrincipal CustomUserDetails user) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(interviewService.scheduleInterview(user.getId(), request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<InterviewResponse> update(@PathVariable Long id,
                                                    @Valid @RequestBody InterviewRequest request,
                                                    @AuthenticationPrincipal CustomUserDetails user) {
        return ResponseEntity.ok(interviewService.updateInterview(id, user.getId(), request));
    }

    @GetMapping("/mine")
    public ResponseEntity<List<InterviewResponse>> myInterviews(@AuthenticationPrincipal CustomUserDetails user) {
        return ResponseEntity.ok(interviewService.getStudentInterviews(user.getId()));
    }

    @GetMapping("/recruiter")
    public ResponseEntity<List<InterviewResponse>> recruiterInterviews(@AuthenticationPrincipal CustomUserDetails user) {
        return ResponseEntity.ok(interviewService.getRecruiterInterviews(user.getId()));
    }
}
