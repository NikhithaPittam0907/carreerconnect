package com.careerconnect.util;

import com.careerconnect.dto.EligibilityResultDto;
import com.careerconnect.dto.EligibilityResultDto.EligibilityCheckItem;
import com.careerconnect.model.Job;
import com.careerconnect.model.StudentProfile;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

@Component
public class EligibilityCalculator {

    public EligibilityResultDto evaluate(Job job, StudentProfile profile) {
        EligibilityResultDto result = new EligibilityResultDto();
        List<EligibilityCheckItem> checks = new ArrayList<>();
        List<String> failedReasons = new ArrayList<>();

        // 1. Minimum CGPA
        if (job.getMinCgpa() != null) {
            Double actualCgpa = profile != null ? profile.getCgpa() : null;
            boolean passed = actualCgpa != null && actualCgpa >= job.getMinCgpa();
            String msg = passed
                ? "CGPA " + actualCgpa + " meets minimum requirement of " + job.getMinCgpa()
                : (actualCgpa == null
                    ? "CGPA not added to your profile (minimum required: " + job.getMinCgpa() + ")"
                    : "CGPA " + actualCgpa + " is below the required minimum of " + job.getMinCgpa());
            checks.add(new EligibilityCheckItem(
                "Minimum CGPA",
                passed,
                String.valueOf(job.getMinCgpa()),
                actualCgpa == null ? "Not set" : String.valueOf(actualCgpa),
                msg
            ));
            if (!passed) failedReasons.add(msg);
        }

        // 2. Graduation Year
        if (job.getEligibleGraduationYear() != null) {
            Integer actualYear = profile != null ? profile.getGraduationYear() : null;
            boolean passed = actualYear != null && actualYear.equals(job.getEligibleGraduationYear());
            String msg = passed
                ? "Graduation year " + actualYear + " matches"
                : (actualYear == null
                    ? "Graduation year not set in profile (required: " + job.getEligibleGraduationYear() + ")"
                    : "Graduation year " + actualYear + " does not match eligible batch " + job.getEligibleGraduationYear());
            checks.add(new EligibilityCheckItem(
                "Graduation Year",
                passed,
                String.valueOf(job.getEligibleGraduationYear()),
                actualYear == null ? "Not set" : String.valueOf(actualYear),
                msg
            ));
            if (!passed) failedReasons.add(msg);
        }

        // 3. Required Degree
        if (hasText(job.getRequiredDegree())) {
            String actualDegree = profile != null ? profile.getDegree() : null;
            boolean passed = matchesAnyToken(actualDegree, job.getRequiredDegree());
            String msg = passed
                ? "Degree matches (" + actualDegree + ")"
                : (hasText(actualDegree)
                    ? "Degree '" + actualDegree + "' does not match required '" + job.getRequiredDegree() + "'"
                    : "Degree not set in profile (required: " + job.getRequiredDegree() + ")");
            checks.add(new EligibilityCheckItem(
                "Required Degree",
                passed,
                job.getRequiredDegree(),
                hasText(actualDegree) ? actualDegree : "Not set",
                msg
            ));
            if (!passed) failedReasons.add(msg);
        }

        // 4. Required Branch
        if (hasText(job.getRequiredBranch())) {
            String actualBranch = profile != null ? profile.getBranch() : null;
            boolean passed = matchesAnyToken(actualBranch, job.getRequiredBranch());
            String msg = passed
                ? "Branch matches (" + actualBranch + ")"
                : (hasText(actualBranch)
                    ? "Branch '" + actualBranch + "' does not match required '" + job.getRequiredBranch() + "'"
                    : "Branch not set in profile (required: " + job.getRequiredBranch() + ")");
            checks.add(new EligibilityCheckItem(
                "Required Branch",
                passed,
                job.getRequiredBranch(),
                hasText(actualBranch) ? actualBranch : "Not set",
                msg
            ));
            if (!passed) failedReasons.add(msg);
        }

        // 5. Required Technical Skills
        if (hasText(job.getRequiredSkills())) {
            Set<String> requiredTokens = parseTokens(job.getRequiredSkills());
            Set<String> studentTokens = parseTokens(profile != null ? profile.getSkills() : null);

            List<String> missing = requiredTokens.stream()
                .filter(req -> studentTokens.stream().noneMatch(st -> st.equals(req) || st.contains(req) || req.contains(st)))
                .sorted()
                .toList();

            boolean passed = missing.isEmpty();
            String msg = passed
                ? "All required skills matched"
                : "Missing required skills: " + String.join(", ", missing);
            checks.add(new EligibilityCheckItem(
                "Technical Skills",
                passed,
                job.getRequiredSkills(),
                hasText(profile != null ? profile.getSkills() : null) ? profile.getSkills() : "Not set",
                msg
            ));
            if (!passed) failedReasons.add(msg);
        }

        result.setChecks(checks);
        result.setEligible(failedReasons.isEmpty());
        if (checks.isEmpty()) {
            result.setSummary("Open to all students (no specific eligibility restrictions).");
        } else if (failedReasons.isEmpty()) {
            result.setSummary("You meet all eligibility criteria for this role.");
        } else {
            result.setSummary("Not eligible: " + String.join("; ", failedReasons));
        }
        return result;
    }

    private boolean matchesAnyToken(String actual, String requiredCsv) {
        if (!hasText(actual)) return false;
        String normActual = normalize(actual);
        for (String token : requiredCsv.split("[,;/|]+")) {
            String normReq = normalize(token);
            if (!normReq.isEmpty() && (normActual.equals(normReq) || normActual.contains(normReq) || normReq.contains(normActual))) {
                return true;
            }
        }
        return false;
    }

    private Set<String> parseTokens(String csv) {
        if (!hasText(csv)) return Collections.emptySet();
        return Arrays.stream(csv.split("[,;/|]+"))
            .map(String::trim)
            .map(String::toLowerCase)
            .filter(s -> !s.isEmpty())
            .collect(Collectors.toSet());
    }

    private String normalize(String s) {
        return s == null ? "" : s.toLowerCase().replaceAll("[^a-z0-9]", "");
    }

    private boolean hasText(String s) {
        return s != null && !s.trim().isEmpty();
    }
}
