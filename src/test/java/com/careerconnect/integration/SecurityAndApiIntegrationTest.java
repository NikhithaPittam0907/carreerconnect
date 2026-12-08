package com.careerconnect.integration;

import com.careerconnect.model.Job;
import com.careerconnect.model.JobType;
import com.careerconnect.model.Role;
import com.careerconnect.model.User;
import com.careerconnect.repository.JobRepository;
import com.careerconnect.repository.UserRepository;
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
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SecurityAndApiIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private JobRepository jobRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    private MockHttpSession loginAs(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("email", email, "password", password))))
            .andExpect(status().isOk())
            .andReturn();
        return (MockHttpSession) result.getRequest().getSession(false);
    }

    @BeforeEach
    void setupUsers() throws Exception {
        SecurityContextHolder.clearContext();
        if (userRepository.findByEmailIgnoreCase("sec_student1@test.com").isEmpty()) {
            mockMvc.perform(post("/api/auth/register")
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(Map.of(
                        "name", "Sec Student One",
                        "email", "sec_student1@test.com",
                        "password", "Pass@123",
                        "role", "STUDENT",
                        "cgpa", 8.5,
                        "graduationYear", 2026,
                        "skills", "Java, Spring Boot"
                    ))))
                .andExpect(status().isCreated());
        }
        if (userRepository.findByEmailIgnoreCase("sec_student2@test.com").isEmpty()) {
            mockMvc.perform(post("/api/auth/register")
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(Map.of(
                        "name", "Sec Student Two",
                        "email", "sec_student2@test.com",
                        "password", "Pass@123",
                        "role", "STUDENT"
                    ))))
                .andExpect(status().isCreated());
        }
        if (userRepository.findByEmailIgnoreCase("sec_rec1@test.com").isEmpty()) {
            mockMvc.perform(post("/api/auth/register")
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(Map.of(
                        "name", "Recruiter One",
                        "email", "sec_rec1@test.com",
                        "password", "Pass@123",
                        "role", "RECRUITER",
                        "companyName", "Alpha Corp"
                    ))))
                .andExpect(status().isCreated());
        }
        if (userRepository.findByEmailIgnoreCase("sec_rec2@test.com").isEmpty()) {
            mockMvc.perform(post("/api/auth/register")
                    .with(csrf())
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(Map.of(
                        "name", "Recruiter Two",
                        "email", "sec_rec2@test.com",
                        "password", "Pass@123",
                        "role", "RECRUITER",
                        "companyName", "Beta Corp"
                    ))))
                .andExpect(status().isCreated());
        }
    }

    @Test
    void unauthorizedAccess_andInvalidPassword_areRejected() throws Exception {
        mockMvc.perform(get("/api/student/profile"))
            .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/admin/stats"))
            .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/auth/login")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "email", "sec_student1@test.com",
                    "password", "WrongPassword!"
                ))))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void roleIsolation_studentBlockedFromRecruiterAndAdmin_recruiterBlockedFromAdmin() throws Exception {
        MockHttpSession studentSession = loginAs("sec_student1@test.com", "Pass@123");
        MockHttpSession recSession = loginAs("sec_rec1@test.com", "Pass@123");

        // Student cannot access recruiter or admin APIs
        mockMvc.perform(post("/api/jobs")
                .session(studentSession)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "title", "Hack Job",
                    "jobType", "INTERNSHIP",
                    "description", "Should fail"
                ))))
            .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/recruiter/applications").session(studentSession))
            .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/admin/stats").session(studentSession))
            .andExpect(status().isForbidden());

        // Recruiter cannot access admin APIs
        mockMvc.perform(get("/api/admin/stats").session(recSession))
            .andExpect(status().isForbidden());
    }

    @Test
    void ownershipEnforcement_recruiterCannotModifyOtherJob_andStudentCannotViewOtherApplication() throws Exception {
        MockHttpSession rec1Session = loginAs("sec_rec1@test.com", "Pass@123");
        MockHttpSession rec2Session = loginAs("sec_rec2@test.com", "Pass@123");
        MockHttpSession stu1Session = loginAs("sec_student1@test.com", "Pass@123");
        MockHttpSession stu2Session = loginAs("sec_student2@test.com", "Pass@123");

        // Recruiter 1 creates a job
        MvcResult jobRes = mockMvc.perform(post("/api/jobs")
                .session(rec1Session)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "title", "Ownership Test Role",
                    "jobType", "INTERNSHIP",
                    "description", "Testing ownership isolation"
                ))))
            .andExpect(status().isCreated())
            .andReturn();

        long jobId = objectMapper.readTree(jobRes.getResponse().getContentAsString()).get("id").asLong();

        // Recruiter 2 cannot edit or delete Recruiter 1's job
        mockMvc.perform(put("/api/jobs/" + jobId)
                .session(rec2Session)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "title", "Hijacked",
                    "jobType", "INTERNSHIP",
                    "description", "Hijacked"
                ))))
            .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/jobs/" + jobId)
                .session(rec2Session)
                .with(csrf()))
            .andExpect(status().isForbidden());

        // Student 1 applies
        MvcResult appRes = mockMvc.perform(post("/api/jobs/" + jobId + "/apply")
                .session(stu1Session)
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
            .andExpect(status().isCreated())
            .andReturn();

        long appId = objectMapper.readTree(appRes.getResponse().getContentAsString()).get("id").asLong();

        // Student 2 cannot view Student 1's private application
        mockMvc.perform(get("/api/applications/" + appId).session(stu2Session))
            .andExpect(status().isForbidden());
    }

    @Test
    void invalidFileUpload_andLogout_workAsExpected() throws Exception {
        MockHttpSession stuSession = loginAs("sec_student1@test.com", "Pass@123");

        // Non-PDF file rejected
        MockMultipartFile badFile = new MockMultipartFile(
            "file", "malware.exe", "application/octet-stream", "not-a-pdf".getBytes()
        );
        mockMvc.perform(multipart("/api/resumes/upload")
                .file(badFile)
                .session(stuSession)
                .with(csrf()))
            .andExpect(status().isBadRequest());

        // Logout invalidates session
        mockMvc.perform(post("/api/auth/logout")
                .session(stuSession)
                .with(csrf()))
            .andExpect(status().isOk());

        mockMvc.perform(get("/api/auth/me").session(stuSession))
            .andExpect(status().isUnauthorized());
    }
}
