package com.abol.common;

import com.abol.model.Account;
import com.abol.model.MessageRequest;
import com.abol.model.Organization;
import com.abol.model.Review;
import com.abol.model.Student;
import com.abol.storage.AccountStorage;
import com.abol.storage.MessageRequestStorage;
import com.abol.storage.OrganizationProfileStorage;
import com.abol.storage.ReviewStorage;
import com.abol.storage.StudentProfileStorage;

import java.io.IOException;
import java.util.Collections;
import java.util.List;
import java.util.Properties;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;

public final class ProfileDialogHelper {

    private static final Logger LOGGER = Logger.getLogger(ProfileDialogHelper.class.getName());

    private ProfileDialogHelper() {
    }

    public static void showProfileByEmail(
            String targetEmail,
            String viewerEmail,
            String viewerName,
            String viewerRole,
            Consumer<String> openChatWith,
            Runnable onRequestChanged
    ) {
        String cleanEmail = TextUtils.safe(targetEmail);
        if (cleanEmail.isEmpty()) {
            return;
        }
        Account account = findAccount(cleanEmail);
        if (account instanceof Organization) {
            showOrganizationProfile(
                    cleanEmail,
                    viewerEmail,
                    viewerName,
                    viewerRole,
                    openChatWith,
                    onRequestChanged
            );
            return;
        }
        if (account instanceof Student) {
            showStudentProfile(
                    cleanEmail,
                    viewerEmail,
                    viewerName,
                    viewerRole,
                    Collections.emptyList(),
                    openChatWith,
                    onRequestChanged
            );
            return;
        }

        if (!loadOrgProfile(cleanEmail).isEmpty()) {
            showOrganizationProfile(cleanEmail, viewerEmail, viewerName, viewerRole, openChatWith, onRequestChanged);
        } else {
            showStudentProfile(cleanEmail, viewerEmail, viewerName, viewerRole, Collections.emptyList(), openChatWith, onRequestChanged);
        }
    }

    public static void showStudentProfile(
            String studentEmail,
            String viewerEmail,
            String viewerName,
            String viewerRole,
            Consumer<String> openChatWith,
            Runnable onRequestChanged
    ) {
        showStudentProfile(
                studentEmail,
                viewerEmail,
                viewerName,
                viewerRole,
                Collections.emptyList(),
                openChatWith,
                onRequestChanged
        );
    }

    public static void showStudentProfile(
            String studentEmail,
            String viewerEmail,
            String viewerName,
            String viewerRole,
            List<String> matchingSkills,
            Consumer<String> openChatWith,
            Runnable onRequestChanged
    ) {
        String cleanEmail = TextUtils.safe(studentEmail);
        if (cleanEmail.isEmpty()) {
            return;
        }
        Account account = findAccount(cleanEmail);
        Student student = account instanceof Student s ? s : null;
        Properties profile = loadStudentProfile(cleanEmail);

        String fallbackName = student == null
                ? ""
                : (TextUtils.safe(student.getFirstName()) + " " + TextUtils.safe(student.getLastName())).trim();
        String fullName = TextUtils.safeOrFallback(profile.getProperty("fullName", fallbackName), cleanEmail);
        String phone = TextUtils.safe(profile.getProperty("phoneNumber", ""));
        String headline = TextUtils.safe(profile.getProperty("headline", ""));
        String university = TextUtils.safeOrFallback(
                profile.getProperty("university", student == null ? "" : student.getUniversity()),
                "Not specified"
        );
        String fieldOfStudy = TextUtils.safeOrFallback(
                profile.getProperty("fieldOfStudy", student == null ? "" : student.getFieldOfStudy()),
                "Not specified"
        );
        String academicYear = TextUtils.safe(profile.getProperty("academicYear", ""));
        String graduationYear = TextUtils.safe(profile.getProperty("graduationYear", ""));
        String availability = TextUtils.safe(profile.getProperty("availabilityStatus", ""));
        String skills = TextUtils.safe(profile.getProperty("skills", ""));
        String biography = TextUtils.safe(profile.getProperty("biography", ""));
        String experience = TextUtils.safe(profile.getProperty("experience", ""));
        String languages = TextUtils.safe(profile.getProperty("languages", ""));
        String preferredLocation = TextUtils.safe(profile.getProperty("preferredLocation", ""));
        String preferredWorkMode = TextUtils.safe(profile.getProperty("preferredWorkMode", ""));
        String preferredCompensation = TextUtils.safe(profile.getProperty("preferredCompensation", ""));
        String preferredTimeCommitment = TextUtils.safe(profile.getProperty("preferredTimeCommitment", ""));
        String experienceLevel = TextUtils.safe(profile.getProperty("experienceLevel", ""));
        String portfolioUrl = TextUtils.safe(profile.getProperty("portfolioUrl", ""));
        String linkedInUrl = TextUtils.safe(profile.getProperty("linkedInUrl", ""));

        Dialog<Void> dialog = new Dialog<>();
        dialog.setResizable(true);
        dialog.setTitle("Student Profile & Contact");
        dialog.setHeaderText(fullName);
        AlertUtils.styleDialogPane(dialog.getDialogPane(), FontAwesomeSolid.USER);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);

        VBox content = new VBox(12);
        content.setPadding(new Insets(4, 14, 8, 2));
        content.setPrefWidth(480);
        content.setMinHeight(Region.USE_PREF_SIZE);

        content.getChildren().add(DashboardViews.detailLine("Email", cleanEmail));
        addIfPresent(content, "Phone", phone);
        addIfPresent(content, "Headline", headline);
        content.getChildren().add(DashboardViews.detailLine("University", university));
        content.getChildren().add(DashboardViews.detailLine(
                "Field & Year",
                academicYear.isEmpty() ? fieldOfStudy : fieldOfStudy + " (" + academicYear + ")"
        ));
        addIfPresent(content, "Graduation Year", graduationYear);
        addIfPresent(content, "Availability", availability);
        if (matchingSkills != null && !matchingSkills.isEmpty()) {
            content.getChildren().add(DashboardViews.detailLine(
                    "Matching Skills",
                    String.join(", ", matchingSkills)
            ));
        }
        addIfPresent(content, "All Skills", skills);
        addIfPresent(content, "About", biography);
        addIfPresent(content, "Experience", experience);
        addIfPresent(content, "Languages", languages);
        addIfPresent(content, "Experience Level", experienceLevel);
        addIfPresent(content, "Preferred Location", preferredLocation);
        addIfPresent(content, "Preferred Work Arrangement", preferredWorkMode);
        addIfPresent(content, "Preferred Compensation", preferredCompensation);
        addIfPresent(content, "Preferred Time Commitment", preferredTimeCommitment);
        addIfPresent(content, "Portfolio / GitHub", portfolioUrl);
        addIfPresent(content, "LinkedIn", linkedInUrl);

        addContactAction(
                dialog,
                content,
                viewerEmail,
                viewerName,
                viewerRole,
                cleanEmail,
                fullName,
                "STUDENT",
                "Message Student",
                openChatWith,
                onRequestChanged
        );

        try {
            List<Review> aboutStudent = ReviewStorage.loadReviewsAboutStudent(cleanEmail);
            content.getChildren().add(ReviewsPanelHelper.createReviewSliderSection(
                    aboutStudent,
                    true,
                    "Reviews & Ratings"
            ));
        } catch (IOException exception) {
            LOGGER.log(Level.WARNING, "Failed to load reviews for student " + cleanEmail, exception);
        }

        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scroll.setPrefViewportWidth(500);
        scroll.setPrefViewportHeight(AlertUtils.computeMaxViewportHeight(480));
        scroll.getStyleClass().add("request-scroll");

        dialog.getDialogPane().setContent(scroll);
        dialog.showAndWait();
    }

    public static void showOrganizationProfile(
            String orgEmail,
            String viewerEmail,
            String viewerName,
            String viewerRole,
            Consumer<String> openChatWith,
            Runnable onRequestChanged
    ) {
        String cleanEmail = TextUtils.safe(orgEmail);
        if (cleanEmail.isEmpty()) {
            return;
        }
        Account account = findAccount(cleanEmail);
        Organization org = account instanceof Organization o ? o : null;
        Properties profile = loadOrgProfile(cleanEmail);

        String orgName = TextUtils.safeOrFallback(
                profile.getProperty("organizationName", org == null ? "" : org.getOrganizationName()),
                cleanEmail
        );
        String headline = TextUtils.safe(profile.getProperty("headline", ""));
        String industry = TextUtils.safe(profile.getProperty("industry", ""));
        String size = TextUtils.safe(profile.getProperty("organizationSize", ""));
        String description = TextUtils.safe(profile.getProperty("description", ""));
        String first = TextUtils.safe(profile.getProperty("firstName", org == null ? "" : org.getFirstName()));
        String last = TextUtils.safe(profile.getProperty("lastName", org == null ? "" : org.getLastName()));
        String representative = (first + " " + last).trim();
        String phone = TextUtils.safe(profile.getProperty("phone", org == null ? "" : org.getPhone()));
        String address = TextUtils.safe(profile.getProperty("address", ""));
        String website = TextUtils.safe(profile.getProperty("website", org == null ? "" : org.getWebsite()));
        String linkedIn = TextUtils.safe(profile.getProperty("linkedIn", ""));
        String otherOnline = TextUtils.safe(profile.getProperty("otherOnline", ""));
        String areas = TextUtils.safe(profile.getProperty("internshipAreas", ""));
        String preferredFields = TextUtils.safe(profile.getProperty("preferredFields", ""));
        String workMode = TextUtils.safe(profile.getProperty("workMode", ""));
        String compensation = TextUtils.safe(profile.getProperty("compensation", ""));
        String benefits = TextUtils.safe(profile.getProperty("benefits", ""));

        Dialog<Void> dialog = new Dialog<>();
        dialog.setResizable(true);
        dialog.setTitle("Organization Profile & Contact");
        dialog.setHeaderText(orgName);
        AlertUtils.styleDialogPane(dialog.getDialogPane(), FontAwesomeSolid.BUILDING);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);

        VBox content = new VBox(12);
        content.setPadding(new Insets(4, 14, 8, 2));
        content.setPrefWidth(480);
        content.setMinHeight(Region.USE_PREF_SIZE);

        content.getChildren().add(DashboardViews.detailLine("Email", cleanEmail));
        addIfPresent(content, "Headline", headline);
        addIfPresent(content, "Industry", industry);
        addIfPresent(content, "Organization Size", size);
        addIfPresent(content, "About Organization", description);
        addIfPresent(content, "Contact Person", representative);
        addIfPresent(content, "Phone", phone);
        addIfPresent(content, "Office Address", address);
        addIfPresent(content, "Website", website);
        addIfPresent(content, "LinkedIn", linkedIn);
        addIfPresent(content, "Other Online Link", otherOnline);
        addIfPresent(content, "Internship Areas", areas);
        addIfPresent(content, "Preferred Fields", preferredFields);
        addIfPresent(content, "Work Mode", workMode);
        addIfPresent(content, "Compensation", compensation);
        addIfPresent(content, "Benefits", benefits);

        addContactAction(
                dialog,
                content,
                viewerEmail,
                viewerName,
                viewerRole,
                cleanEmail,
                orgName,
                "ORGANIZATION",
                "Message Organization",
                openChatWith,
                onRequestChanged
        );

        try {
            List<Review> aboutOrg = ReviewStorage.loadReviewsAboutOrganization(cleanEmail);
            content.getChildren().add(ReviewsPanelHelper.createReviewSliderSection(
                    aboutOrg,
                    false,
                    "Reviews & Ratings"
            ));
        } catch (IOException exception) {
            LOGGER.log(Level.WARNING, "Failed to load reviews for organization " + cleanEmail, exception);
        }

        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scroll.setPrefViewportWidth(500);
        scroll.setPrefViewportHeight(AlertUtils.computeMaxViewportHeight(480));
        scroll.getStyleClass().add("request-scroll");

        dialog.getDialogPane().setContent(scroll);
        dialog.showAndWait();
    }

    private static void addContactAction(
            Dialog<Void> dialog,
            VBox content,
            String viewerEmail,
            String viewerName,
            String viewerRole,
            String targetEmail,
            String targetName,
            String targetRole,
            String acceptedLabel,
            Consumer<String> openChatWith,
            Runnable onRequestChanged
    ) {
        String cleanViewer = TextUtils.safe(viewerEmail);
        if (openChatWith == null || cleanViewer.isEmpty() || cleanViewer.equalsIgnoreCase(targetEmail)) {
            return;
        }
        MessageRequest existing = MessageRequestStorage.findBetween(cleanViewer, targetEmail);
        if ("STUDENT".equalsIgnoreCase(viewerRole)) {
            boolean canRespondOrChat = existing != null
                    && (existing.isAccepted()
                    || (existing.isPending() && existing.isIncomingFor(cleanViewer)));
            if (!canRespondOrChat) {
                return;
            }
        }
        Button actionBtn = new Button();
        MessageRequestHelper.configureActionButton(actionBtn, cleanViewer, targetEmail, acceptedLabel);
        actionBtn.setOnAction(event -> MessageRequestHelper.handleContactAction(
                cleanViewer,
                viewerName,
                viewerRole,
                targetEmail,
                targetName,
                targetRole,
                email -> {
                    dialog.close();
                    openChatWith.accept(email);
                },
                () -> {
                    MessageRequestHelper.configureActionButton(actionBtn, cleanViewer, targetEmail, acceptedLabel);
                    if (onRequestChanged != null) {
                        onRequestChanged.run();
                    }
                }
        ));
        HBox actions = new HBox(actionBtn);
        actions.setAlignment(Pos.CENTER_RIGHT);
        content.getChildren().add(actions);
    }

    private static void addIfPresent(VBox container, String label, String value) {
        if (!TextUtils.safe(value).isEmpty()) {
            container.getChildren().add(DashboardViews.detailLine(label, value));
        }
    }

    private static Account findAccount(String email) {
        try {
            for (Account account : AccountStorage.getAllAccounts()) {
                if (account.getEmail().equalsIgnoreCase(email)) {
                    return account;
                }
            }
        } catch (IOException exception) {
            LOGGER.log(Level.WARNING, "Failed to look up account for " + email, exception);
        }
        return null;
    }

    private static Properties loadStudentProfile(String email) {
        try {
            return StudentProfileStorage.loadProfile(email);
        } catch (IOException exception) {
            LOGGER.log(Level.WARNING, "Failed to load student profile for " + email, exception);
            return new Properties();
        }
    }

    private static Properties loadOrgProfile(String email) {
        try {
            return OrganizationProfileStorage.loadProfile(email);
        } catch (IOException exception) {
            LOGGER.log(Level.WARNING, "Failed to load organization profile for " + email, exception);
            return new Properties();
        }
    }
}
