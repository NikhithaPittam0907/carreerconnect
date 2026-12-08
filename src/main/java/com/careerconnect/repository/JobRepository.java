package com.careerconnect.repository;

import com.careerconnect.model.Job;
import com.careerconnect.model.JobStatus;
import com.careerconnect.model.JobType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface JobRepository extends JpaRepository<Job, Long> {

    List<Job> findByRecruiterIdOrderByCreatedAtDesc(Long recruiterId);
    Page<Job> findByRecruiterIdOrderByCreatedAtDesc(Long recruiterId, Pageable pageable);
    long countByStatus(JobStatus status);
    long countByRecruiterId(Long recruiterId);
    long countByRecruiterIdAndStatus(Long recruiterId, JobStatus status);

    @Query("""
        SELECT j FROM Job j
        WHERE (:status IS NULL OR j.status = :status)
          AND (:jobType IS NULL OR j.jobType = :jobType)
          AND (:location IS NULL OR LOWER(j.location) LIKE LOWER(CONCAT('%', :location, '%')))
          AND (:skill IS NULL OR LOWER(j.requiredSkills) LIKE LOWER(CONCAT('%', :skill, '%')))
          AND (:company IS NULL OR LOWER(j.company) LIKE LOWER(CONCAT('%', :company, '%')))
          AND (:keyword IS NULL OR LOWER(j.title) LIKE LOWER(CONCAT('%', :keyword, '%'))
               OR LOWER(j.company) LIKE LOWER(CONCAT('%', :keyword, '%'))
               OR LOWER(j.requiredSkills) LIKE LOWER(CONCAT('%', :keyword, '%'))
               OR LOWER(j.description) LIKE LOWER(CONCAT('%', :keyword, '%')))
        ORDER BY j.createdAt DESC
        """)
    Page<Job> searchJobs(
        @Param("status") JobStatus status,
        @Param("keyword") String keyword,
        @Param("company") String company,
        @Param("location") String location,
        @Param("jobType") JobType jobType,
        @Param("skill") String skill,
        Pageable pageable
    );
}
