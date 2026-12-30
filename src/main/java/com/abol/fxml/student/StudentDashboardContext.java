package com.abol.fxml.student;

import com.abol.common.AlertUtils;
import com.abol.common.BaseDashboardContext;
import com.abol.common.TextUtils;
import com.abol.model.Student;
import com.abol.storage.StudentProfileStorage;

import java.io.IOException;
import java.util.Properties;
import java.util.function.Consumer;

import javafx.scene.control.Alert;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.VBox;

/**
 * Shared state for the student dashboard: signed-in student, loaded profile, and page area.
 */
public final class StudentDashboardContext extends BaseDashboardContext {

    Student currentStudent;
    Properties profileData = new Properties();
    Consumer<String> openMessagesHandler;
    Runnable notificationRefresher;

    StudentDashboardContext(VBox pageContent, ScrollPane dashboardScroll) {
        super(pageContent, dashboardScroll);
    }

    String currentStudentName() {
        if (currentStudent == null) {
            return "Student";
        }
        String fallback = (TextUtils.safe(currentStudent.getFirstName())
                + " " + TextUtils.safe(currentStudent.getLastName())).trim();
        String profileName = profileData == null
                ? fallback
                : profileData.getProperty("fullName", fallback);
        return TextUtils.safeOrFallback(profileName, TextUtils.safe(currentStudent.getEmail()));
    }

    void loadStudentProfile() {
        try {
            profileData = StudentProfileStorage.loadProfile(currentStudent.getEmail());
        } catch (IOException exception) {
            profileData = new Properties();
            AlertUtils.showMessage(
                    Alert.AlertType.WARNING,
                    "Profile Information",
                    "Some saved profile information could not be loaded."
            );
        }
    }
}
