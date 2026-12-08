package com.careerconnect.unit;

import com.careerconnect.dto.InterviewRequest;
import com.careerconnect.dto.InterviewResponse;
import com.careerconnect.exception.ForbiddenException;
import com.careerconnect.model.*;
import com.careerconnect.repository.ApplicationRepository;
import com.careerconnect.repository.InterviewRepository;
import com.careerconnect.service.EmailService;
import com.careerconnect.service.InterviewService;
import com.careerconnect.service.NotificationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InterviewServiceTest {

    @Mock private InterviewRepository interviewRepository;
    @Mock private ApplicationRepository applicationRepository;
    @Mock private NotificationService notificationService;
    @Mock private EmailService emailService;

    @InjectMocks private InterviewService interviewService;

    @Test
    void scheduleInterview_ownerRecruiter_updatesApplicationAndNotifies() {
        User rec = new User();
        rec.setId(2L);
        User stu = new User();
        stu.setId(1L);
        stu.setName("Rohan");
        stu.setEmail("rohan@college.edu");

        Job job = new Job();
        job.setId(10L);
        job.setRecruiter(rec);
        job.setTitle("Java Intern");
        job.setCompany("TechCorp");

        Application app = new Application();
        app.setId(20L);
        app.setJob(job);
        app.setStudent(stu);
        app.setStatus(ApplicationStatus.SHORTLISTED);

        InterviewRequest req = new InterviewRequest();
        req.setApplicationId(20L);
        req.setInterviewDate(LocalDate.now().plusDays(2));
        req.setInterviewTime(LocalTime.of(10, 30));
        req.setInterviewType(InterviewType.ONLINE);
        req.setMeetingLinkOrLocation("https://meet.example.com/abc");
        req.setInstructions("Have your IDE ready");

        when(applicationRepository.findById(20L)).thenReturn(Optional.of(app));
        when(interviewRepository.save(any(Interview.class))).thenAnswer(inv -> {
            Interview i = inv.getArgument(0);
            i.setId(300L);
            return i;
        });

        InterviewResponse res = interviewService.scheduleInterview(2L, req);

        assertEquals(300L, res.getId());
        assertEquals(ApplicationStatus.INTERVIEW_SCHEDULED, app.getStatus());
        verify(notificationService).createNotification(eq(stu), eq("Interview Scheduled"), any(), eq(NotificationType.INTERVIEW), eq(300L));
        verify(emailService).sendInterviewInvitation(
            eq("rohan@college.edu"), eq("Rohan"), eq("Java Intern"), eq("TechCorp"),
            any(), any(), eq(InterviewType.ONLINE), eq("https://meet.example.com/abc"), eq("Have your IDE ready")
        );
    }

    @Test
    void scheduleInterview_otherRecruiter_throwsForbidden() {
        User rec = new User();
        rec.setId(2L);
        Job job = new Job();
        job.setRecruiter(rec);
        Application app = new Application();
        app.setId(20L);
        app.setJob(job);

        InterviewRequest req = new InterviewRequest();
        req.setApplicationId(20L);
        req.setInterviewDate(LocalDate.now().plusDays(1));
        req.setInterviewTime(LocalTime.NOON);
        req.setInterviewType(InterviewType.ONLINE);
        req.setMeetingLinkOrLocation("link");

        when(applicationRepository.findById(20L)).thenReturn(Optional.of(app));

        assertThrows(ForbiddenException.class, () -> interviewService.scheduleInterview(99L, req));
    }

    @Test
    void sendUpcomingInterviewReminders_marksReminderSent() {
        User stu = new User();
        stu.setId(1L);
        stu.setName("Rohan");
        Job job = new Job();
        job.setTitle("Java Intern");
        job.setCompany("TechCorp");
        Application app = new Application();
        app.setStudent(stu);
        app.setJob(job);

        Interview iv = new Interview();
        iv.setId(301L);
        iv.setApplication(app);
        iv.setInterviewDate(LocalDate.now().plusDays(1));
        iv.setInterviewTime(LocalTime.of(14, 0));
        iv.setInterviewType(InterviewType.ONLINE);
        iv.setMeetingLinkOrLocation("https://meet.example.com");
        iv.setStatus(InterviewStatus.SCHEDULED);
        iv.setReminderSent(false);

        when(interviewRepository.findByStatusAndReminderSentFalseAndInterviewDateBetween(any(), any(), any()))
            .thenReturn(List.of(iv));

        interviewService.sendUpcomingInterviewReminders();

        assertTrue(iv.isReminderSent());
        verify(emailService).sendInterviewReminder(
            isNull(), eq("Rohan"), eq("Java Intern"), eq("TechCorp"),
            any(), any(), eq(InterviewType.ONLINE), eq("https://meet.example.com")
        );
        verify(notificationService).createNotification(eq(stu), eq("Interview Reminder"), any(), eq(NotificationType.INTERVIEW), eq(301L));
    }
}
