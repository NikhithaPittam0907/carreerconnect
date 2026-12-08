package com.careerconnect.unit;

import com.careerconnect.dto.EligibilityResultDto;
import com.careerconnect.model.Job;
import com.careerconnect.model.StudentProfile;
import com.careerconnect.util.EligibilityCalculator;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EligibilityCalculatorTest {

    private final EligibilityCalculator calculator = new EligibilityCalculator();

    @Test
    void evaluate_whenAllCriteriaPass_returnsEligibleTrue() {
        Job job = new Job();
        job.setMinCgpa(7.5);
        job.setEligibleGraduationYear(2026);
        job.setRequiredDegree("B.Tech");
        job.setRequiredBranch("CSE, IT");
        job.setRequiredSkills("Java, Spring Boot, SQL");

        StudentProfile sp = new StudentProfile();
        sp.setCgpa(8.4);
        sp.setGraduationYear(2026);
        sp.setDegree("B.Tech");
        sp.setBranch("CSE");
        sp.setSkills("Java, Spring Boot, MySQL, Git");

        EligibilityResultDto result = calculator.evaluate(job, sp);

        assertTrue(result.isEligible());
        assertEquals(5, result.getChecks().size());
        assertTrue(result.getChecks().stream().allMatch(EligibilityResultDto.EligibilityCheckItem::isPassed));
    }

    @Test
    void evaluate_whenCgpaAndSkillsFail_returnsExactFailedReasons() {
        Job job = new Job();
        job.setMinCgpa(8.0);
        job.setRequiredSkills("Java, Docker");

        StudentProfile sp = new StudentProfile();
        sp.setCgpa(7.2);
        sp.setSkills("Java, HTML");

        EligibilityResultDto result = calculator.evaluate(job, sp);

        assertFalse(result.isEligible());
        assertTrue(result.getSummary().contains("7.2"));
        assertTrue(result.getSummary().contains("8.0"));
        assertTrue(result.getSummary().toLowerCase().contains("docker"));
    }
}
