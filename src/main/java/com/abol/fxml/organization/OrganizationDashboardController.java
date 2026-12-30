package com.abol.fxml.organization;

import com.abol.common.AppFonts;
import com.abol.common.BaseDashboardController;
import com.abol.common.TextUtils;
import com.abol.model.ApplicationStatus;
import com.abol.model.Organization;

import javafx.fxml.FXML;
import javafx.scene.Parent;
import javafx.scene.control.Button;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

/**
 * Main shell controller for the Organization Dashboard.
 * Inherits shared header, sidebar active state, notifications, and logout behavior.
 */
public class OrganizationDashboardController extends BaseDashboardController {

    private static final String DEFAULT_INITIALS = "OR";
    private static final String ROLE_LABEL = "Organization Account";

    @FXML private Button dashboardButton;
    @FXML private Button manageInternshipsButton;
    @FXML private Button applicationsButton;
    @FXML private Button findStudentsButton;
    @FXML private Button messagesButton;
    @FXML private Button reviewsButton;
    @FXML private Button organizationProfileButton;
    @FXML private Button logoutButton;

    @FXML private ScrollPane dashboardScroll;
    @FXML private VBox pageContent;

    private OrganizationDashboardContext context;
    private OrganizationOverviewController overview;
    private OrganizationCreateInternshipController createInternship;
    private OrganizationManageInternshipsController manageInternships;
    private OrganizationApplicationsController applications;
    private OrganizationFindStudentsController findStudents;
    private OrganizationMessagesController messages;
    private OrganizationReviewsController reviews;
    private OrganizationProfileController profile;

    @FXML
    public void initialize() {
        AppFonts.loadFonts();
        applySidebarFonts(
                dashboardButton,
                manageInternshipsButton,
                applicationsButton,
                findStudentsButton,
                messagesButton,
                reviewsButton,
                organizationProfileButton,
                logoutButton
        );

        context = new OrganizationDashboardContext(pageContent, dashboardScroll);
        findStudents = new OrganizationFindStudentsController(context, this);
        applications = new OrganizationApplicationsController(context, this);
        overview = new OrganizationOverviewController(context, this, findStudents, applications);
        createInternship = new OrganizationCreateInternshipController(context, this);
        manageInternships = new OrganizationManageInternshipsController(context, this);
        messages = new OrganizationMessagesController(context, this);
        reviews = new OrganizationReviewsController(context, this);
        profile = new OrganizationProfileController(context, this);
    }

    @Override
    protected Button[] getNavigationButtons() {
        return new Button[]{
                dashboardButton,
                manageInternshipsButton,
                applicationsButton,
                findStudentsButton,
                messagesButton,
                reviewsButton,
                organizationProfileButton
        };
    }

    @Override
    protected String getCurrentUserEmail() {
        return context != null && context.organization != null
                ? TextUtils.safe(context.organization.getEmail())
                : "";
    }

    @Override
    protected Runnable getProfileAction() {
        return this::showOrganizationProfile;
    }

    @Override
    protected String getEmptyNotificationMessage() {
        return "You currently have no new notifications.";
    }

    public void setApplication(Stage stage, Organization organization, Parent loginRoot) {
        this.primaryStage = stage;
        context.organization = organization;

        if (organization == null) {
            context.showErrorPage("Unable to load your organization account.");
            return;
        }

        updateHeader();
        if (!context.loadData()) {
            return;
        }
        showDashboard();
    }

    void updateHeader() {
        String name = TextUtils.safeOrFallback(
                context.organization.getOrganizationName(),
                "Organization"
        );
        updateSharedHeader(name, ROLE_LABEL, DEFAULT_INITIALS);
    }

    @FXML
    private void showDashboard() {
        if (pageContent == null || context.organization == null) {
            return;
        }
        setActiveButton(dashboardButton);
        refreshNotificationBadge();
        overview.show();
    }

    void showCreateInternship() {
        setActiveButton(manageInternshipsButton);
        refreshNotificationBadge();
        createInternship.show();
    }

    @FXML
    void showManageInternships() {
        setActiveButton(manageInternshipsButton);
        refreshNotificationBadge();
        manageInternships.show();
    }

    @FXML
    private void showApplications() {
        showApplications(null);
    }

    void showApplications(ApplicationStatus status) {
        setActiveButton(applicationsButton);
        refreshNotificationBadge();
        applications.show(status);
    }

    @FXML
    void showFindStudents() {
        showFindStudents(OrganizationFindStudentsController.SCOPE_ALL_STUDENTS);
    }

    void showFindStudents(String scope) {
        setActiveButton(findStudentsButton);
        refreshNotificationBadge();
        findStudents.show(scope);
    }

    @FXML
    private void showMessages() {
        openMessagesWith(null);
    }

    void openMessagesWith(String studentEmail) {
        setActiveButton(messagesButton);
        refreshNotificationBadge();
        messages.show(studentEmail);
    }

    @FXML
    private void showReviews() {
        setActiveButton(reviewsButton);
        refreshNotificationBadge();
        reviews.show();
    }

    @FXML
    private void showOrganizationProfile() {
        setActiveButton(organizationProfileButton);
        refreshNotificationBadge();
        profile.show();
    }
}
