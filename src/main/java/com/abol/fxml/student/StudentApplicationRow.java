package com.abol.fxml.student;

// Row model for the applications table.
public class StudentApplicationRow {

    private final String internship;
    private final String organization;
    private final String organizationEmail;
    private final String dateApplied;
    private final String status;

    public StudentApplicationRow(
            String internship,
            String organization,
            String dateApplied,
            String status) {
        this(internship, organization, "", dateApplied, status);
    }

    public StudentApplicationRow(
            String internship,
            String organization,
            String organizationEmail,
            String dateApplied,
            String status) {

        this.internship = internship;
        this.organization = organization;
        this.organizationEmail = organizationEmail == null ? "" : organizationEmail;
        this.dateApplied = dateApplied;
        this.status = status;
    }

    public String getInternship() {
        return internship;
    }

    public String getOrganization() {
        return organization;
    }

    public String getOrganizationEmail() {
        return organizationEmail;
    }

    public String getDateApplied() {
        return dateApplied;
    }

    public String getStatus() {
        return status;
    }
}

