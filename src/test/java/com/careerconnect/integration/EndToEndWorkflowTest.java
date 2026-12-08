package com.careerconnect.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Executes the complete 20-step End-to-End real-world workflow from Stage 6.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class EndToEndWorkflowTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;

    @BeforeEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    private MockHttpSession login(String email, String password) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/auth/login")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("email", email, "password", password))))
            .andExpect(status().isOk())
            .andReturn();
        return (MockHttpSession) res.getRequest().getSession(false);
    }

    @Test
    void full20StepCampusRecruitmentWorkflow() throws Exception {
        // 1. Register a recruiter
        mockMvc.perform(post("/api/auth/register")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "name", "E2E Recruiter",
                    "email", "e2e_recruiter@tech.com",
                    "password", "Pass@123",
                    "role", "RECRUITER",
                    "companyName", "CloudScale Systems"
                ))))
            .andExpect(status().isCreated());

        // 2. Register a student
        mockMvc.perform(post("/api/auth/register")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "name", "E2E Student",
                    "email", "e2e_student@college.edu",
                    "password", "Pass@123",
                    "role", "STUDENT",
                    "college", "VIT",
                    "degree", "B.Tech",
                    "branch", "CSE",
                    "graduationYear", 2026,
                    "cgpa", 8.8,
                    "skills", "Java, Spring Boot, MySQL"
                ))))
            .andExpect(status().isCreated());

        // 3. Log in as recruiter
        MockHttpSession recSession = login("e2e_recruiter@tech.com", "Pass@123");

        // 4. Publish a Java Developer Internship (plus a second job for rejection branch test)
        MvcResult jobResult = mockMvc.perform(post("/api/jobs")
                .session(recSession)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.ofEntries(
                    Map.entry("title", "Java Developer Internship"),
                    Map.entry("company", "CloudScale Systems"),
                    Map.entry("location", "Bengaluru"),
                    Map.entry("jobType", "INTERNSHIP"),
                    Map.entry("requiredSkills", "Java, Spring Boot"),
                    Map.entry("minCgpa", 7.5),
                    Map.entry("eligibleGraduationYear", 2026),
                    Map.entry("requiredDegree", "B.Tech"),
                    Map.entry("requiredBranch", "CSE, IT"),
                    Map.entry("salaryOrStipend", "30000/month"),
                    Map.entry("openings", 2),
                    Map.entry("description", "Develop Java 21 Spring Boot REST APIs.")
                ))))
            .andExpect(status().isCreated())
            .andReturn();
        long internshipId = objectMapper.readTree(jobResult.getResponse().getContentAsString()).get("id").asLong();

        MvcResult job2Result = mockMvc.perform(post("/api/jobs")
                .session(recSession)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "title", "QA Automation Intern",
                    "company", "CloudScale Systems",
                    "location", "Remote",
                    "jobType", "INTERNSHIP",
                    "description", "Testing workflow."
                ))))
            .andExpect(status().isCreated())
            .andReturn();
        long job2Id = objectMapper.readTree(job2Result.getResponse().getContentAsString()).get("id").asLong();

        // 5. Log in as student
        MockHttpSession stuSession = login("e2e_student@college.edu", "Pass@123");

        // 6. Search for the internship
        MvcResult searchRes = mockMvc.perform(get("/api/jobs")
                .session(stuSession)
                .param("keyword", "Java Developer Internship"))
            .andExpect(status().isOk())
            .andReturn();
        JsonNode searchContent = objectMapper.readTree(searchRes.getResponse().getContentAsString()).get("content");
        assertTrue(searchContent.size() >= 1);
        assertEquals("Java Developer Internship", searchContent.get(0).get("title").asText());

        // 7. Check eligibility
        mockMvc.perform(get("/api/jobs/" + internshipId + "/eligibility").session(stuSession))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.eligible").value(true));

        // 8. Upload a PDF resume
        byte[] pdfBytes = "%PDF-1.4\n1 0 obj\n<< /Type /Catalog >>\nendobj\n%%EOF".getBytes(StandardCharsets.UTF_8);
        MockMultipartFile pdfFile = new MockMultipartFile("file", "e2e_resume.pdf", "application/pdf", pdfBytes);
        MvcResult resumeRes = mockMvc.perform(multipart("/api/resumes/upload")
                .file(pdfFile)
                .session(stuSession)
                .with(csrf()))
            .andExpect(status().isCreated())
            .andReturn();
        long resumeId = objectMapper.readTree(resumeRes.getResponse().getContentAsString()).get("id").asLong();

        // 9. Apply for the internship (and verify duplicate application is blocked)
        MvcResult applyRes = mockMvc.perform(post("/api/jobs/" + internshipId + "/apply")
                .session(stuSession)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("coverLetter", "Excited to join CloudScale!"))))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status").value("APPLIED"))
            .andReturn();
        long appId = objectMapper.readTree(applyRes.getResponse().getContentAsString()).get("id").asLong();

        // Duplicate apply blocked
        mockMvc.perform(post("/api/jobs/" + internshipId + "/apply")
                .session(stuSession)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
            .andExpect(status().isConflict());

        // Also apply to job2 for rejection test
        MvcResult app2Res = mockMvc.perform(post("/api/jobs/" + job2Id + "/apply")
                .session(stuSession)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
            .andExpect(status().isCreated())
            .andReturn();
        long app2Id = objectMapper.readTree(app2Res.getResponse().getContentAsString()).get("id").asLong();

        // 10-12. Recruiter sees application, reviews student details, and downloads resume
        mockMvc.perform(get("/api/recruiter/applications")
                .session(recSession)
                .param("jobId", String.valueOf(internshipId)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.content[0].student.email").value("e2e_student@college.edu"));

        mockMvc.perform(get("/api/resumes/" + resumeId + "/download").session(recSession))
            .andExpect(status().isOk())
            .andExpect(content().contentType(MediaType.APPLICATION_PDF));

        // 13. Shortlist the applicant
        mockMvc.perform(put("/api/applications/" + appId + "/status")
                .session(recSession)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("status", "SHORTLISTED", "note", "Great Java profile"))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("SHORTLISTED"));

        // 14. Schedule an interview
        mockMvc.perform(post("/api/interviews")
                .session(recSession)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "applicationId", appId,
                    "interviewDate", LocalDate.now().plusDays(3).toString(),
                    "interviewTime", "11:00:00",
                    "interviewType", "ONLINE",
                    "meetingLinkOrLocation", "https://meet.google.com/e2e-interview",
                    "instructions", "Be ready for Spring Boot live coding."
                ))))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.interviewType").value("ONLINE"));

        // 15-18. Student checks notifications, application status, and interview details
        MvcResult notesRes = mockMvc.perform(get("/api/notifications").session(stuSession))
            .andExpect(status().isOk())
            .andReturn();
        assertTrue(objectMapper.readTree(notesRes.getResponse().getContentAsString()).size() >= 3);

        mockMvc.perform(get("/api/applications/" + appId).session(stuSession))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("INTERVIEW_SCHEDULED"));

        mockMvc.perform(get("/api/interviews/mine").session(stuSession))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].meetingLinkOrLocation").value("https://meet.google.com/e2e-interview"));

        // 19. Final selection (internship) and rejection (job2)
        mockMvc.perform(put("/api/applications/" + appId + "/status")
                .session(recSession)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("status", "SELECTED", "note", "Welcome aboard!"))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("SELECTED"));

        mockMvc.perform(put("/api/applications/" + app2Id + "/status")
                .session(recSession)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("status", "REJECTED", "note", "Position filled"))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("REJECTED"));

        // 20. Log in as administrator and verify platform statistics
        MockHttpSession adminSession = login("admin@careerconnect.com", "Admin@123");
        MvcResult adminStatsRes = mockMvc.perform(get("/api/admin/stats").session(adminSession))
            .andExpect(status().isOk())
            .andReturn();
        JsonNode stats = objectMapper.readTree(adminStatsRes.getResponse().getContentAsString());
        assertTrue(stats.get("totalStudents").asLong() >= 1);
        assertTrue(stats.get("totalRecruiters").asLong() >= 1);
        assertTrue(stats.get("totalJobs").asLong() >= 2);
        assertTrue(stats.get("totalApplications").asLong() >= 2);
        assertTrue(stats.get("totalInterviews").asLong() >= 1);
    }
}
