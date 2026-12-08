package com.careerconnect.service;

import com.careerconnect.model.InterviewType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalTime;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final JavaMailSender mailSender;

    @Value("${app.mail.enabled:false}")
    private boolean mailEnabled;

    @Value("${app.mail.from:noreply@careerconnect.com}")
    private String fromAddress;

    public EmailService(@Autowired(required = false) JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    @Async
    public void sendRegistrationConfirmation(String toEmail, String name, String role) {
        String subject = "Welcome to CareerConnect!";
        String body = String.format(
            "Hello %s,\n\nWelcome to CareerConnect (%s account).\n" +
            "Your registration is complete. Log in at http://localhost:8080/login.html to get started.\n\n" +
            "Best regards,\nCareerConnect Team",
            name, role
        );
        sendEmail(toEmail, subject, body);
    }

    @Async
    public void sendApplicationConfirmation(String toEmail, String studentName, String jobTitle, String company) {
        String subject = "Application Submitted: " + jobTitle + " at " + company;
        String body = String.format(
            "Hello %s,\n\nYour application for %s at %s has been successfully submitted.\n" +
            "You can track live status updates in your CareerConnect dashboard.\n\n" +
            "Best regards,\nCareerConnect Team",
            studentName, jobTitle, company
        );
        sendEmail(toEmail, subject, body);
    }

    @Async
    public void sendShortlistedEmail(String toEmail, String studentName, String jobTitle, String company, String note) {
        String subject = "Good News! Shortlisted for " + jobTitle + " at " + company;
        String body = String.format(
            "Hello %s,\n\nCongratulations! You have been SHORTLISTED for %s at %s.\n%s\n" +
            "Watch your dashboard for upcoming interview scheduling details.\n\n" +
            "Best regards,\nCareerConnect Team",
            studentName, jobTitle, company, formatNote(note)
        );
        sendEmail(toEmail, subject, body);
    }

    @Async
    public void sendRejectionEmail(String toEmail, String studentName, String jobTitle, String company, String note) {
        String subject = "Application Update: " + jobTitle + " at " + company;
        String body = String.format(
            "Hello %s,\n\nThank you for applying for %s at %s. Unfortunately, your application was not selected to move forward at this stage.\n%s\n" +
            "Keep exploring other opportunities on CareerConnect!\n\n" +
            "Best regards,\nCareerConnect Team",
            studentName, jobTitle, company, formatNote(note)
        );
        sendEmail(toEmail, subject, body);
    }

    @Async
    public void sendSelectionEmail(String toEmail, String studentName, String jobTitle, String company, String note) {
        String subject = "Offer / Selection Update: " + jobTitle + " at " + company;
        String body = String.format(
            "Hello %s,\n\nCongratulations! You have been SELECTED for %s at %s!\n%s\n" +
            "Please check your CareerConnect dashboard for next steps.\n\n" +
            "Best regards,\nCareerConnect Team",
            studentName, jobTitle, company, formatNote(note)
        );
        sendEmail(toEmail, subject, body);
    }

    @Async
    public void sendInterviewInvitation(String toEmail, String studentName, String jobTitle, String company,
                                        LocalDate interviewDate, LocalTime interviewTime,
                                        InterviewType interviewType, String locationOrLink, String instructions) {
        String subject = "Interview Scheduled: " + jobTitle + " at " + company;
        String body = String.format(
            "Hello %s,\n\nAn interview has been scheduled for your application to %s at %s.\n\n" +
            "Date: %s\nTime: %s\nType: %s\nLocation / Link: %s\n%s\n" +
            "Best of luck!\nCareerConnect Team",
            studentName, jobTitle, company,
            interviewDate, interviewTime, interviewType, locationOrLink,
            instructions != null && !instructions.isBlank() ? "Instructions: " + instructions + "\n" : ""
        );
        sendEmail(toEmail, subject, body);
    }

    @Async
    public void sendInterviewReminder(String toEmail, String studentName, String jobTitle, String company,
                                      LocalDate interviewDate, LocalTime interviewTime,
                                      InterviewType interviewType, String locationOrLink) {
        String subject = "Reminder: Upcoming Interview for " + jobTitle + " at " + company;
        String body = String.format(
            "Hello %s,\n\nThis is a reminder for your upcoming interview for %s at %s.\n\n" +
            "Date: %s\nTime: %s\nType: %s\nLocation / Link: %s\n\n" +
            "Please join or arrive 10 minutes early.\nCareerConnect Team",
            studentName, jobTitle, company,
            interviewDate, interviewTime, interviewType, locationOrLink
        );
        sendEmail(toEmail, subject, body);
    }

    private String formatNote(String note) {
        return (note != null && !note.isBlank()) ? "Recruiter Note: " + note + "\n" : "";
    }

    protected void sendEmail(String to, String subject, String body) {
        if (!mailEnabled || mailSender == null) {
            log.info("[Email Disabled/Fallback] To: {} | Subject: {}", to, subject);
            return;
        }
        try {
            SimpleMailMessage msg = new SimpleMailMessage();
            msg.setFrom(fromAddress);
            msg.setTo(to);
            msg.setSubject(subject);
            msg.setText(body);
            mailSender.send(msg);
            log.info("Email sent successfully to {} | Subject: {}", to, subject);
        } catch (Exception ex) {
            log.warn("Failed to send email to {} (in-app notification preserved): {}", to, ex.getMessage());
        }
    }
}
