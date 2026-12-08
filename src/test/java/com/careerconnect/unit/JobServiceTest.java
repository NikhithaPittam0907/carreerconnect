package com.careerconnect.unit;

import com.careerconnect.dto.JobRequest;
import com.careerconnect.dto.JobResponse;
import com.careerconnect.exception.ForbiddenException;
import com.careerconnect.model.*;
import com.careerconnect.repository.*;
import com.careerconnect.service.JobService;
import com.careerconnect.util.EligibilityCalculator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class JobServiceTest {

    @Mock private JobRepository jobRepository;
    @Mock private UserRepository userRepository;
    @Mock private RecruiterProfileRepository recruiterProfileRepository;
    @Mock private StudentProfileRepository studentProfileRepository;
    @Mock private ApplicationRepository applicationRepository;
    @Mock private EligibilityCalculator eligibilityCalculator;

    @InjectMocks private JobService jobService;

    @Test
    void createJob_recruiterSuccess_savesOpenJob() {
        User rec = new User();
        rec.setId(2L);
        rec.setName("Recruiter");
        rec.setRole(Role.RECRUITER);

        RecruiterProfile rp = new RecruiterProfile();
        rp.setCompanyName("Acme Labs");
        rp.setVerified(true);

        JobRequest req = new JobRequest();
        req.setTitle("Java Developer Intern");
        req.setJobType("INTERNSHIP");
        req.setDescription("Build REST APIs");
        req.setMinCgpa(7.0);

        when(userRepository.findById(2L)).thenReturn(Optional.of(rec));
        when(recruiterProfileRepository.findByUserId(2L)).thenReturn(Optional.of(rp));
        when(jobRepository.save(any(Job.class))).thenAnswer(inv -> {
            Job j = inv.getArgument(0);
            j.setId(55L);
            return j;
        });

        JobResponse res = jobService.createJob(2L, req);

        assertEquals(55L, res.getId());
        assertEquals("Acme Labs", res.getCompany());
        assertEquals(JobStatus.OPEN, res.getStatus());
        assertTrue(res.isRecruiterVerified());
    }

    @Test
    void updateJob_differentRecruiter_throwsForbidden() {
        User owner = new User();
        owner.setId(2L);
        Job job = new Job();
        job.setId(55L);
        job.setRecruiter(owner);

        JobRequest req = new JobRequest();
        req.setTitle("Updated");
        req.setJobType("FULL_TIME");
        req.setDescription("Updated desc");

        when(jobRepository.findById(55L)).thenReturn(Optional.of(job));

        assertThrows(ForbiddenException.class, () -> jobService.updateJob(55L, 99L, req));
        verify(jobRepository, never()).save(any());
    }

    @Test
    void updateJob_ownerRecruiter_updatesFields() {
        User owner = new User();
        owner.setId(2L);
        owner.setName("Owner");
        Job job = new Job();
        job.setId(55L);
        job.setRecruiter(owner);
        job.setTitle("Old");
        job.setJobType(JobType.INTERNSHIP);

        JobRequest req = new JobRequest();
        req.setTitle("Java Backend Intern");
        req.setCompany("Acme Labs");
        req.setJobType("INTERNSHIP");
        req.setDescription("Updated description");

        when(jobRepository.findById(55L)).thenReturn(Optional.of(job));
        when(recruiterProfileRepository.findByUserId(2L)).thenReturn(Optional.empty());
        when(jobRepository.save(any(Job.class))).thenAnswer(inv -> inv.getArgument(0));
        when(applicationRepository.countByJobId(55L)).thenReturn(3L);

        JobResponse res = jobService.updateJob(55L, 2L, req);

        assertEquals("Java Backend Intern", res.getTitle());
        assertEquals(3L, res.getApplicantCount());
    }
}
