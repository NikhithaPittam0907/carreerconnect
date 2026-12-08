package com.careerconnect.repository;

import com.careerconnect.model.Resume;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ResumeRepository extends JpaRepository<Resume, Long> {
    Optional<Resume> findFirstByStudentIdAndActiveTrueOrderByUploadedAtDesc(Long studentId);
    List<Resume> findByStudentIdOrderByUploadedAtDesc(Long studentId);
}
