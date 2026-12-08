package com.careerconnect.repository;

import com.careerconnect.model.Interview;
import com.careerconnect.model.InterviewStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface InterviewRepository extends JpaRepository<Interview, Long> {
    List<Interview> findByApplicationIdOrderByInterviewDateAscInterviewTimeAsc(Long applicationId);
    List<Interview> findByApplicationStudentIdOrderByInterviewDateAscInterviewTimeAsc(Long studentId);
    List<Interview> findByApplicationJobRecruiterIdOrderByInterviewDateAscInterviewTimeAsc(Long recruiterId);
    List<Interview> findByStatusAndReminderSentFalseAndInterviewDateBetween(
        InterviewStatus status, LocalDate startDate, LocalDate endDate
    );
    long countByApplicationStudentIdAndStatus(Long studentId, InterviewStatus status);
    long countByApplicationJobRecruiterIdAndStatus(Long recruiterId, InterviewStatus status);
}
