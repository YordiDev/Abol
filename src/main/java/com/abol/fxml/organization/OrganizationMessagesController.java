package com.abol.fxml.organization;

import com.abol.common.MessagingPanelHelper;
import com.abol.common.MessagingPanelHelper.Contact;
import com.abol.common.TextUtils;
import com.abol.model.Account;
import com.abol.model.Student;
import com.abol.storage.AccountStorage;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class OrganizationMessagesController {

    private static final Logger LOGGER = Logger.getLogger(OrganizationMessagesController.class.getName());

    private OrganizationDashboardContext context;
    private OrganizationDashboardController dashboard;

    OrganizationMessagesController(
            OrganizationDashboardContext context,
            OrganizationDashboardController dashboard
    ) {
        this.context = context;
        this.dashboard = dashboard;
    }

    void show() {
        show(null);
    }

    void show(String initialStudentEmail) {
        if (context == null || context.organization == null) {
            return;
        }
        String orgEmail = TextUtils.safe(context.organization.getEmail());
        String orgName = TextUtils.safeOrFallback(
                context.organization.getOrganizationName(),
                orgEmail
        );

        MessagingPanelHelper.render(
                context,
                "Messages",
                "Chat with students whose message requests have been accepted.",
                orgEmail,
                orgName,
                "ORGANIZATION",
                loadStudentContacts(),
                initialStudentEmail,
                dashboard == null ? null : dashboard::refreshNotificationBadge
        );
    }

    private List<Contact> loadStudentContacts() {
        List<Contact> contacts = new ArrayList<>();
        List<Student> source = context.students;
        if (source == null || source.isEmpty()) {
            source = new ArrayList<>();
            try {
                for (Account account : AccountStorage.getAllAccounts()) {
                    if (account instanceof Student student) {
                        source.add(student);
                    }
                }
            } catch (IOException exception) {
                LOGGER.log(Level.WARNING, "Failed to load student contacts for messaging", exception);
                return contacts;
            }
        }
        for (Student student : source) {
            String fullName = (TextUtils.safe(student.getFirstName())
                    + " " + TextUtils.safe(student.getLastName())).trim();
            String field = TextUtils.safe(student.getFieldOfStudy());
            contacts.add(new Contact(
                    student.getEmail(),
                    TextUtils.safeOrFallback(fullName, student.getEmail()),
                    field.isEmpty() ? "Student" : field,
                    "STUDENT"
            ));
        }
        return contacts;
    }
}
