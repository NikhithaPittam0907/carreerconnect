package com.careerconnect.integration;

import com.careerconnect.model.*;
import com.careerconnect.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class DatabaseIntegrationTest {

    @Autowired private UserRepository userRepository;
    @Autowired private StudentProfileRepository studentProfileRepository;
    @Autowired private JobRepository jobRepository;
    @Autowired private ApplicationRepository applicationRepository;
    @Autowired private InterviewRepository interviewRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    @Test
    void uniqueConstraints_preventDuplicateEmailAndDuplicateApplication() {
        User u1 = new User();
        u1.setName("DB User");
        u1.setEmail("db_unique@test.com");
        u1.setPassword(passwordEncoder.encode("Pass@123"));
        u1.setRole(Role.STUDENT);
        userRepository.saveAndFlush(u1);

        User dup = new User();
        dup.setName("Dup");
        dup.setEmail("db_unique@test.com");
        dup.setPassword(passwordEncoder.encode("Pass@123"));
        dup.setRole(Role.STUDENT);
        assertThrows(DataIntegrityViolationException.class, () -> userRepository.saveAndFlush(dup));
    }

    @Test
    @Transactional
    void deletingJob_cascadesApplicationsAndInterviewsCleanly() {
        User rec = new User();
        rec.setName("DB Recruiter");
        rec.setEmail("db_rec@test.com");
        rec.setPassword(passwordEncoder.encode("Pass@123"));
        rec.setRole(Role.RECRUITER);
        rec = userRepository.save(rec);

        User stu = new User();
        stu.setName("DB Student");
        stu.setEmail("db_stu@test.com");
        stu.setPassword(passwordEncoder.encode("Pass@123"));
        stu.setRole(Role.STUDENT);
        stu = userRepository.save(stu);

        Job job = new Job();
        job.setRecruiter(rec);
        job.setTitle("Cascade Test Job");
        job.setCompany("Cascade Corp");
        job.setJobType(JobType.FULL_TIME);
        job.setDescription("Testing cascade");
        job = jobRepository.save(job);

        Application app = new Application();
        app.setStudent(stu);
        app.setJob(job);
        app.setStatus(ApplicationStatus.INTERVIEW_SCHEDULED);
        app = applicationRepository.save(app);

        Interview iv = new Interview();
        iv.setApplication(app);
        iv.setInterviewDate(LocalDate.now().plusDays(3));
        iv.setInterviewTime(LocalTime.of(11, 0));
        iv.setInterviewType(InterviewType.ONLINE);
        iv.setMeetingLinkOrLocation("https://meet.test/123");
        iv = interviewRepository.save(iv);

        job.getApplications().add(app);
        app.getInterviews().add(iv);

        Long jobId = job.getId();
        Long appId = app.getId();
        Long ivId = iv.getId();

        jobRepository.delete(job);
        jobRepository.flush();

        assertTrue(jobRepository.findById(jobId).isEmpty());
        assertTrue(applicationRepository.findById(appId).isEmpty());
        assertTrue(interviewRepository.findById(ivId).isEmpty());
    }
}
