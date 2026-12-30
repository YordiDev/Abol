package com.abol.fxml.organization;

import com.abol.common.BaseDashboardContext;
import com.abol.model.Account;
import com.abol.model.Application;
import com.abol.model.Internship;
import com.abol.model.Organization;
import com.abol.model.Student;
import com.abol.storage.AccountStorage;
import com.abol.storage.ApplicationStorage;
import com.abol.storage.InternshipStorage;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import javafx.scene.control.ScrollPane;
import javafx.scene.layout.VBox;

/**
 * Shared state for the organization dashboard: signed-in organization, cached data, and page area.
 */
public final class OrganizationDashboardContext extends BaseDashboardContext {

    Organization organization;
    List<Internship> internships = new ArrayList<>();
    List<Application> applications = new ArrayList<>();
    List<Student> students = new ArrayList<>();

    OrganizationDashboardContext(VBox pageContent, ScrollPane dashboardScroll) {
        super(pageContent, dashboardScroll);
    }

    boolean loadData() {
        try {
            String organizationEmail = organization.getEmail();
            internships = InternshipStorage.loadInternshipsByOrganization(organizationEmail);
            applications = ApplicationStorage.loadApplicationsByOrganization(organizationEmail);

            students = new ArrayList<>();
            for (Account account : AccountStorage.getAllAccounts()) {
                if (account instanceof Student student) {
                    students.add(student);
                }
            }
            return true;
        } catch (IOException exception) {
            showErrorPage("Dashboard Error", "Unable to load organization dashboard information.");
            return false;
        }
    }

    Student findStudent(String email) {
        if (email == null) {
            return null;
        }
        for (Student student : students) {
            if (student.getEmail().equalsIgnoreCase(email)) {
                return student;
            }
        }
        return null;
    }

    Internship findInternship(String internshipId) {
        try {
            return InternshipStorage.loadInternship(internshipId);
        } catch (IOException exception) {
            return null;
        }
    }

    void showErrorPage(String message) {
        showErrorPage("Error", message);
    }
}
