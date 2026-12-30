package com.abol.fxml.admin;

import com.abol.common.AlertUtils;
import com.abol.common.AppFonts;
import com.abol.common.BaseDashboardController;
import com.abol.common.DashboardViews;
import com.abol.common.FilterBarHelper;
import com.abol.common.InternshipFilterUtils;
import com.abol.common.PaginationUtils;
import com.abol.common.ProfileDialogHelper;
import com.abol.common.ReviewsPanelHelper;
import com.abol.common.TextUtils;
import com.abol.model.Account;
import com.abol.model.Admin;
import com.abol.model.Application;
import com.abol.model.ApplicationStatus;
import com.abol.model.Internship;
import com.abol.model.Organization;
import com.abol.model.Review;
import com.abol.model.Student;
import com.abol.storage.AccountStorage;
import com.abol.storage.ApplicationStorage;
import com.abol.storage.InternshipStorage;
import com.abol.storage.MessageStorage;
import com.abol.storage.NotificationStorage;
import com.abol.storage.ReviewStorage;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;
import org.kordamp.ikonli.javafx.FontIcon;

/**
 * Main controller for the ABOL Admin Dashboard.
 * Provides platform overview metrics and moderation for users, internships, applications, and reviews.
 */
public class AdminDashboardController extends BaseDashboardController {

    private static final String DEFAULT_INITIALS = "AD";
    private static final String ROLE_LABEL = "Administrator";
    private static final int LIST_PAGE_SIZE = 10;
    private static final int REVIEWS_PAGE_SIZE = 6;

    @FXML private Button overviewButton;
    @FXML private Button usersButton;
    @FXML private Button internshipsButton;
    @FXML private Button applicationsButton;
    @FXML private Button reviewsButton;
    @FXML private Button logoutButton;

    @FXML private ScrollPane dashboardScroll;
    @FXML private VBox pageContent;

    private Admin currentAdmin;

    @FXML
    private void initialize() {
        AppFonts.loadFonts();
        applySidebarFonts(
                overviewButton,
                usersButton,
                internshipsButton,
                applicationsButton,
                reviewsButton,
                logoutButton
        );
    }

    @Override
    protected Button[] getNavigationButtons() {
        return new Button[]{
                overviewButton,
                usersButton,
                internshipsButton,
                applicationsButton,
                reviewsButton
        };
    }

    @Override
    protected String getCurrentUserEmail() {
        return currentAdmin == null ? "" : TextUtils.safe(currentAdmin.getEmail());
    }

    @Override
    protected String getEmptyNotificationMessage() {
        return "There are no admin notifications at the moment.";
    }

    public void setApplication(Stage stage, Admin admin) {
        this.primaryStage = stage;
        this.currentAdmin = admin;
        String displayName = admin == null
                ? "Admin"
                : TextUtils.safeOrFallback(
                        (TextUtils.safe(admin.getFirstName()) + " " + TextUtils.safe(admin.getLastName())).trim(),
                        admin.getEmail()
                );
        updateSharedHeader(displayName, ROLE_LABEL, DEFAULT_INITIALS);
        showOverview();
    }

    // ========================================
    // OVERVIEW
    // ========================================

    @FXML
    private void showOverview() {
        setActiveButton(overviewButton);
        refreshNotificationBadge();
        clearPage();

        int students = 0;
        int organizations = 0;
        for (Account account : loadAccounts()) {
            if (account instanceof Student) {
                students++;
            } else if (account instanceof Organization) {
                organizations++;
            }
        }
        int internships = loadInternships().size();
        int applications = loadApplications().size();
        int reviews = loadReviews().size();
        int messages = loadMessageCount();

        Label heading = DashboardViews.heroHeading("Admin Overview");
        Label subtitle = DashboardViews.heroDescription(
                "Monitor platform activity and manage accounts, listings, applications, and reviews."
        );
        subtitle.setMaxWidth(Double.MAX_VALUE);

        VBox heroText = new VBox(8, heading, subtitle);
        HBox.setHgrow(heroText, Priority.ALWAYS);

        Button manageUsersBtn = DashboardViews.primaryButton("Manage Users");
        manageUsersBtn.setOnAction(event -> showUsers());

        HBox hero = new HBox(20, heroText, manageUsersBtn);
        hero.setAlignment(Pos.CENTER_LEFT);
        hero.getStyleClass().add("hero-banner");

        GridPane kpiGrid = new GridPane();
        kpiGrid.setHgap(18);
        kpiGrid.setVgap(18);
        DashboardViews.addEqualColumns(kpiGrid, 3);
        kpiGrid.add(buildKpiCard("Students", students, FontAwesomeSolid.USER_GRADUATE, "stat-icon-blue", this::showUsers), 0, 0);
        kpiGrid.add(buildKpiCard("Organizations", organizations, FontAwesomeSolid.BUILDING, "stat-icon-purple", this::showUsers), 1, 0);
        kpiGrid.add(buildKpiCard("Internships", internships, FontAwesomeSolid.BRIEFCASE, "stat-icon-cyan", this::showInternships), 2, 0);
        kpiGrid.add(buildKpiCard("Applications", applications, FontAwesomeSolid.FILE_ALT, "stat-icon-green", this::showApplications), 0, 1);
        kpiGrid.add(buildKpiCard("Reviews", reviews, FontAwesomeSolid.STAR, "stat-icon-amber", this::showReviews), 1, 1);
        kpiGrid.add(buildKpiCard("Messages", messages, FontAwesomeSolid.ENVELOPE, "stat-icon-blue", null), 2, 1);

        HBox quickActions = new HBox(12);
        Button manageInternshipsBtn = DashboardViews.createButton("Manage Internships", "secondary-action-button", 13);
        manageInternshipsBtn.setOnAction(event -> showInternships());
        Button viewAppsBtn = DashboardViews.createButton("View Applications", "secondary-action-button", 13);
        viewAppsBtn.setOnAction(event -> showApplications());
        Button moderateReviewsBtn = DashboardViews.createButton("Moderate Reviews", "secondary-action-button", 13);
        moderateReviewsBtn.setOnAction(event -> showReviews());
        quickActions.getChildren().addAll(manageInternshipsBtn, viewAppsBtn, moderateReviewsBtn);

        VBox actionsCard = new VBox(
                14,
                DashboardViews.sectionHeading("Quick Actions"),
                quickActions
        );
        actionsCard.getStyleClass().add("content-card");

        pageContent.getChildren().addAll(hero, kpiGrid, actionsCard);
        scrollToTop();
    }

    // ========================================
    // USERS
    // ========================================

    @FXML
    private void showUsers() {
        setActiveButton(usersButton);
        refreshNotificationBadge();
        clearPage();

        Label heading = DashboardViews.heading("Users");
        Label subtitle = DashboardViews.bodyText(
                "View and moderate all Student, Organization, and Admin accounts."
        );

        String[] selectedRole = {"All Roles"};
        String[] selectedSort = {"Name A-Z"};
        int[] currentPage = {1};

        FilterBarHelper.SearchBox search = FilterBarHelper.createSearchBox(
                "Search users by name or email...",
                ""
        );
        Button filterBtn = FilterBarHelper.createFilterButton(0);
        ComboBox<String> sortCombo = FilterBarHelper.createSortCombo(
                selectedSort[0],
                "Name A-Z",
                "Name Z-A",
                "Role A-Z"
        );
        HBox toolbar = FilterBarHelper.createToolbar(search.box, filterBtn, sortCombo);

        ComboBox<String> roleCombo = FilterBarHelper.createFilterCombo(
                "All Roles",
                "All Roles",
                "STUDENT",
                "ORGANIZATION",
                "ADMIN"
        );
        GridPane filterGrid = FilterBarHelper.buildFilterGrid(2);
        filterGrid.add(FilterBarHelper.labeledFilter("Role", roleCombo), 0, 0);

        Label countLabel = FilterBarHelper.createCountLabel("");
        VBox listBox = new VBox(10);
        List<Account> allAccounts = loadAccounts();

        Runnable[] paintRef = new Runnable[1];
        Runnable paint = () -> {
            listBox.getChildren().clear();
            String query = TextUtils.safe(search.field.getText()).toLowerCase(Locale.ROOT);
            String roleFilter = selectedRole[0];
            List<Account> matching = new ArrayList<>();

            for (Account account : allAccounts) {
                if (roleFilter != null && !"All Roles".equals(roleFilter)
                        && !account.getRole().equalsIgnoreCase(roleFilter)) {
                    continue;
                }
                String name = resolveAccountName(account);
                if (!query.isEmpty()
                        && !name.toLowerCase(Locale.ROOT).contains(query)
                        && !account.getEmail().toLowerCase(Locale.ROOT).contains(query)) {
                    continue;
                }
                matching.add(account);
            }

            Comparator<Account> comparator = switch (TextUtils.safe(selectedSort[0])) {
                case "Name Z-A" -> Comparator.comparing(
                        (Account a) -> resolveAccountName(a).toLowerCase(Locale.ROOT)
                ).reversed();
                case "Role A-Z" -> Comparator.comparing(
                        (Account a) -> TextUtils.safe(a.getRole()).toLowerCase(Locale.ROOT)
                ).thenComparing(a -> resolveAccountName(a).toLowerCase(Locale.ROOT));
                default -> Comparator.comparing(
                        (Account a) -> resolveAccountName(a).toLowerCase(Locale.ROOT)
                );
            };
            matching.sort(comparator);

            countLabel.setText(formatCount(matching.size(), "user", "users"));
            PaginationUtils.PageResult<Account> pageResult =
                    PaginationUtils.paginate(matching, currentPage[0], LIST_PAGE_SIZE);
            currentPage[0] = pageResult.getCurrentPage();

            if (matching.isEmpty()) {
                listBox.getChildren().add(
                        DashboardViews.emptyCard("No Matching Users", "No accounts match your current filter.")
                );
            } else {
                for (Account account : pageResult.getItems()) {
                    listBox.getChildren().add(buildAccountCard(account, resolveAccountName(account)));
                }
            }

            listBox.getChildren().add(
                    FilterBarHelper.createPaginationBar(
                            pageResult.getCurrentPage(),
                            pageResult.getTotalPages(),
                            newPage -> {
                                currentPage[0] = newPage;
                                paintRef[0].run();
                                scrollToTop();
                            }
                    )
            );
        };
        paintRef[0] = paint;

        VBox filterPanel = FilterBarHelper.buildFilterPanel(
                filterGrid,
                () -> {
                    search.field.clear();
                    selectedRole[0] = "All Roles";
                    selectedSort[0] = "Name A-Z";
                    currentPage[0] = 1;
                    roleCombo.setValue("All Roles");
                    sortCombo.setValue("Name A-Z");
                    FilterBarHelper.updateFilterButton(filterBtn, 0);
                    paint.run();
                },
                () -> {
                    selectedRole[0] = TextUtils.safeOrFallback(roleCombo.getValue(), "All Roles");
                    currentPage[0] = 1;
                    int activeCount = "All Roles".equals(selectedRole[0]) ? 0 : 1;
                    FilterBarHelper.updateFilterButton(filterBtn, activeCount);
                    paint.run();
                }
        );

        FilterBarHelper.bindFilterToggle(filterBtn, filterPanel, false, null);

        search.field.textProperty().addListener((obs, oldVal, newVal) -> {
            currentPage[0] = 1;
            paint.run();
        });
        sortCombo.setOnAction(event -> {
            selectedSort[0] = TextUtils.safeOrFallback(sortCombo.getValue(), "Name A-Z");
            currentPage[0] = 1;
            paint.run();
        });
        paint.run();

        pageContent.getChildren().addAll(
                new VBox(4, heading, subtitle),
                toolbar,
                filterPanel,
                countLabel,
                listBox
        );
        scrollToTop();
    }

    private HBox buildAccountCard(Account account, String name) {
        Label avatar = new Label(TextUtils.extractInitials(name, "US"));
        avatar.setFont(AppFonts.poppinsSemiBold(12));
        avatar.getStyleClass().add("review-avatar");

        Label nameLabel = new Label(name);
        nameLabel.setFont(AppFonts.cardTitle());
        nameLabel.getStyleClass().add("directory-name");

        Label emailLabel = new Label(account.getEmail());
        emailLabel.setFont(AppFonts.metaText());
        emailLabel.getStyleClass().add("body-text");

        VBox info = new VBox(2, nameLabel, emailLabel);
        HBox.setHgrow(info, Priority.ALWAYS);

        Label roleTag = new Label(account.getRole());
        roleTag.setFont(AppFonts.badgeText());
        roleTag.getStyleClass().addAll("admin-role-tag", roleStyleClass(account.getRole()));

        HBox card = new HBox(12, avatar, info, roleTag);
        card.setAlignment(Pos.CENTER_LEFT);
        card.getStyleClass().add("content-card");

        boolean canViewProfile = account instanceof Student || account instanceof Organization;
        if (canViewProfile) {
            Runnable openProfile = () -> ProfileDialogHelper.showProfileByEmail(
                    account.getEmail(),
                    currentAdmin == null ? "" : TextUtils.safe(currentAdmin.getEmail()),
                    currentAdmin == null ? "Admin" : resolveAccountName(currentAdmin),
                    "ADMIN",
                    null,
                    null
            );
            avatar.setCursor(Cursor.HAND);
            avatar.setOnMouseClicked(event -> openProfile.run());
            nameLabel.setCursor(Cursor.HAND);
            nameLabel.getStyleClass().add("clickable-profile-link");
            nameLabel.setOnMouseClicked(event -> openProfile.run());

            Button viewProfileBtn = DashboardViews.createButton("View Profile", "secondary-action-button", 12);
            viewProfileBtn.setOnAction(event -> openProfile.run());
            card.getChildren().add(viewProfileBtn);
        }

        boolean isSelf = currentAdmin != null
                && account.getEmail().equalsIgnoreCase(currentAdmin.getEmail());
        if (!isSelf) {
            Button removeBtn = DashboardViews.createButton("Remove", "danger-outline-button", 12);
            removeBtn.setOnAction(event -> {
                boolean confirmed = AlertUtils.confirm(
                        "Remove Account",
                        "Remove " + name + "?",
                        "This will permanently delete the account for " + account.getEmail() + "."
                );
                if (!confirmed) {
                    return;
                }
                try {
                    AccountStorage.deleteAccount(account.getEmail());
                    showUsers();
                } catch (IOException exception) {
                    AlertUtils.showError("Admin Error", "Delete Failed", "Unable to remove this account.");
                }
            });
            card.getChildren().add(removeBtn);
        }

        return card;
    }

    // ========================================
    // INTERNSHIPS
    // ========================================

    @FXML
    private void showInternships() {
        setActiveButton(internshipsButton);
        refreshNotificationBadge();
        clearPage();

        Label heading = DashboardViews.heading("Internships");
        Label subtitle = DashboardViews.bodyText(
                "Review all internship postings across organizations."
        );

        String[] selectedStatus = {"All Statuses"};
        String[] selectedArrangement = {"All"};
        String[] selectedSort = {"Newest First"};
        int[] currentPage = {1};

        FilterBarHelper.SearchBox search = FilterBarHelper.createSearchBox(
                "Search internships by title, organization, or location...",
                ""
        );
        Button filterBtn = FilterBarHelper.createFilterButton(0);
        ComboBox<String> sortCombo = FilterBarHelper.createSortCombo(
                selectedSort[0],
                "Newest First",
                "Oldest First",
                "Earliest Deadline",
                "Title A-Z"
        );
        HBox toolbar = FilterBarHelper.createToolbar(search.box, filterBtn, sortCombo);

        ComboBox<String> statusCombo = FilterBarHelper.createFilterCombo(
                "All Statuses",
                "All Statuses",
                "ACTIVE",
                "CLOSED",
                "DRAFT"
        );
        ComboBox<String> arrangementCombo = FilterBarHelper.createFilterCombo(
                "All",
                "All",
                "On-site",
                "Remote",
                "Hybrid"
        );

        GridPane filterGrid = FilterBarHelper.buildFilterGrid(2);
        filterGrid.add(FilterBarHelper.labeledFilter("Status", statusCombo), 0, 0);
        filterGrid.add(FilterBarHelper.labeledFilter("Working Arrangement", arrangementCombo), 1, 0);

        Label countLabel = FilterBarHelper.createCountLabel("");
        VBox listBox = new VBox(10);
        List<Internship> allInternships = loadInternships();

        Runnable[] paintRef = new Runnable[1];
        Runnable paint = () -> {
            listBox.getChildren().clear();
            String query = TextUtils.safe(search.field.getText()).toLowerCase(Locale.ROOT);
            String statusFilter = selectedStatus[0];
            String arrangementFilter = selectedArrangement[0];

            List<Internship> matching = new ArrayList<>();
            for (Internship internship : allInternships) {
                if (statusFilter != null && !"All Statuses".equals(statusFilter)
                        && !TextUtils.safe(internship.getStatus()).equalsIgnoreCase(statusFilter)) {
                    continue;
                }
                if (arrangementFilter != null && !"All".equals(arrangementFilter)
                        && !TextUtils.safe(internship.getWorkingArrangement()).equalsIgnoreCase(arrangementFilter)) {
                    continue;
                }
                if (!query.isEmpty()) {
                    String hay = String.join(" ",
                            TextUtils.safe(internship.getTitle()),
                            TextUtils.safe(internship.getOrganizationName()),
                            TextUtils.safe(internship.getLocation())
                    ).toLowerCase(Locale.ROOT);
                    if (!hay.contains(query)) {
                        continue;
                    }
                }
                matching.add(internship);
            }

            List<Internship> sorted = InternshipFilterUtils.sort(matching, selectedSort[0]);
            countLabel.setText(formatCount(sorted.size(), "internship", "internships"));
            PaginationUtils.PageResult<Internship> pageResult =
                    PaginationUtils.paginate(sorted, currentPage[0], LIST_PAGE_SIZE);
            currentPage[0] = pageResult.getCurrentPage();

            if (sorted.isEmpty()) {
                listBox.getChildren().add(
                        DashboardViews.emptyCard("No Internships Found", "No listings match your current filter.")
                );
            } else {
                for (Internship internship : pageResult.getItems()) {
                    listBox.getChildren().add(buildInternshipCard(internship));
                }
            }

            listBox.getChildren().add(
                    FilterBarHelper.createPaginationBar(
                            pageResult.getCurrentPage(),
                            pageResult.getTotalPages(),
                            newPage -> {
                                currentPage[0] = newPage;
                                paintRef[0].run();
                                scrollToTop();
                            }
                    )
            );
        };
        paintRef[0] = paint;

        VBox filterPanel = FilterBarHelper.buildFilterPanel(
                filterGrid,
                () -> {
                    search.field.clear();
                    selectedStatus[0] = "All Statuses";
                    selectedArrangement[0] = "All";
                    selectedSort[0] = "Newest First";
                    currentPage[0] = 1;
                    statusCombo.setValue("All Statuses");
                    arrangementCombo.setValue("All");
                    sortCombo.setValue("Newest First");
                    FilterBarHelper.updateFilterButton(filterBtn, 0);
                    paint.run();
                },
                () -> {
                    selectedStatus[0] = TextUtils.safeOrFallback(statusCombo.getValue(), "All Statuses");
                    selectedArrangement[0] = TextUtils.safeOrFallback(arrangementCombo.getValue(), "All");
                    currentPage[0] = 1;
                    int activeCount = ("All Statuses".equals(selectedStatus[0]) ? 0 : 1)
                            + ("All".equals(selectedArrangement[0]) ? 0 : 1);
                    FilterBarHelper.updateFilterButton(filterBtn, activeCount);
                    paint.run();
                }
        );

        FilterBarHelper.bindFilterToggle(filterBtn, filterPanel, false, null);

        search.field.textProperty().addListener((obs, oldVal, newVal) -> {
            currentPage[0] = 1;
            paint.run();
        });
        sortCombo.setOnAction(event -> {
            selectedSort[0] = TextUtils.safeOrFallback(sortCombo.getValue(), "Newest First");
            currentPage[0] = 1;
            paint.run();
        });
        paint.run();

        pageContent.getChildren().addAll(
                new VBox(4, heading, subtitle),
                toolbar,
                filterPanel,
                countLabel,
                listBox
        );
        scrollToTop();
    }

    private HBox buildInternshipCard(Internship internship) {
        Label titleLabel = new Label(TextUtils.safeOrFallback(internship.getTitle(), "Internship"));
        titleLabel.setFont(AppFonts.cardTitle());
        titleLabel.getStyleClass().add("directory-name");

        Label metaLabel = new Label(
                TextUtils.safeOrFallback(internship.getOrganizationName(), internship.getOrganizationEmail())
                        + "  •  " + TextUtils.safeOrFallback(internship.getLocation(), "Unspecified")
                        + "  •  Deadline: " + TextUtils.formatDate(internship.getDeadline())
        );
        metaLabel.setFont(AppFonts.metaText());
        metaLabel.getStyleClass().add("body-text");

        VBox info = new VBox(2, titleLabel, metaLabel);
        HBox.setHgrow(info, Priority.ALWAYS);

        String status = TextUtils.safeOrFallback(internship.getStatus(), "ACTIVE").toUpperCase(Locale.ROOT);
        Label statusTag = new Label(status);
        statusTag.setFont(AppFonts.badgeText());
        statusTag.getStyleClass().addAll(
                "status-tag",
                "ACTIVE".equals(status) ? "status-tag-accepted" : "status-tag-review"
        );

        String nextStatus = "ACTIVE".equals(status) ? "CLOSED" : "ACTIVE";
        Button toggleBtn = DashboardViews.createButton(
                "ACTIVE".equals(status) ? "Close" : "Activate",
                "secondary-action-button",
                12
        );
        toggleBtn.setOnAction(event -> {
            try {
                internship.setStatus(nextStatus);
                InternshipStorage.saveInternship(internship);
                NotificationStorage.create(
                        internship.getOrganizationEmail(),
                        "STATUS",
                        "Internship Listing Updated by Admin",
                        "\"" + internship.getTitle() + "\" status is now " + nextStatus + "."
                );
                showInternships();
            } catch (IOException exception) {
                AlertUtils.showError("Admin Error", "Update Failed", "Unable to update internship status.");
            }
        });

        Button deleteBtn = DashboardViews.createButton("Delete", "danger-outline-button", 12);
        deleteBtn.setOnAction(event -> {
            boolean confirmed = AlertUtils.confirm(
                    "Delete Internship",
                    "Delete \"" + internship.getTitle() + "\"?",
                    "This listing will be permanently removed from the platform."
            );
            if (!confirmed) {
                return;
            }
            try {
                InternshipStorage.deleteInternship(internship.getInternshipId());
                showInternships();
            } catch (IOException exception) {
                AlertUtils.showError("Admin Error", "Delete Failed", "Unable to delete this internship.");
            }
        });

        HBox card = new HBox(12, info, statusTag, toggleBtn, deleteBtn);
        card.setAlignment(Pos.CENTER_LEFT);
        card.getStyleClass().add("content-card");
        return card;
    }

    // ========================================
    // APPLICATIONS
    // ========================================

    @FXML
    private void showApplications() {
        setActiveButton(applicationsButton);
        refreshNotificationBadge();
        clearPage();

        Label heading = DashboardViews.heading("Applications");
        Label subtitle = DashboardViews.bodyText(
                "Track all internship applications submitted across ABOL."
        );

        String[] selectedStatus = {"All Statuses"};
        String[] selectedOrg = {"All Organizations"};
        String[] selectedSort = {"Newest First"};
        int[] currentPage = {1};

        FilterBarHelper.SearchBox search = FilterBarHelper.createSearchBox(
                "Search applications by applicant, internship, or organization...",
                ""
        );
        Button filterBtn = FilterBarHelper.createFilterButton(0);
        ComboBox<String> sortCombo = FilterBarHelper.createSortCombo(
                selectedSort[0],
                "Newest First",
                "Oldest First",
                "Status A-Z"
        );
        HBox toolbar = FilterBarHelper.createToolbar(search.box, filterBtn, sortCombo);

        List<Application> allApps = loadApplications();
        List<Internship> allInternships = loadInternships();

        Set<String> statusOptions = new LinkedHashSet<>();
        statusOptions.add("All Statuses");
        for (ApplicationStatus status : ApplicationStatus.values()) {
            statusOptions.add(status.name());
        }
        Set<String> orgOptions = new LinkedHashSet<>();
        orgOptions.add("All Organizations");
        for (Internship internship : allInternships) {
            String orgName = TextUtils.safe(internship.getOrganizationName());
            if (!orgName.isEmpty()) {
                orgOptions.add(orgName);
            }
        }

        ComboBox<String> statusCombo = FilterBarHelper.createFilterCombo(statusOptions, selectedStatus[0], "All Statuses");
        ComboBox<String> orgCombo = FilterBarHelper.createFilterCombo(orgOptions, selectedOrg[0], "All Organizations");

        GridPane filterGrid = FilterBarHelper.buildFilterGrid(2);
        filterGrid.add(FilterBarHelper.labeledFilter("Status", statusCombo), 0, 0);
        filterGrid.add(FilterBarHelper.labeledFilter("Organization", orgCombo), 1, 0);

        Label countLabel = FilterBarHelper.createCountLabel("");
        VBox listBox = new VBox(10);

        Runnable[] paintRef = new Runnable[1];
        Runnable paint = () -> {
            listBox.getChildren().clear();
            String query = TextUtils.safe(search.field.getText()).toLowerCase(Locale.ROOT);
            String statusFilter = selectedStatus[0];
            String orgFilter = selectedOrg[0];
            List<Application> matching = new ArrayList<>();

            for (Application app : allApps) {
                if (statusFilter != null && !"All Statuses".equals(statusFilter)
                        && !app.getStatus().name().equalsIgnoreCase(statusFilter)) {
                    continue;
                }
                Internship match = findInternshipById(allInternships, app.getInternshipId());
                String title = match == null ? app.getInternshipId() : TextUtils.safe(match.getTitle());
                String org = match == null ? "" : TextUtils.safe(match.getOrganizationName());

                if (orgFilter != null && !"All Organizations".equals(orgFilter)
                        && !org.equalsIgnoreCase(orgFilter)) {
                    continue;
                }
                if (!query.isEmpty()) {
                    String hay = String.join(" ",
                            TextUtils.safe(app.getStudentEmail()),
                            title,
                            org
                    ).toLowerCase(Locale.ROOT);
                    if (!hay.contains(query)) {
                        continue;
                    }
                }
                matching.add(app);
            }

            Comparator<Application> comparator = switch (TextUtils.safe(selectedSort[0])) {
                case "Oldest First" -> Comparator.comparing(
                        Application::getApplicationDate,
                        Comparator.nullsLast(Comparator.naturalOrder())
                );
                case "Status A-Z" -> Comparator.comparing(
                        (Application a) -> a.getStatus().name()
                ).thenComparing(Application::getApplicationDate, Comparator.nullsLast(Comparator.reverseOrder()));
                default -> Comparator.comparing(
                        Application::getApplicationDate,
                        Comparator.nullsLast(Comparator.reverseOrder())
                );
            };
            matching.sort(comparator);

            countLabel.setText(formatCount(matching.size(), "application", "applications"));
            PaginationUtils.PageResult<Application> pageResult =
                    PaginationUtils.paginate(matching, currentPage[0], LIST_PAGE_SIZE);
            currentPage[0] = pageResult.getCurrentPage();

            if (matching.isEmpty()) {
                listBox.getChildren().add(
                        DashboardViews.emptyCard("No Applications Found", "No applications match your selected filter.")
                );
            } else {
                for (Application app : pageResult.getItems()) {
                    Internship match = findInternshipById(allInternships, app.getInternshipId());
                    String title = match == null ? app.getInternshipId() : match.getTitle();
                    String org = match == null ? "" : match.getOrganizationName();

                    Label titleLabel = new Label(TextUtils.safeOrFallback(title, "Internship"));
                    titleLabel.setFont(AppFonts.cardTitle());
                    titleLabel.getStyleClass().add("directory-name");

                    String meta = "Applicant: " + app.getStudentEmail()
                            + (org.isEmpty() ? "" : "  •  " + org)
                            + "  •  " + TextUtils.formatDate(app.getApplicationDate());
                    Label metaLabel = new Label(meta);
                    metaLabel.setFont(AppFonts.metaText());
                    metaLabel.getStyleClass().add("body-text");

                    VBox info = new VBox(2, titleLabel, metaLabel);
                    HBox.setHgrow(info, Priority.ALWAYS);

                    Label statusTag = new Label(app.getStatus().name().replace("_", " "));
                    statusTag.setFont(AppFonts.badgeText());
                    statusTag.getStyleClass().addAll("status-tag", applicationStatusStyle(app.getStatus()));

                    HBox card = new HBox(12, info, statusTag);
                    card.setAlignment(Pos.CENTER_LEFT);
                    card.getStyleClass().add("content-card");
                    listBox.getChildren().add(card);
                }
            }

            listBox.getChildren().add(
                    FilterBarHelper.createPaginationBar(
                            pageResult.getCurrentPage(),
                            pageResult.getTotalPages(),
                            newPage -> {
                                currentPage[0] = newPage;
                                paintRef[0].run();
                                scrollToTop();
                            }
                    )
            );
        };
        paintRef[0] = paint;

        VBox filterPanel = FilterBarHelper.buildFilterPanel(
                filterGrid,
                () -> {
                    search.field.clear();
                    selectedStatus[0] = "All Statuses";
                    selectedOrg[0] = "All Organizations";
                    selectedSort[0] = "Newest First";
                    currentPage[0] = 1;
                    statusCombo.setValue("All Statuses");
                    orgCombo.setValue("All Organizations");
                    sortCombo.setValue("Newest First");
                    FilterBarHelper.updateFilterButton(filterBtn, 0);
                    paint.run();
                },
                () -> {
                    selectedStatus[0] = TextUtils.safeOrFallback(statusCombo.getValue(), "All Statuses");
                    selectedOrg[0] = TextUtils.safeOrFallback(orgCombo.getValue(), "All Organizations");
                    currentPage[0] = 1;
                    int activeCount = ("All Statuses".equals(selectedStatus[0]) ? 0 : 1)
                            + ("All Organizations".equals(selectedOrg[0]) ? 0 : 1);
                    FilterBarHelper.updateFilterButton(filterBtn, activeCount);
                    paint.run();
                }
        );

        FilterBarHelper.bindFilterToggle(filterBtn, filterPanel, false, null);

        search.field.textProperty().addListener((obs, oldVal, newVal) -> {
            currentPage[0] = 1;
            paint.run();
        });
        sortCombo.setOnAction(event -> {
            selectedSort[0] = TextUtils.safeOrFallback(sortCombo.getValue(), "Newest First");
            currentPage[0] = 1;
            paint.run();
        });
        paint.run();

        pageContent.getChildren().addAll(
                new VBox(4, heading, subtitle),
                toolbar,
                filterPanel,
                countLabel,
                listBox
        );
        scrollToTop();
    }

    // ========================================
    // REVIEWS MODERATION
    // ========================================

    @FXML
    private void showReviews() {
        setActiveButton(reviewsButton);
        refreshNotificationBadge();
        clearPage();

        Label heading = DashboardViews.heading("Reviews Moderation");
        Label subtitle = DashboardViews.bodyText(
                "View all student and organization reviews across the platform and remove inappropriate entries."
        );

        List<Review> allReviews = loadReviews();
        HBox summaryCard = ReviewsPanelHelper.createSummaryCard(allReviews, "Platform Rating Summary");

        String[] selectedRating = {"All Ratings"};
        String[] selectedReply = {"All"};
        String[] selectedSort = {"Newest First"};
        int[] currentPage = {1};

        FilterBarHelper.SearchBox search = FilterBarHelper.createSearchBox(
                "Search reviews by student, organization, title, or comment...",
                ""
        );
        Button filterBtn = FilterBarHelper.createFilterButton(0);
        ComboBox<String> sortCombo = FilterBarHelper.createSortCombo(
                selectedSort[0],
                "Newest First",
                "Oldest First",
                "Highest Rating",
                "Lowest Rating"
        );
        HBox toolbar = FilterBarHelper.createToolbar(search.box, filterBtn, sortCombo);

        ComboBox<String> ratingCombo = FilterBarHelper.createFilterCombo(
                "All Ratings",
                "All Ratings",
                "5 Stars",
                "4 Stars",
                "3 Stars",
                "2 Stars",
                "1 Star"
        );
        ComboBox<String> replyCombo = FilterBarHelper.createFilterCombo(
                "All",
                "All",
                "Replied",
                "Needs Reply"
        );

        GridPane filterGrid = FilterBarHelper.buildFilterGrid(2);
        filterGrid.add(FilterBarHelper.labeledFilter("Rating", ratingCombo), 0, 0);
        filterGrid.add(FilterBarHelper.labeledFilter("Reply Status", replyCombo), 1, 0);

        Label countLabel = FilterBarHelper.createCountLabel("");
        VBox listBox = new VBox(12);

        Runnable[] paintRef = new Runnable[1];
        Runnable paint = () -> {
            listBox.getChildren().clear();
            String needle = TextUtils.safe(search.field.getText()).toLowerCase(Locale.ROOT);
            int targetStars = (selectedRating[0] == null || "All Ratings".equals(selectedRating[0]))
                    ? 0
                    : Character.getNumericValue(selectedRating[0].charAt(0));

            List<Review> matching = new ArrayList<>();
            for (Review review : allReviews) {
                if (targetStars > 0 && review.getRating() != targetStars) {
                    continue;
                }
                boolean hasReply = !TextUtils.safe(review.getOrganizationReply()).isEmpty();
                if ("Replied".equals(selectedReply[0]) && !hasReply) {
                    continue;
                }
                if ("Needs Reply".equals(selectedReply[0]) && hasReply) {
                    continue;
                }
                if (!needle.isEmpty()) {
                    String hay = String.join(" ",
                            TextUtils.safe(review.getStudentName()),
                            TextUtils.safe(review.getStudentEmail()),
                            TextUtils.safe(review.getOrganizationName()),
                            TextUtils.safe(review.getInternshipTitle()),
                            TextUtils.safe(review.getTitle()),
                            TextUtils.safe(review.getComment())
                    ).toLowerCase(Locale.ROOT);
                    if (!hay.contains(needle)) {
                        continue;
                    }
                }
                matching.add(review);
            }

            Comparator<Review> comparator = switch (TextUtils.safe(selectedSort[0])) {
                case "Oldest First" -> Comparator.comparing(
                        Review::getCreatedDate,
                        Comparator.nullsLast(Comparator.naturalOrder())
                );
                case "Highest Rating" -> Comparator.comparingInt(Review::getRating).reversed()
                        .thenComparing(Review::getCreatedDate, Comparator.nullsLast(Comparator.reverseOrder()));
                case "Lowest Rating" -> Comparator.comparingInt(Review::getRating)
                        .thenComparing(Review::getCreatedDate, Comparator.nullsLast(Comparator.reverseOrder()));
                default -> Comparator.comparing(
                        Review::getCreatedDate,
                        Comparator.nullsLast(Comparator.reverseOrder())
                );
            };
            matching.sort(comparator);

            countLabel.setText(formatCount(matching.size(), "review", "reviews"));
            PaginationUtils.PageResult<Review> pageResult =
                    PaginationUtils.paginate(matching, currentPage[0], REVIEWS_PAGE_SIZE);
            currentPage[0] = pageResult.getCurrentPage();

            if (matching.isEmpty()) {
                listBox.getChildren().add(
                        DashboardViews.emptyCard(
                                allReviews.isEmpty() ? "No Reviews Yet" : "No Matching Reviews",
                                allReviews.isEmpty()
                                        ? "Reviews will appear here once submitted."
                                        : "Try adjusting your search or clearing your active filters."
                        )
                );
            } else {
                for (Review review : pageResult.getItems()) {
                    Button removeBtn = DashboardViews.createButton("Remove Review", "danger-outline-button", 12);
                    removeBtn.setOnAction(event -> {
                        boolean confirmed = AlertUtils.confirm(
                                "Remove Review",
                                "Delete This Review?",
                                "This review by " + TextUtils.safeOrFallback(review.getAuthorName(), "User")
                                        + " will be permanently deleted."
                        );
                        if (!confirmed) {
                            return;
                        }
                        try {
                            ReviewStorage.deleteReview(review.getReviewId());
                            showReviews();
                        } catch (IOException exception) {
                            AlertUtils.showError("Admin Error", "Delete Failed", "Unable to remove this review.");
                        }
                    });
                    HBox actions = new HBox(removeBtn);
                    actions.setAlignment(Pos.CENTER_RIGHT);
                    listBox.getChildren().add(
                            ReviewsPanelHelper.createReviewCard(review, true, actions)
                    );
                }
            }

            listBox.getChildren().add(
                    FilterBarHelper.createPaginationBar(
                            pageResult.getCurrentPage(),
                            pageResult.getTotalPages(),
                            newPage -> {
                                currentPage[0] = newPage;
                                paintRef[0].run();
                                scrollToTop();
                            }
                    )
            );
        };
        paintRef[0] = paint;

        VBox filterPanel = FilterBarHelper.buildFilterPanel(
                filterGrid,
                () -> {
                    search.field.clear();
                    selectedRating[0] = "All Ratings";
                    selectedReply[0] = "All";
                    selectedSort[0] = "Newest First";
                    currentPage[0] = 1;
                    ratingCombo.setValue("All Ratings");
                    replyCombo.setValue("All");
                    sortCombo.setValue("Newest First");
                    FilterBarHelper.updateFilterButton(filterBtn, 0);
                    paint.run();
                },
                () -> {
                    selectedRating[0] = TextUtils.safeOrFallback(ratingCombo.getValue(), "All Ratings");
                    selectedReply[0] = TextUtils.safeOrFallback(replyCombo.getValue(), "All");
                    currentPage[0] = 1;
                    int activeCount = ("All Ratings".equals(selectedRating[0]) ? 0 : 1)
                            + ("All".equals(selectedReply[0]) ? 0 : 1);
                    FilterBarHelper.updateFilterButton(filterBtn, activeCount);
                    paint.run();
                }
        );

        FilterBarHelper.bindFilterToggle(filterBtn, filterPanel, false, null);

        search.field.textProperty().addListener((obs, oldVal, newVal) -> {
            currentPage[0] = 1;
            paint.run();
        });
        sortCombo.setOnAction(event -> {
            selectedSort[0] = TextUtils.safeOrFallback(sortCombo.getValue(), "Newest First");
            currentPage[0] = 1;
            paint.run();
        });
        paint.run();

        pageContent.getChildren().addAll(
                new VBox(4, heading, subtitle),
                summaryCard,
                toolbar,
                filterPanel,
                countLabel,
                listBox
        );
        scrollToTop();
    }

    // ========================================
    // HELPERS
    // ========================================

    private VBox buildKpiCard(
            String title,
            int value,
            FontAwesomeSolid iconType,
            String iconContainerStyle,
            Runnable onClick
    ) {
        FontIcon icon = new FontIcon(iconType);
        icon.setIconSize(19);
        icon.getStyleClass().add("stat-icon");

        StackPane iconContainer = new StackPane(icon);
        iconContainer.getStyleClass().addAll("stat-icon-container", iconContainerStyle);
        iconContainer.setMinSize(42, 42);
        iconContainer.setPrefSize(42, 42);
        iconContainer.setMaxSize(42, 42);

        HBox topRow = new HBox(iconContainer, DashboardViews.createSpacer());
        topRow.setAlignment(Pos.CENTER_LEFT);
        if (onClick != null) {
            Label arrow = new Label("↗");
            arrow.setFont(AppFonts.poppinsSemiBold(16));
            arrow.getStyleClass().add("stat-arrow");
            topRow.getChildren().add(arrow);
        }

        Label numberLabel = new Label(String.valueOf(value));
        numberLabel.setFont(AppFonts.kpiNumber());
        numberLabel.getStyleClass().add("stat-number");

        Label titleLabel = new Label(title);
        titleLabel.setFont(AppFonts.cardTitle());
        titleLabel.getStyleClass().addAll("common-label", "stat-title");

        VBox card = new VBox(10, topRow, numberLabel, titleLabel);
        card.getStyleClass().addAll("stat-card", "admin-kpi-card");
        card.setMinHeight(150);
        card.setAlignment(Pos.CENTER_LEFT);
        card.setMaxWidth(Double.MAX_VALUE);
        if (onClick != null) {
            card.setCursor(Cursor.HAND);
            card.setOnMouseClicked(event -> onClick.run());
        }
        return card;
    }

    private void clearPage() {
        if (pageContent != null) {
            pageContent.getChildren().clear();
        }
    }

    private void scrollToTop() {
        if (dashboardScroll != null) {
            dashboardScroll.setVvalue(0);
        }
    }

    private List<Account> loadAccounts() {
        try {
            return AccountStorage.getAllAccounts();
        } catch (IOException exception) {
            return new ArrayList<>();
        }
    }

    private List<Internship> loadInternships() {
        try {
            return InternshipStorage.loadInternships();
        } catch (IOException exception) {
            return new ArrayList<>();
        }
    }

    private List<Application> loadApplications() {
        try {
            return ApplicationStorage.loadApplications();
        } catch (IOException exception) {
            return new ArrayList<>();
        }
    }

    private List<Review> loadReviews() {
        try {
            return ReviewStorage.loadReviews();
        } catch (IOException exception) {
            return new ArrayList<>();
        }
    }

    private int loadMessageCount() {
        try {
            return MessageStorage.loadMessages().size();
        } catch (IOException exception) {
            return 0;
        }
    }

    private static Internship findInternshipById(List<Internship> list, String id) {
        for (Internship internship : list) {
            if (internship.getInternshipId().equals(id)) {
                return internship;
            }
        }
        return null;
    }

    private static String resolveAccountName(Account account) {
        if (account instanceof Organization org) {
            return TextUtils.safeOrFallback(org.getOrganizationName(), org.getEmail());
        }
        if (account instanceof Student student) {
            String full = (TextUtils.safe(student.getFirstName()) + " " + TextUtils.safe(student.getLastName())).trim();
            return TextUtils.safeOrFallback(full, student.getEmail());
        }
        if (account instanceof Admin admin) {
            String full = (TextUtils.safe(admin.getFirstName()) + " " + TextUtils.safe(admin.getLastName())).trim();
            return TextUtils.safeOrFallback(full, admin.getEmail());
        }
        return account.getEmail();
    }

    private static String roleStyleClass(String role) {
        if ("ORGANIZATION".equalsIgnoreCase(role)) {
            return "admin-role-organization";
        }
        if ("ADMIN".equalsIgnoreCase(role)) {
            return "admin-role-admin";
        }
        return "admin-role-student";
    }

    private static String formatCount(int count, String singular, String plural) {
        return count + " " + (count == 1 ? singular : plural) + " found";
    }

    private static String applicationStatusStyle(ApplicationStatus status) {
        if (status == null) {
            return "status-tag-new";
        }
        return switch (status) {
            case ACCEPTED -> "status-tag-accepted";
            case SHORTLISTED -> "status-tag-shortlisted";
            case REJECTED -> "status-tag-rejected";
            case UNDER_REVIEW -> "status-tag-review";
            default -> "status-tag-new";
        };
    }
}
