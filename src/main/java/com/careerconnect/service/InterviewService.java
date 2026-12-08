package com.careerconnect.service;

import com.careerconnect.dto.InterviewRequest;
import com.careerconnect.dto.InterviewResponse;
import com.careerconnect.exception.ForbiddenException;
import com.careerconnect.exception.ResourceNotFoundException;
import com.careerconnect.model.*;
import com.careerconnect.repository.ApplicationRepository;
import com.careerconnect.repository.InterviewRepository;
import com.careerconnect.util.DtoMapper;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class InterviewService {

    private final InterviewRepository interviewRepository;
    private final ApplicationRepository applicationRepository;
    private final NotificationService notificationService;
    private final EmailService emailService;

    public InterviewService(InterviewRepository interviewRepository,
                            ApplicationRepository applicationRepository,
                            NotificationService notificationService,
                            EmailService emailService) {
        this.interviewRepository = interviewRepository;
        this.applicationRepository = applicationRepository;
        this.notificationService = notificationService;
        this.emailService = emailService;
    }

    @Transactional
    public InterviewResponse scheduleInterview(Long recruiterId, InterviewRequest req) {
        Application app = applicationRepository.findById(req.getApplicationId())
            .orElseThrow(() -> new ResourceNotFoundException("Application not found."));

        Job job = app.getJob();
        if (!job.getRecruiter().getId().equals(recruiterId)) {
            throw new ForbiddenException("You can only schedule interviews for your own job postings.");
        }

        Interview interview = new Interview();
        interview.setApplication(app);
        interview.setInterviewDate(req.getInterviewDate());
        interview.setInterviewTime(req.getInterviewTime());
        interview.setInterviewType(req.getInterviewType());
        interview.setMeetingLinkOrLocation(req.getMeetingLinkOrLocation().trim());
        interview.setInstructions(req.getInstructions() != null ? req.getInstructions().trim() : null);
        interview.setStatus(InterviewStatus.SCHEDULED);
        interview.setReminderSent(false);
        interview = interviewRepository.save(interview);

        app.setStatus(ApplicationStatus.INTERVIEW_SCHEDULED);
        applicationRepository.save(app);

        User student = app.getStudent();
        notificationService.createNotification(
            student,
            "Interview Scheduled",
            String.format("Interview for %s at %s on %s at %s (%s). Link/Location: %s",
                job.getTitle(), job.getCompany(),
                interview.getInterviewDate(), interview.getInterviewTime(),
                interview.getInterviewType(), interview.getMeetingLinkOrLocation()),
            NotificationType.INTERVIEW,
            interview.getId()
        );
        emailService.sendInterviewInvitation(
            student.getEmail(),
            student.getName(),
            job.getTitle(),
            job.getCompany(),
            interview.getInterviewDate(),
            interview.getInterviewTime(),
            interview.getInterviewType(),
            interview.getMeetingLinkOrLocation(),
            interview.getInstructions()
        );

        return DtoMapper.toInterviewResponse(interview);
    }

    @Transactional
    public InterviewResponse updateInterview(Long interviewId, Long recruiterId, InterviewRequest req) {
        Interview interview = interviewRepository.findById(interviewId)
            .orElseThrow(() -> new ResourceNotFoundException("Interview not found."));

        Application app = interview.getApplication();
        Job job = app.getJob();
        if (!job.getRecruiter().getId().equals(recruiterId)) {
            throw new ForbiddenException("You can only update interviews for your own job postings.");
        }

        interview.setInterviewDate(req.getInterviewDate());
        interview.setInterviewTime(req.getInterviewTime());
        interview.setInterviewType(req.getInterviewType());
        interview.setMeetingLinkOrLocation(req.getMeetingLinkOrLocation().trim());
        interview.setInstructions(req.getInstructions() != null ? req.getInstructions().trim() : null);
        if (req.getStatus() != null) {
            interview.setStatus(req.getStatus());
        }
        interview = interviewRepository.save(interview);

        notificationService.createNotification(
            app.getStudent(),
            "Interview Updated",
            String.format("Your interview for %s at %s has been updated (%s) for %s at %s.",
                job.getTitle(), job.getCompany(),
                interview.getStatus(), interview.getInterviewDate(), interview.getInterviewTime()),
            NotificationType.INTERVIEW,
            interview.getId()
        );

        return DtoMapper.toInterviewResponse(interview);
    }

    @Transactional(readOnly = true)
    public List<InterviewResponse> getStudentInterviews(Long studentId) {
        return interviewRepository.findByApplicationStudentIdOrderByInterviewDateAscInterviewTimeAsc(studentId)
            .stream()
            .map(DtoMapper::toInterviewResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public List<InterviewResponse> getRecruiterInterviews(Long recruiterId) {
        return interviewRepository.findByApplicationJobRecruiterIdOrderByInterviewDateAscInterviewTimeAsc(recruiterId)
            .stream()
            .map(DtoMapper::toInterviewResponse)
            .toList();
    }

    @Scheduled(cron = "0 0 * * * *")
    @Transactional
    public void sendUpcomingInterviewReminders() {
        LocalDate today = LocalDate.now();
        LocalDate tomorrow = today.plusDays(1);
        List<Interview> upcoming = interviewRepository
            .findByStatusAndReminderSentFalseAndInterviewDateBetween(InterviewStatus.SCHEDULED, today, tomorrow);

        for (Interview interview : upcoming) {
            Application app = interview.getApplication();
            User student = app.getStudent();
            Job job = app.getJob();

            notificationService.createNotification(
                student,
                "Interview Reminder",
                String.format("Reminder: Interview for %s at %s on %s at %s.",
                    job.getTitle(), job.getCompany(), interview.getInterviewDate(), interview.getInterviewTime()),
                NotificationType.INTERVIEW,
                interview.getId()
            );
            emailService.sendInterviewReminder(
                student.getEmail(),
                student.getName(),
                job.getTitle(),
                job.getCompany(),
                interview.getInterviewDate(),
                interview.getInterviewTime(),
                interview.getInterviewType(),
                interview.getMeetingLinkOrLocation()
            );
            interview.setReminderSent(true);
        }
        interviewRepository.saveAll(upcoming);
    }
}
