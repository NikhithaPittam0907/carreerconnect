package com.careerconnect.unit;

import com.careerconnect.dto.ApplicationResponse;
import com.careerconnect.dto.ApplyRequest;
import com.careerconnect.dto.EligibilityResultDto;
import com.careerconnect.dto.UpdateApplicationStatusRequest;
import com.careerconnect.exception.BadRequestException;
import com.careerconnect.exception.DuplicateResourceException;
import com.careerconnect.model.*;
import com.careerconnect.repository.*;
import com.careerconnect.service.ApplicationService;
import com.careerconnect.service.EmailService;
import com.careerconnect.service.NotificationService;
import com.careerconnect.util.EligibilityCalculator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ApplicationServiceTest {

    @Mock private ApplicationRepository applicationRepository;
    @Mock private JobRepository jobRepository;
    @Mock private UserRepository userRepository;
    @Mock private StudentProfileRepository studentProfileRepository;
    @Mock private RecruiterProfileRepository recruiterProfileRepository;
    @Mock private ResumeRepository resumeRepository;
    @Mock private InterviewRepository interviewRepository;
    @Mock private EligibilityCalculator eligibilityCalculator;
    @Mock private NotificationService notificationService;
    @Mock private EmailService emailService;

    @InjectMocks private ApplicationService applicationService;

    private User student() {
        User u = new User();
        u.setId(1L);
        u.setName("Student");
        u.setEmail("student@college.edu");
        u.setRole(Role.STUDENT);
        return u;
    }

    private Job openJob() {
        User rec = new User();
        rec.setId(2L);
        rec.setName("Recruiter");
        Job j = new Job();
        j.setId(10L);
        j.setRecruiter(rec);
        j.setTitle("Java Intern");
        j.setCompany("TechCorp");
        j.setJobType(JobType.INTERNSHIP);
        j.setStatus(JobStatus.OPEN);
        return j;
    }

    @Test
    void applyForJob_eligibleStudent_createsApplicationAndNotifiesBothSides() {
        User s = student();
        Job j = openJob();
        EligibilityResultDto okElig = new EligibilityResultDto();
        okElig.setEligible(true);
        okElig.setSummary("You meet all eligibility criteria.");

        when(userRepository.findById(1L)).thenReturn(Optional.of(s));
        when(jobRepository.findById(10L)).thenReturn(Optional.of(j));
        when(applicationRepository.existsByStudentIdAndJobId(1L, 10L)).thenReturn(false);
        when(studentProfileRepository.findByUserId(1L)).thenReturn(Optional.empty());
        when(eligibilityCalculator.evaluate(eq(j), any())).thenReturn(okElig);
        when(resumeRepository.findFirstByStudentIdAndActiveTrueOrderByUploadedAtDesc(1L)).thenReturn(Optional.empty());
        when(applicationRepository.save(any(Application.class))).thenAnswer(inv -> {
            Application a = inv.getArgument(0);
            a.setId(100L);
            return a;
        });
        when(interviewRepository.findByApplicationIdOrderByInterviewDateAscInterviewTimeAsc(100L)).thenReturn(Collections.emptyList());

        ApplicationResponse res = applicationService.applyForJob(10L, 1L, new ApplyRequest());

        assertEquals(ApplicationStatus.APPLIED, res.getStatus());
        verify(notificationService, times(2)).createNotification(any(), any(), any(), eq(NotificationType.APPLICATION), eq(100L));
        verify(emailService).sendApplicationConfirmation("student@college.edu", "Student", "Java Intern", "TechCorp");
    }

    @Test
    void applyForJob_duplicateApplication_throwsConflict() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(student()));
        when(jobRepository.findById(10L)).thenReturn(Optional.of(openJob()));
        when(applicationRepository.existsByStudentIdAndJobId(1L, 10L)).thenReturn(true);

        assertThrows(DuplicateResourceException.class,
            () -> applicationService.applyForJob(10L, 1L, new ApplyRequest()));
    }

    @Test
    void applyForJob_ineligible_throwsWithDetailedReason() {
        EligibilityResultDto badElig = new EligibilityResultDto();
        badElig.setEligible(false);
        badElig.setSummary("Not eligible: CGPA 6.0 is below the required minimum of 7.5");

        when(userRepository.findById(1L)).thenReturn(Optional.of(student()));
        when(jobRepository.findById(10L)).thenReturn(Optional.of(openJob()));
        when(applicationRepository.existsByStudentIdAndJobId(1L, 10L)).thenReturn(false);
        when(studentProfileRepository.findByUserId(1L)).thenReturn(Optional.empty());
        when(eligibilityCalculator.evaluate(any(), any())).thenReturn(badElig);

        BadRequestException ex = assertThrows(BadRequestException.class,
            () -> applicationService.applyForJob(10L, 1L, new ApplyRequest()));
        assertTrue(ex.getMessage().contains("CGPA 6.0"));
    }

    @Test
    void updateApplicationStatus_shortlisted_notifiesAndSendsEmail() {
        User s = student();
        Job j = openJob();
        Application app = new Application();
        app.setId(100L);
        app.setStudent(s);
        app.setJob(j);
        app.setStatus(ApplicationStatus.APPLIED);

        when(applicationRepository.findById(100L)).thenReturn(Optional.of(app));
        when(applicationRepository.save(any(Application.class))).thenAnswer(inv -> inv.getArgument(0));
        when(studentProfileRepository.findByUserId(1L)).thenReturn(Optional.empty());
        when(resumeRepository.findFirstByStudentIdAndActiveTrueOrderByUploadedAtDesc(1L)).thenReturn(Optional.empty());
        when(interviewRepository.findByApplicationIdOrderByInterviewDateAscInterviewTimeAsc(100L)).thenReturn(Collections.emptyList());

        UpdateApplicationStatusRequest req = new UpdateApplicationStatusRequest();
        req.setStatus("SHORTLISTED");
        req.setNote("Strong Java skills");

        ApplicationResponse res = applicationService.updateApplicationStatus(100L, 2L, req);

        assertEquals(ApplicationStatus.SHORTLISTED, res.getStatus());
        verify(notificationService).createNotification(eq(s), contains("SHORTLISTED"), any(), eq(NotificationType.STATUS_UPDATE), eq(100L));
        verify(emailService).sendShortlistedEmail("student@college.edu", "Student", "Java Intern", "TechCorp", "Strong Java skills");
    }
}
