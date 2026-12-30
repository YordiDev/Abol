package com.abol.fxml.student;

import com.abol.common.AppFonts;
import com.abol.common.BaseDashboardController;
import com.abol.common.TextUtils;
import com.abol.model.Student;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

/**
 * Main shell controller for the Student Dashboard.
 * Inherits shared header, sidebar active state, notifications, and logout behavior.
 */
public class StudentDashboardController extends BaseDashboardController {

    private static final String DEFAULT_INITIALS = "ST";
    private static final String ROLE_LABEL = "Student Account";

    @FXML private Button dashboardButton;
    @FXML private Button browseButton;
    @FXML private Button savedButton;
    @FXML private Button applicationsButton;
    @FXML private Button communityButton;
    @FXML private Button messagesButton;
    @FXML private Button reviewsButton;
    @FXML private Button profileButton;
    @FXML private Button logoutButton;

    @FXML private VBox pageContent;
    @FXML private ScrollPane dashboardScroll;

    private StudentDashboardContext context;
    private StudentOverviewController overview;
    private StudentBrowseInternshipsController browseInternships;
    private StudentSavedInternshipsController savedInternships;
    private StudentApplicationsController applications;
    private StudentCommunityController community;
    private StudentMessagesController messages;
    private StudentReviewsController reviews;
    private StudentProfileController profile;

    @FXML
    private void initialize() {
        AppFonts.loadFonts();
        applySidebarFonts(
                dashboardButton,
                browseButton,
                savedButton,
                applicationsButton,
                communityButton,
                messagesButton,
                reviewsButton,
                profileButton,
                logoutButton
        );

        context = new StudentDashboardContext(pageContent, dashboardScroll);
        context.openMessagesHandler = this::openMessagesWith;
        context.notificationRefresher = this::refreshNotificationBadge;
        applications = new StudentApplicationsController(context);
        overview = new StudentOverviewController(context, this, applications);
        browseInternships = new StudentBrowseInternshipsController(context);
        savedInternships = new StudentSavedInternshipsController(context);
        community = new StudentCommunityController(context, this);
        messages = new StudentMessagesController(context, this);
        reviews = new StudentReviewsController(context, this);
        profile = new StudentProfileController(context, this);
    }

    @Override
    protected Button[] getNavigationButtons() {
        return new Button[]{
                dashboardButton,
                browseButton,
                savedButton,
                applicationsButton,
                communityButton,
                messagesButton,
                reviewsButton,
                profileButton
        };
    }

    @Override
    protected Runnable getProfileAction() {
        return this::showProfile;
    }

    @Override
    protected String getCurrentUserEmail() {
        return context != null && context.currentStudent != null
                ? TextUtils.safe(context.currentStudent.getEmail())
                : "";
    }

    public void setApplication(Stage stage, Student student) {
        this.primaryStage = stage;
        this.context.currentStudent = student;

        if (context.currentStudent == null) {
            context.showErrorPage(
                    "Student information could not be loaded.",
                    "Please log in again."
            );
            return;
        }

        context.loadStudentProfile();
        updateHeader();
        showDashboard();
    }

    void updateHeader() {
        if (context == null || context.currentStudent == null) {
            return;
        }

        String fallbackName = (TextUtils.safe(context.currentStudent.getFirstName())
                + " " + TextUtils.safe(context.currentStudent.getLastName())).trim();
        String fullName = TextUtils.safeOrFallback(
                context.profileData.getProperty("fullName", fallbackName),
                "Student"
        );
        updateSharedHeader(fullName, ROLE_LABEL, DEFAULT_INITIALS);
    }

    @FXML
    private void showDashboard() {
        if (pageContent == null || overview == null) {
            return;
        }
        setActiveButton(dashboardButton);
        refreshNotificationBadge();
        overview.show();
    }

    @FXML
    void showBrowseInternships() {
        if (browseInternships == null) {
            return;
        }
        setActiveButton(browseButton);
        refreshNotificationBadge();
        browseInternships.show();
    }

    void showRecommendedInternships() {
        if (overview == null) {
            return;
        }
        setActiveButton(dashboardButton);
        refreshNotificationBadge();
        overview.showRecommended();
    }

    @FXML
    void showSavedInternships() {
        if (savedInternships == null) {
            return;
        }
        setActiveButton(savedButton);
        refreshNotificationBadge();
        savedInternships.show();
    }

    @FXML
    void showApplications() {
        if (applications == null) {
            return;
        }
        setActiveButton(applicationsButton);
        refreshNotificationBadge();
        applications.show();
    }

    @FXML
    private void showCommunity() {
        if (community == null) {
            return;
        }
        setActiveButton(communityButton);
        refreshNotificationBadge();
        community.show();
    }

    @FXML
    private void showMessages() {
        openMessagesWith(null);
    }

    void openMessagesWith(String partnerEmail) {
        if (messages == null) {
            return;
        }
        setActiveButton(messagesButton);
        refreshNotificationBadge();
        messages.show(partnerEmail);
    }

    @FXML
    private void showReviews() {
        if (reviews == null) {
            return;
        }
        setActiveButton(reviewsButton);
        refreshNotificationBadge();
        reviews.show();
    }

    @FXML
    void showProfile() {
        if (context == null || context.currentStudent == null || profile == null) {
            return;
        }
        setActiveButton(profileButton);
        refreshNotificationBadge();
        profile.show();
    }
}
