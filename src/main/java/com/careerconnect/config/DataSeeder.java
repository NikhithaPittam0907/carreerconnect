package com.careerconnect.config;

import com.careerconnect.model.*;
import com.careerconnect.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Configuration
public class DataSeeder {

    @Bean
    CommandLineRunner seedInitialData(
            UserRepository userRepository,
            StudentProfileRepository studentProfileRepository,
            RecruiterProfileRepository recruiterProfileRepository,
            JobRepository jobRepository,
            PasswordEncoder passwordEncoder,
            @Value("${app.admin.email:admin@careerconnect.com}") String adminEmail,
            @Value("${app.admin.password:Admin@123}") String adminPassword,
            @Value("${app.seed.demo:true}") boolean seedDemo) {

        return args -> {
            if (userRepository.findByEmailIgnoreCase(adminEmail).isEmpty()) {
                User admin = new User();
                admin.setName("System Administrator");
                admin.setEmail(adminEmail.toLowerCase());
                admin.setPassword(passwordEncoder.encode(adminPassword));
                admin.setRole(Role.ADMIN);
                admin.setActive(true);
                userRepository.save(admin);
            }

            if (seedDemo && userRepository.countByRole(Role.RECRUITER) == 0 && userRepository.countByRole(Role.STUDENT) == 0) {
                User recruiter = new User();
                recruiter.setName("Ananya Sharma");
                recruiter.setEmail("recruiter@techcorp.com");
                recruiter.setPassword(passwordEncoder.encode("Recruiter@123"));
                recruiter.setRole(Role.RECRUITER);
                recruiter.setPhone("9876543210");
                recruiter = userRepository.save(recruiter);

                RecruiterProfile rp = new RecruiterProfile();
                rp.setUser(recruiter);
                rp.setCompanyName("TechCorp India");
                rp.setCompanyWebsite("https://techcorp.example.com");
                rp.setIndustry("Software & Cloud");
                rp.setCompanySize("500-1000");
                rp.setLocation("Bengaluru");
                rp.setDesignation("Campus Hiring Lead");
                rp.setDescription("Building enterprise Java and cloud-native platforms for global teams.");
                rp.setVerified(true);
                rp.setVerifiedAt(LocalDateTime.now());
                recruiterProfileRepository.save(rp);

                User student = new User();
                student.setName("Rohan Verma");
                student.setEmail("student@college.edu");
                student.setPassword(passwordEncoder.encode("Student@123"));
                student.setRole(Role.STUDENT);
                student.setPhone("9123456780");
                student = userRepository.save(student);

                StudentProfile sp = new StudentProfile();
                sp.setUser(student);
                sp.setCollege("National Institute of Technology");
                sp.setDegree("B.Tech");
                sp.setBranch("CSE");
                sp.setGraduationYear(2026);
                sp.setCgpa(8.6);
                sp.setSkills("Java, Spring Boot, MySQL, HTML, CSS, JavaScript, Git");
                sp.setBio("Final-year B.Tech CSE student passionate about backend Java engineering.");
                sp.setProfileCompletion(85);
                studentProfileRepository.save(sp);

                Job j1 = new Job();
                j1.setRecruiter(recruiter);
                j1.setTitle("Java Backend Developer Intern");
                j1.setCompany("TechCorp India");
                j1.setLocation("Bengaluru (Hybrid)");
                j1.setJobType(JobType.INTERNSHIP);
                j1.setDescription("Work with our platform engineering team building REST microservices in Java 21, Spring Boot, and MySQL.");
                j1.setRequiredSkills("Java, Spring Boot, MySQL");
                j1.setMinCgpa(7.0);
                j1.setEligibleGraduationYear(2026);
                j1.setRequiredDegree("B.Tech");
                j1.setRequiredBranch("CSE, IT, ECE");
                j1.setSalaryOrStipend("INR 35,000 / month");
                j1.setOpenings(5);
                j1.setDeadline(LocalDate.now().plusDays(45));
                j1.setStatus(JobStatus.OPEN);
                jobRepository.save(j1);

                Job j2 = new Job();
                j2.setRecruiter(recruiter);
                j2.setTitle("Software Engineer - Fresher (2026)");
                j2.setCompany("TechCorp India");
                j2.setLocation("Hyderabad");
                j2.setJobType(JobType.FULL_TIME);
                j2.setDescription("Full-time graduate software engineering role across backend APIs, distributed systems, and automated QA.");
                j2.setRequiredSkills("Java, SQL, Data Structures");
                j2.setMinCgpa(7.5);
                j2.setEligibleGraduationYear(2026);
                j2.setRequiredDegree("B.Tech");
                j2.setRequiredBranch("CSE, IT");
                j2.setSalaryOrStipend("10 LPA");
                j2.setOpenings(3);
                j2.setDeadline(LocalDate.now().plusDays(60));
                j2.setStatus(JobStatus.OPEN);
                jobRepository.save(j2);
            }
        };
    }
}
