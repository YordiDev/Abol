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
import java.util.logging.Level;
import java.util.logging.Logger;

public final class StudentMessagesController {

    private static final Logger LOGGER = Logger.getLogger(StudentMessagesController.class.getName());

    private StudentDashboardContext context;
    private StudentDashboardController dashboard;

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
        } catch (IOException exception) {
            LOGGER.log(Level.WARNING, "Failed to load contacts for student messaging", exception);
        }
        List<Contact> combined = new ArrayList<>(organizations.size() + peers.size());
        combined.addAll(organizations);
        combined.addAll(peers);
        return combined;
    }
}
