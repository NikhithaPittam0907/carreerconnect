package com.careerconnect.dto;

import java.util.ArrayList;
import java.util.List;

public class EligibilityResultDto {
    private boolean eligible;
    private String summary;
    private List<EligibilityCheckItem> checks = new ArrayList<>();

    public static class EligibilityCheckItem {
        private String criterion;
        private boolean passed;
        private String required;
        private String actual;
        private String message;

        public EligibilityCheckItem() {}

        public EligibilityCheckItem(String criterion, boolean passed, String required, String actual, String message) {
            this.criterion = criterion;
            this.passed = passed;
            this.required = required;
            this.actual = actual;
            this.message = message;
        }

        public String getCriterion() { return criterion; }
        public void setCriterion(String criterion) { this.criterion = criterion; }
        public boolean isPassed() { return passed; }
        public void setPassed(boolean passed) { this.passed = passed; }
        public String getRequired() { return required; }
        public void setRequired(String required) { this.required = required; }
        public String getActual() { return actual; }
        public void setActual(String actual) { this.actual = actual; }
        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
    }

    public boolean isEligible() { return eligible; }
    public void setEligible(boolean eligible) { this.eligible = eligible; }
    public String getSummary() { return summary; }
    public void setSummary(String summary) { this.summary = summary; }
    public List<EligibilityCheckItem> getChecks() { return checks; }
    public void setChecks(List<EligibilityCheckItem> checks) { this.checks = checks; }
}
