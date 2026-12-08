package com.careerconnect.service;

import com.careerconnect.dto.ResumeResponse;
import com.careerconnect.exception.BadRequestException;
import com.careerconnect.exception.ForbiddenException;
import com.careerconnect.exception.ResourceNotFoundException;
import com.careerconnect.model.Application;
import com.careerconnect.model.Resume;
import com.careerconnect.model.Role;
import com.careerconnect.model.User;
import com.careerconnect.repository.ApplicationRepository;
import com.careerconnect.repository.ResumeRepository;
import com.careerconnect.repository.UserRepository;
import com.careerconnect.util.DtoMapper;
import com.careerconnect.util.FileValidationUtil;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.UUID;

@Service
public class ResumeService {

    private final ResumeRepository resumeRepository;
    private final UserRepository userRepository;
    private final ApplicationRepository applicationRepository;
    private final ProfileService profileService;
    private final Path uploadRoot;

    public ResumeService(ResumeRepository resumeRepository,
                         UserRepository userRepository,
                         ApplicationRepository applicationRepository,
                         ProfileService profileService,
                         @Value("${app.upload.dir:./uploads/resumes}") String uploadDir) {
        this.resumeRepository = resumeRepository;
        this.userRepository = userRepository;
        this.applicationRepository = applicationRepository;
        this.profileService = profileService;
        this.uploadRoot = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    @Transactional
    public ResumeResponse uploadResume(Long studentId, MultipartFile file) {
        FileValidationUtil.validatePdfResume(file);

        User student = userRepository.findById(studentId)
            .orElseThrow(() -> new ResourceNotFoundException("Student account not found."));
        if (student.getRole() != Role.STUDENT) {
            throw new ForbiddenException("Only students can upload resumes.");
        }

        try {
            Files.createDirectories(uploadRoot);
        } catch (IOException ex) {
            throw new BadRequestException("Could not initialize resume storage directory.");
        }

        String safeOriginal = FileValidationUtil.sanitizeFilename(file.getOriginalFilename());
        String storedName = "student_" + studentId + "_" + UUID.randomUUID() + ".pdf";
        Path targetPath = uploadRoot.resolve(storedName).normalize();
        if (!targetPath.startsWith(uploadRoot)) {
            throw new BadRequestException("Invalid storage path.");
        }

        try {
            Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            throw new BadRequestException("Failed to store resume file.");
        }

        // Deactivate previous active resumes
        List<Resume> existing = resumeRepository.findByStudentIdOrderByUploadedAtDesc(studentId);
        for (Resume old : existing) {
            if (old.isActive()) {
                old.setActive(false);
            }
        }
        resumeRepository.saveAll(existing);

        Resume resume = new Resume();
        resume.setStudent(student);
        resume.setOriginalFilename(safeOriginal);
        resume.setStoredFilename(storedName);
        resume.setContentType("application/pdf");
        resume.setFileSize(file.getSize());
        resume.setStoragePath(targetPath.toString());
        resume.setActive(true);
        resume = resumeRepository.save(resume);

        profileService.refreshStudentCompletion(studentId);
        return DtoMapper.toResumeResponse(resume);
    }

    @Transactional(readOnly = true)
    public List<ResumeResponse> getStudentResumes(Long studentId) {
        return resumeRepository.findByStudentIdOrderByUploadedAtDesc(studentId)
            .stream()
            .map(DtoMapper::toResumeResponse)
            .toList();
    }

    @Transactional
    public void deleteResume(Long resumeId, Long studentId) {
        Resume resume = resumeRepository.findById(resumeId)
            .orElseThrow(() -> new ResourceNotFoundException("Resume not found."));
        if (!resume.getStudent().getId().equals(studentId)) {
            throw new ForbiddenException("You cannot delete another student's resume.");
        }
        try {
            Files.deleteIfExists(Paths.get(resume.getStoragePath()));
        } catch (IOException ignored) {
        }
        resumeRepository.delete(resume);
        profileService.refreshStudentCompletion(studentId);
    }

    @Transactional(readOnly = true)
    public ResumeDownloadPayload loadResumeForDownload(Long resumeId, Long requesterId, Role requesterRole) {
        Resume resume = resumeRepository.findById(resumeId)
            .orElseThrow(() -> new ResourceNotFoundException("Resume not found."));

        boolean authorized = false;
        if (requesterRole == Role.ADMIN) {
            authorized = true;
        } else if (requesterRole == Role.STUDENT) {
            authorized = resume.getStudent().getId().equals(requesterId);
        } else if (requesterRole == Role.RECRUITER) {
            // Recruiter may only download resumes of students who applied to this recruiter's jobs
            List<Application> studentApps = applicationRepository.findByStudentIdOrderByAppliedAtDesc(resume.getStudent().getId());
            authorized = studentApps.stream()
                .anyMatch(app -> app.getJob().getRecruiter().getId().equals(requesterId));
        }

        if (!authorized) {
            throw new ForbiddenException("You are not authorized to download this resume.");
        }

        Path path = Paths.get(resume.getStoragePath()).normalize();
        try {
            Resource resource = new UrlResource(path.toUri());
            if (!resource.exists() || !resource.isReadable()) {
                throw new ResourceNotFoundException("Resume file is no longer available on disk.");
            }
            return new ResumeDownloadPayload(resume.getOriginalFilename(), resource);
        } catch (MalformedURLException ex) {
            throw new ResourceNotFoundException("Resume file path is invalid.");
        }
    }

    public record ResumeDownloadPayload(String filename, Resource resource) {}
}
