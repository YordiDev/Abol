package com.abol.model;

import java.time.LocalDate;

public class Application {

    private String applicationId;
    private String internshipId;
    private String studentEmail;

    private String coverLetter;
    private String cvPath;

    private LocalDate applicationDate;
    private ApplicationStatus status;
    private String feedback;

    public Application(
            String applicationId,
            String internshipId,
            String studentEmail,
            String coverLetter,
            String cvPath,
            LocalDate applicationDate,
            ApplicationStatus status,
            String feedback) {

        this.applicationId = applicationId;
        this.internshipId = internshipId;
        this.studentEmail = studentEmail;
        this.coverLetter = coverLetter;
        this.cvPath = cvPath;
        this.applicationDate = applicationDate;
        this.status = status;
        this.feedback = feedback;
    }

    public String getApplicationId() {
        return applicationId;
    }

    public String getInternshipId() {
        return internshipId;
    }

    public String getStudentEmail() {
        return studentEmail;
    }

    public String getCoverLetter() {
        return coverLetter;
    }

    public String getCvPath() {
        return cvPath;
    }

    public LocalDate getApplicationDate() {
        return applicationDate;
    }

    public ApplicationStatus getStatus() {
        return status;
    }

    public String getFeedback() {
        return feedback;
    }

    public void setStatus(ApplicationStatus status) {
        this.status = status;
    }
}
