package com.careerconnect.controller;

import com.careerconnect.dto.ResumeResponse;
import com.careerconnect.security.CustomUserDetails;
import com.careerconnect.service.ResumeService;
import com.careerconnect.service.ResumeService.ResumeDownloadPayload;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/resumes")
public class ResumeController {

    private final ResumeService resumeService;

    public ResumeController(ResumeService resumeService) {
        this.resumeService = resumeService;
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ResumeResponse> uploadResume(@AuthenticationPrincipal CustomUserDetails user,
                                                       @RequestParam("file") MultipartFile file) {
        return ResponseEntity.status(HttpStatus.CREATED).body(resumeService.uploadResume(user.getId(), file));
    }

    @GetMapping("/mine")
    public ResponseEntity<List<ResumeResponse>> myResumes(@AuthenticationPrincipal CustomUserDetails user) {
        return ResponseEntity.ok(resumeService.getStudentResumes(user.getId()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, String>> deleteResume(@PathVariable Long id,
                                                            @AuthenticationPrincipal CustomUserDetails user) {
        resumeService.deleteResume(id, user.getId());
        return ResponseEntity.ok(Map.of("message", "Resume deleted successfully"));
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<Resource> downloadResume(@PathVariable Long id,
                                                   @AuthenticationPrincipal CustomUserDetails user) {
        ResumeDownloadPayload payload = resumeService.loadResumeForDownload(id, user.getId(), user.getRole());
        return ResponseEntity.ok()
            .contentType(MediaType.APPLICATION_PDF)
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + payload.filename() + "\"")
            .body(payload.resource());
    }
}
