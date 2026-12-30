package com.abol.fxml.student;

import com.abol.common.MessagingPanelHelper;
import com.abol.common.MessagingPanelHelper.Contact;
import com.abol.common.TextUtils;
import com.abol.model.Account;
import com.abol.model.Organization;
import com.abol.model.Student;
import com.abol.storage.AccountStorage;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Student Messages page backed by the shared split-pane MessagingPanelHelper.
 * Allows students to message both organizations and fellow student peers.
 */
public final class StudentMessagesController {

    private StudentDashboardContext context;
    private StudentDashboardController dashboard;

    /**
     * Public no-arg constructor for Scene Builder and FXMLLoader.
     */
    public StudentMessagesController() {
    }

    StudentMessagesController(StudentDashboardContext context) {
        this(context, null);
    }

    StudentMessagesController(
            StudentDashboardContext context,
            StudentDashboardController dashboard
    ) {
        this.context = context;
        this.dashboard = dashboard;
    }

    void show() {
        show(null);
    }

    void show(String initialPartnerEmail) {
        if (context == null || context.currentStudent == null) {
            return;
        }
        String studentEmail = TextUtils.safe(context.currentStudent.getEmail());
        String fallbackName = (TextUtils.safe(context.currentStudent.getFirstName())
                + " " + TextUtils.safe(context.currentStudent.getLastName())).trim();
        String studentName = TextUtils.safeOrFallback(
                context.profileData.getProperty("fullName", fallbackName),
                studentEmail
        );

        MessagingPanelHelper.render(
                context,
                "Messages",
                "Chat with accepted organizations and fellow students.",
                studentEmail,
                studentName,
                "STUDENT",
                loadContacts(studentEmail),
                initialPartnerEmail,
                dashboard == null ? null : dashboard::refreshNotificationBadge
        );
    }

    private List<Contact> loadContacts(String currentStudentEmail) {
        List<Contact> organizations = new ArrayList<>();
        List<Contact> peers = new ArrayList<>();
        try {
            for (Account account : AccountStorage.getAllAccounts()) {
                if (account instanceof Organization org) {
                    organizations.add(new Contact(
                            org.getEmail(),
                            org.getOrganizationName(),
                            "Organization",
                            "ORGANIZATION"
                    ));
                } else if (account instanceof Student student
                        && !student.getEmail().equalsIgnoreCase(currentStudentEmail)) {
                    String fullName = (TextUtils.safe(student.getFirstName())
                            + " " + TextUtils.safe(student.getLastName())).trim();
                    String field = TextUtils.safe(student.getFieldOfStudy());
                    peers.add(new Contact(
                            student.getEmail(),
                            TextUtils.safeOrFallback(fullName, student.getEmail()),
                            field.isEmpty() ? "Student Peer" : "Student · " + field,
                            "STUDENT"
                    ));
                }
            }
        } catch (IOException ignored) {
            // Leave directory empty if accounts cannot be loaded.
        }
        List<Contact> combined = new ArrayList<>(organizations.size() + peers.size());
        combined.addAll(organizations);
        combined.addAll(peers);
        return combined;
    }
}
