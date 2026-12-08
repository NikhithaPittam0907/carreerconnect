package com.careerconnect.controller;

import com.careerconnect.dto.RecruiterProfileDto;
import com.careerconnect.dto.StudentProfileDto;
import com.careerconnect.security.CustomUserDetails;
import com.careerconnect.service.ProfileService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class ProfileController {

    private final ProfileService profileService;

    public ProfileController(ProfileService profileService) {
        this.profileService = profileService;
    }

    @GetMapping("/student/profile")
    public ResponseEntity<StudentProfileDto> getStudentProfile(@AuthenticationPrincipal CustomUserDetails user) {
        return ResponseEntity.ok(profileService.getStudentProfile(user.getId()));
    }

    @PutMapping("/student/profile")
    public ResponseEntity<StudentProfileDto> updateStudentProfile(@AuthenticationPrincipal CustomUserDetails user,
                                                                  @Valid @RequestBody StudentProfileDto dto) {
        return ResponseEntity.ok(profileService.updateStudentProfile(user.getId(), dto));
    }

    @GetMapping("/recruiter/profile")
    public ResponseEntity<RecruiterProfileDto> getRecruiterProfile(@AuthenticationPrincipal CustomUserDetails user) {
        return ResponseEntity.ok(profileService.getRecruiterProfile(user.getId()));
    }

    @PutMapping("/recruiter/profile")
    public ResponseEntity<RecruiterProfileDto> updateRecruiterProfile(@AuthenticationPrincipal CustomUserDetails user,
                                                                      @Valid @RequestBody RecruiterProfileDto dto) {
        return ResponseEntity.ok(profileService.updateRecruiterProfile(user.getId(), dto));
    }
}
