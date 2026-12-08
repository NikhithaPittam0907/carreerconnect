package com.careerconnect.service;

import com.careerconnect.dto.RecruiterProfileDto;
import com.careerconnect.dto.StudentProfileDto;
import com.careerconnect.exception.ResourceNotFoundException;
import com.careerconnect.model.RecruiterProfile;
import com.careerconnect.model.Resume;
import com.careerconnect.model.StudentProfile;
import com.careerconnect.model.User;
import com.careerconnect.repository.RecruiterProfileRepository;
import com.careerconnect.repository.ResumeRepository;
import com.careerconnect.repository.StudentProfileRepository;
import com.careerconnect.repository.UserRepository;
import com.careerconnect.util.DtoMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProfileService {

    private final UserRepository userRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final RecruiterProfileRepository recruiterProfileRepository;
    private final ResumeRepository resumeRepository;

    public ProfileService(UserRepository userRepository,
                          StudentProfileRepository studentProfileRepository,
                          RecruiterProfileRepository recruiterProfileRepository,
                          ResumeRepository resumeRepository) {
        this.userRepository = userRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.recruiterProfileRepository = recruiterProfileRepository;
        this.resumeRepository = resumeRepository;
    }

    @Transactional(readOnly = true)
    public StudentProfileDto getStudentProfile(Long userId) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("User not found."));
        StudentProfile sp = studentProfileRepository.findByUserId(userId).orElse(null);
        Resume activeResume = resumeRepository.findFirstByStudentIdAndActiveTrueOrderByUploadedAtDesc(userId).orElse(null);
        return DtoMapper.toStudentProfileDto(user, sp, activeResume);
    }

    @Transactional
    public StudentProfileDto updateStudentProfile(Long userId, StudentProfileDto dto) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("User not found."));

        if (dto.getName() != null && !dto.getName().isBlank()) {
            user.setName(dto.getName().trim());
        }
        if (dto.getPhone() != null) {
            user.setPhone(dto.getPhone().trim());
        }
        userRepository.save(user);

        StudentProfile sp = studentProfileRepository.findByUserId(userId).orElseGet(() -> {
            StudentProfile created = new StudentProfile();
            created.setUser(user);
            return created;
        });

        sp.setCollege(trimOrNull(dto.getCollege()));
        sp.setDegree(trimOrNull(dto.getDegree()));
        sp.setBranch(trimOrNull(dto.getBranch()));
        sp.setGraduationYear(dto.getGraduationYear());
        sp.setCgpa(dto.getCgpa());
        sp.setSkills(trimOrNull(dto.getSkills()));
        sp.setBio(trimOrNull(dto.getBio()));
        sp.setPortfolioUrl(trimOrNull(dto.getPortfolioUrl()));
        sp.setLinkedinUrl(trimOrNull(dto.getLinkedinUrl()));
        sp.setGithubUrl(trimOrNull(dto.getGithubUrl()));

        Resume activeResume = resumeRepository.findFirstByStudentIdAndActiveTrueOrderByUploadedAtDesc(userId).orElse(null);
        sp.setProfileCompletion(calculateCompletion(user, sp, activeResume != null));
        studentProfileRepository.save(sp);

        return DtoMapper.toStudentProfileDto(user, sp, activeResume);
    }

    @Transactional
    public void refreshStudentCompletion(Long userId) {
        User user = userRepository.findById(userId).orElse(null);
        if (user == null) return;
        StudentProfile sp = studentProfileRepository.findByUserId(userId).orElse(null);
        if (sp == null) return;
        boolean hasResume = resumeRepository.findFirstByStudentIdAndActiveTrueOrderByUploadedAtDesc(userId).isPresent();
        sp.setProfileCompletion(calculateCompletion(user, sp, hasResume));
        studentProfileRepository.save(sp);
    }

    public int calculateCompletion(User user, StudentProfile sp, boolean hasResume) {
        int score = 0;
        if (hasText(user.getName())) score += 10;
        if (hasText(user.getPhone())) score += 5;
        if (sp != null) {
            if (hasText(sp.getCollege())) score += 15;
            if (hasText(sp.getDegree())) score += 10;
            if (hasText(sp.getBranch())) score += 10;
            if (sp.getGraduationYear() != null) score += 10;
            if (sp.getCgpa() != null) score += 10;
            if (hasText(sp.getSkills())) score += 10;
            if (hasText(sp.getBio())) score += 5;
        }
        if (hasResume) score += 15;
        return Math.min(100, score);
    }

    @Transactional(readOnly = true)
    public RecruiterProfileDto getRecruiterProfile(Long userId) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("User not found."));
        RecruiterProfile rp = recruiterProfileRepository.findByUserId(userId).orElse(null);
        return DtoMapper.toRecruiterProfileDto(user, rp);
    }

    @Transactional
    public RecruiterProfileDto updateRecruiterProfile(Long userId, RecruiterProfileDto dto) {
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("User not found."));

        if (dto.getName() != null && !dto.getName().isBlank()) {
            user.setName(dto.getName().trim());
        }
        if (dto.getPhone() != null) {
            user.setPhone(dto.getPhone().trim());
        }
        userRepository.save(user);

        RecruiterProfile rp = recruiterProfileRepository.findByUserId(userId).orElseGet(() -> {
            RecruiterProfile created = new RecruiterProfile();
            created.setUser(user);
            return created;
        });

        if (hasText(dto.getCompanyName())) {
            rp.setCompanyName(dto.getCompanyName().trim());
        } else if (!hasText(rp.getCompanyName())) {
            rp.setCompanyName(user.getName() + " Company");
        }
        rp.setCompanyWebsite(trimOrNull(dto.getCompanyWebsite()));
        rp.setIndustry(trimOrNull(dto.getIndustry()));
        rp.setCompanySize(trimOrNull(dto.getCompanySize()));
        rp.setLocation(trimOrNull(dto.getLocation()));
        rp.setDesignation(trimOrNull(dto.getDesignation()));
        rp.setDescription(trimOrNull(dto.getDescription()));
        recruiterProfileRepository.save(rp);

        return DtoMapper.toRecruiterProfileDto(user, rp);
    }

    private String trimOrNull(String s) {
        return (s == null || s.trim().isEmpty()) ? null : s.trim();
    }

    private boolean hasText(String s) {
        return s != null && !s.trim().isEmpty();
    }
}
