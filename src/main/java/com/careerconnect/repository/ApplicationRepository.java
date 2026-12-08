package com.careerconnect.repository;

import com.careerconnect.model.Application;
import com.careerconnect.model.ApplicationStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ApplicationRepository extends JpaRepository<Application, Long> {

    Optional<Application> findByStudentIdAndJobId(Long studentId, Long jobId);
    boolean existsByStudentIdAndJobId(Long studentId, Long jobId);
    List<Application> findByStudentIdOrderByAppliedAtDesc(Long studentId);
    Page<Application> findByStudentIdOrderByAppliedAtDesc(Long studentId, Pageable pageable);
    List<Application> findByJobIdOrderByAppliedAtDesc(Long jobId);
    long countByJobId(Long jobId);
    long countByStatus(ApplicationStatus status);
    long countByStudentId(Long studentId);
    long countByStudentIdAndStatus(Long studentId, ApplicationStatus status);
    long countByJobRecruiterId(Long recruiterId);
    long countByJobRecruiterIdAndStatus(Long recruiterId, ApplicationStatus status);

    @Query("""
        SELECT a FROM Application a
        JOIN a.job j
        JOIN a.student u
        LEFT JOIN u.studentProfile sp
        WHERE (:recruiterId IS NULL OR j.recruiter.id = :recruiterId)
          AND (:jobId IS NULL OR j.id = :jobId)
          AND (:status IS NULL OR a.status = :status)
          AND (:minCgpa IS NULL OR (sp.cgpa IS NOT NULL AND sp.cgpa >= :minCgpa))
          AND (:graduationYear IS NULL OR sp.graduationYear = :graduationYear)
          AND (:skill IS NULL OR (sp.skills IS NOT NULL AND LOWER(sp.skills) LIKE LOWER(CONCAT('%', :skill, '%'))))
        ORDER BY a.appliedAt DESC
        """)
    Page<Application> searchApplicants(
        @Param("recruiterId") Long recruiterId,
        @Param("jobId") Long jobId,
        @Param("status") ApplicationStatus status,
        @Param("minCgpa") Double minCgpa,
        @Param("graduationYear") Integer graduationYear,
        @Param("skill") String skill,
        Pageable pageable
    );
}
