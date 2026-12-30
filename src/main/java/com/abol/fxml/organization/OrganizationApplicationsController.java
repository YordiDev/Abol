package com.abol.fxml.organization;

import com.abol.common.AlertUtils;
import com.abol.common.AppFonts;
import com.abol.common.DashboardViews;
import com.abol.common.FilterBarHelper;
import com.abol.common.MessageRequestHelper;
import com.abol.common.PaginationUtils;
import com.abol.common.ProfileDialogHelper;
import com.abol.common.TextUtils;
import com.abol.model.Application;
import com.abol.model.ApplicationStatus;
import com.abol.model.Internship;
import com.abol.model.Student;
import com.abol.storage.ApplicationStorage;
import com.abol.storage.NotificationStorage;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

/**
 * Applications list and details page for organizations.
 * Supports status updates (with automatic student notifications) and direct messaging.
 */
public final class OrganizationApplicationsController {

    private static final String ALL_STATUSES = "All Statuses";
    private static final String ALL_INTERNSHIPS = "All Internships";
    private static final int PAGE_SIZE = 8;

    private OrganizationDashboardContext context;
    private OrganizationDashboardController dashboard;

    private boolean filtersExpanded = false;
    private String searchQuery = "";
    private String selectedStatusFilter = ALL_STATUSES;
    private String selectedInternshipFilter = ALL_INTERNSHIPS;
    private String selectedSort = "Newest First";
    private int currentPage = 1;

    /**
     * Public no-arg constructor for Scene Builder and FXMLLoader.
     */
    public OrganizationApplicationsController() {
    }

    OrganizationApplicationsController(OrganizationDashboardContext context) {
        this(context, null);
    }

    OrganizationApplicationsController(
            OrganizationDashboardContext context,
            OrganizationDashboardController dashboard
    ) {
        this.context = context;
        this.dashboard = dashboard;
    }

    void show(ApplicationStatus selectedApplicationStatus) {
        context.clearPage();

        selectedStatusFilter = selectedApplicationStatus == null
                ? ALL_STATUSES
                : formatStatus(selectedApplicationStatus);
        selectedInternshipFilter = ALL_INTERNSHIPS;
        searchQuery = "";
        selectedSort = "Newest First";
        currentPage = 1;

        Label heading = DashboardViews.heading("Applications");
        Label subtitle = DashboardViews.bodyText(
                "Review submitted applications, update their status, and message applicants directly."
        );

        FilterBarHelper.SearchBox search = FilterBarHelper.createSearchBox(
                "Search applications by applicant name, email, or internship...",
                searchQuery
        );
        Button filterBtn = FilterBarHelper.createFilterButton(countActiveFilters());
        ComboBox<String> sortCombo = FilterBarHelper.createSortCombo(
                selectedSort,
                "Newest First",
                "Oldest First",
                "Applicant A-Z",
                "Internship A-Z"
        );
        HBox toolbar = FilterBarHelper.createToolbar(search.box, filterBtn, sortCombo);

        Set<String> statusOptions = new LinkedHashSet<>();
        statusOptions.add(ALL_STATUSES);
        for (ApplicationStatus status : ApplicationStatus.values()) {
            statusOptions.add(formatStatus(status));
        }
        Set<String> internshipOptions = collectInternshipTitles();

        ComboBox<String> statusCombo = FilterBarHelper.createFilterCombo(
                statusOptions,
                selectedStatusFilter,
                ALL_STATUSES
        );
        ComboBox<String> internshipCombo = FilterBarHelper.createFilterCombo(
                internshipOptions,
                selectedInternshipFilter,
                ALL_INTERNSHIPS
        );

        GridPane filterGrid = FilterBarHelper.buildFilterGrid(2);
        filterGrid.add(FilterBarHelper.labeledFilter("Status", statusCombo), 0, 0);
        filterGrid.add(FilterBarHelper.labeledFilter("Internship", internshipCombo), 1, 0);

        Label countLabel = FilterBarHelper.createCountLabel("");
        VBox listBox = new VBox(12);

        Runnable[] refreshRef = new Runnable[1];
        Runnable refreshResults = () -> {
            List<Application> filtered = filterAndSortApplications();
            countLabel.setText(formatResultCount(filtered.size()));
            listBox.getChildren().clear();

            PaginationUtils.PageResult<Application> pageResult =
                    PaginationUtils.paginate(filtered, currentPage, PAGE_SIZE);
            currentPage = pageResult.getCurrentPage();

            if (filtered.isEmpty()) {
                listBox.getChildren().add(
                        DashboardViews.emptyCard(
                                "No Applications Found",
                                "Try adjusting your search or clearing your active filters."
                        )
                );
            } else {
                for (Application application : pageResult.getItems()) {
                    listBox.getChildren().add(buildApplicationCard(application));
                }
            }

            listBox.getChildren().add(
                    FilterBarHelper.createPaginationBar(
                            pageResult.getCurrentPage(),
                            pageResult.getTotalPages(),
                            newPage -> {
                                currentPage = newPage;
                                refreshRef[0].run();
                                context.scrollToTop();
                            }
                    )
            );
        };
        refreshRef[0] = refreshResults;

        VBox filterPanel = FilterBarHelper.buildFilterPanel(
                filterGrid,
                () -> {
                    searchQuery = "";
                    selectedStatusFilter = ALL_STATUSES;
                    selectedInternshipFilter = ALL_INTERNSHIPS;
                    selectedSort = "Newest First";
                    currentPage = 1;

                    search.field.clear();
                    statusCombo.setValue(ALL_STATUSES);
                    internshipCombo.setValue(ALL_INTERNSHIPS);
                    sortCombo.setValue("Newest First");

                    FilterBarHelper.updateFilterButton(filterBtn, 0);
                    refreshResults.run();
                },
                () -> {
                    selectedStatusFilter = TextUtils.safeOrFallback(statusCombo.getValue(), ALL_STATUSES);
                    selectedInternshipFilter = TextUtils.safeOrFallback(internshipCombo.getValue(), ALL_INTERNSHIPS);
                    currentPage = 1;
                    FilterBarHelper.updateFilterButton(filterBtn, countActiveFilters());
                    refreshResults.run();
                }
        );

        FilterBarHelper.bindFilterToggle(
                filterBtn,
                filterPanel,
                filtersExpanded,
                expanded -> filtersExpanded = expanded
        );

        search.field.textProperty().addListener((obs, oldVal, newVal) -> {
            searchQuery = TextUtils.safe(newVal);
            currentPage = 1;
            refreshResults.run();
        });

        sortCombo.setOnAction(event -> {
            selectedSort = TextUtils.safeOrFallback(sortCombo.getValue(), "Newest First");
            currentPage = 1;
            refreshResults.run();
        });

        refreshResults.run();

        context.pageContent.getChildren().addAll(
                new VBox(4, heading, subtitle),
                toolbar,
                filterPanel,
                countLabel,
                listBox
        );
        context.scrollToTop();
    }

    void showApplicationDetails(Application application) {
        if (application == null) {
            return;
        }
        context.clearPage();

        Student student = context.findStudent(application.getStudentEmail());
        Internship internship = context.findInternship(application.getInternshipId());

        String studentName = resolveStudentName(student, application);
        String internshipTitle = internship == null
                ? "Internship"
                : TextUtils.safeOrFallback(internship.getTitle(), "Internship");

        Button backButton = DashboardViews.backLink("Back to Applications");
        backButton.setOnAction(event -> show(null));

        Label heading = DashboardViews.heading(internshipTitle);
        Label subtitle = DashboardViews.bodyText("Application from " + studentName);

        VBox detailsCard = new VBox(14);
        detailsCard.getStyleClass().add("content-card");

        VBox applicantLine = DashboardViews.detailLine("Applicant", studentName);
        if (applicantLine.getChildren().size() > 1) {
            applicantLine.getChildren().get(1).getStyleClass().add("clickable-profile-link");
        }
        applicantLine.setCursor(Cursor.HAND);
        applicantLine.setOnMouseClicked(event -> openApplicantProfile(application, true));

        HBox metaRow = new HBox(
                32,
                applicantLine,
                DashboardViews.detailLine("Email", TextUtils.safe(application.getStudentEmail())),
                DashboardViews.detailLine("Submitted", TextUtils.formatDate(application.getApplicationDate())),
                DashboardViews.detailLine("Status", formatStatus(application.getStatus()))
        );
        detailsCard.getChildren().add(metaRow);

        String coverLetter = TextUtils.safe(application.getCoverLetter());
        if (!coverLetter.isEmpty()) {
            detailsCard.getChildren().add(DashboardViews.detailLine("Application Statement", coverLetter));
        }

        HBox actionBar = new HBox(10);
        actionBar.setAlignment(Pos.CENTER_LEFT);

        if (application.getStatus() == ApplicationStatus.NEW) {
            Button reviewBtn = DashboardViews.createButton("Mark Under Review", "secondary-action-button", 12);
            reviewBtn.setOnAction(event -> changeStatus(application, ApplicationStatus.UNDER_REVIEW, internshipTitle));
            actionBar.getChildren().add(reviewBtn);
        }

        if (application.getStatus() != ApplicationStatus.SHORTLISTED
                && application.getStatus() != ApplicationStatus.ACCEPTED) {
            Button shortlistBtn = DashboardViews.createButton("Shortlist", "secondary-action-button", 12);
            shortlistBtn.setOnAction(event -> changeStatus(application, ApplicationStatus.SHORTLISTED, internshipTitle));
            actionBar.getChildren().add(shortlistBtn);
        }

        if (application.getStatus() != ApplicationStatus.ACCEPTED) {
            Button acceptBtn = DashboardViews.primaryButton("Accept");
            acceptBtn.setOnAction(event -> changeStatus(application, ApplicationStatus.ACCEPTED, internshipTitle));
            actionBar.getChildren().add(acceptBtn);
        }

        if (application.getStatus() != ApplicationStatus.REJECTED) {
            Button rejectBtn = DashboardViews.createButton("Reject", "danger-outline-button", 12);
            rejectBtn.setOnAction(event -> changeStatus(application, ApplicationStatus.REJECTED, internshipTitle));
            actionBar.getChildren().add(rejectBtn);
        }

        Button profileBtn = DashboardViews.createButton("Student Profile", "secondary-action-button", 12);
        profileBtn.setOnAction(event -> openApplicantProfile(application, true));
        actionBar.getChildren().addAll(DashboardViews.createSpacer(), profileBtn);

        if (dashboard != null) {
            String orgEmail = context.organization == null ? "" : TextUtils.safe(context.organization.getEmail());
            String orgName = context.organization == null
                    ? "Organization"
                    : TextUtils.safeOrFallback(context.organization.getOrganizationName(), orgEmail);

            Button messageBtn = new Button();
            MessageRequestHelper.configureActionButton(
                    messageBtn,
                    orgEmail,
                    application.getStudentEmail(),
                    "Message Student"
            );
            messageBtn.setOnAction(event -> MessageRequestHelper.handleContactAction(
                    orgEmail,
                    orgName,
                    "ORGANIZATION",
                    application.getStudentEmail(),
                    studentName,
                    "STUDENT",
                    email -> dashboard.openMessagesWith(email),
                    () -> {
                        dashboard.refreshNotificationBadge();
                        showApplicationDetails(application);
                    }
            ));
            actionBar.getChildren().add(messageBtn);
        }

        detailsCard.getChildren().add(actionBar);
        context.pageContent.getChildren().addAll(backButton, heading, subtitle, detailsCard);
        context.scrollToTop();
    }

    private HBox buildApplicationCard(Application application) {
        Student student = context.findStudent(application.getStudentEmail());
        Internship internship = context.findInternship(application.getInternshipId());

        String studentName = resolveStudentName(student, application);
        String internshipTitle = internship == null
                ? "Internship"
                : TextUtils.safeOrFallback(internship.getTitle(), "Internship");

        Label avatar = new Label(TextUtils.extractInitials(studentName, "ST"));
        avatar.setFont(AppFonts.poppinsSemiBold(12));
        avatar.getStyleClass().add("review-avatar");
        avatar.setCursor(Cursor.HAND);
        avatar.setOnMouseClicked(event -> openApplicantProfile(application, false));

        Label nameLabel = new Label(studentName);
        nameLabel.setFont(AppFonts.cardTitle());
        nameLabel.getStyleClass().addAll("review-author", "clickable-profile-link");
        nameLabel.setCursor(Cursor.HAND);
        nameLabel.setOnMouseClicked(event -> openApplicantProfile(application, false));

        Label metaLabel = new Label(internshipTitle + "  •  Applied " + TextUtils.formatDate(application.getApplicationDate()));
        metaLabel.setFont(AppFonts.metaText());
        metaLabel.getStyleClass().add("body-text");

        VBox info = new VBox(2, nameLabel, metaLabel);
        HBox.setHgrow(info, Priority.ALWAYS);

        Label statusLabel = new Label(formatStatus(application.getStatus()));
        statusLabel.setFont(AppFonts.badgeText());
        statusLabel.getStyleClass().addAll("status-tag", statusStyleClass(application.getStatus()));

        Button viewButton = DashboardViews.textButton("View Details");
        viewButton.setOnAction(event -> showApplicationDetails(application));

        HBox card = new HBox(14, avatar, info, statusLabel, viewButton);
        card.setAlignment(Pos.CENTER_LEFT);
        card.getStyleClass().add("content-card");
        return card;
    }

    private void openApplicantProfile(Application application, boolean fromDetails) {
        if (application == null) {
            return;
        }
        String orgEmail = context != null && context.organization != null
                ? TextUtils.safe(context.organization.getEmail())
                : "";
        String orgName = context != null && context.organization != null
                ? TextUtils.safeOrFallback(context.organization.getOrganizationName(), orgEmail)
                : "Organization";
        ProfileDialogHelper.showStudentProfile(
                application.getStudentEmail(),
                orgEmail,
                orgName,
                "ORGANIZATION",
                dashboard == null ? null : dashboard::openMessagesWith,
                () -> {
                    if (dashboard != null) {
                        dashboard.refreshNotificationBadge();
                    }
                    if (fromDetails) {
                        showApplicationDetails(application);
                    }
                }
        );
    }

    private void changeStatus(Application application, ApplicationStatus newStatus, String internshipTitle) {
        try {
            ApplicationStorage.updateApplicationStatus(application.getApplicationId(), newStatus);
            application.setStatus(newStatus);
            context.loadData();

            String orgName = context.organization == null
                    ? "Organization"
                    : TextUtils.safeOrFallback(context.organization.getOrganizationName(), "Organization");

            NotificationStorage.create(
                    application.getStudentEmail(),
                    "STATUS",
                    "Application Status Updated",
                    orgName + " updated your application for \"" + internshipTitle + "\" to " + formatStatus(newStatus) + "."
            );

            if (dashboard != null) {
                dashboard.refreshNotificationBadge();
            }

            showApplicationDetails(application);
        } catch (IOException exception) {
            AlertUtils.showError("Application Error", "Update Failed", "Could not update the application status.");
        }
    }

    private List<Application> filterAndSortApplications() {
        List<Application> results = new ArrayList<>();
        if (context.applications == null) {
            return results;
        }
        String needle = TextUtils.safe(searchQuery).toLowerCase(Locale.ROOT);
        ApplicationStatus targetStatus = parseFilterStatus(selectedStatusFilter);

        for (Application application : context.applications) {
            if (targetStatus != null && application.getStatus() != targetStatus) {
                continue;
            }
            Internship internship = context.findInternship(application.getInternshipId());
            String internshipTitle = internship == null
                    ? "Internship"
                    : TextUtils.safeOrFallback(internship.getTitle(), "Internship");

            if (!ALL_INTERNSHIPS.equalsIgnoreCase(selectedInternshipFilter)
                    && !internshipTitle.equalsIgnoreCase(selectedInternshipFilter)) {
                continue;
            }

            Student student = context.findStudent(application.getStudentEmail());
            String studentName = resolveStudentName(student, application);
            if (!needle.isEmpty()) {
                String haystack = String.join(" ",
                        studentName,
                        TextUtils.safe(application.getStudentEmail()),
                        internshipTitle
                ).toLowerCase(Locale.ROOT);
                if (!haystack.contains(needle)) {
                    continue;
                }
            }
            results.add(application);
        }

        Comparator<Application> comparator = switch (TextUtils.safe(selectedSort)) {
            case "Oldest First" -> Comparator.comparing(
                    Application::getApplicationDate,
                    Comparator.nullsLast(Comparator.naturalOrder())
            );
            case "Applicant A-Z" -> Comparator.comparing(
                    (Application a) -> resolveStudentName(context.findStudent(a.getStudentEmail()), a)
                            .toLowerCase(Locale.ROOT)
            );
            case "Internship A-Z" -> Comparator.comparing(
                    (Application a) -> {
                        Internship i = context.findInternship(a.getInternshipId());
                        return TextUtils.safeOrFallback(i == null ? "" : i.getTitle(), "Internship")
                                .toLowerCase(Locale.ROOT);
                    }
            );
            default -> Comparator.comparing(
                    Application::getApplicationDate,
                    Comparator.nullsLast(Comparator.reverseOrder())
            );
        };
        results.sort(comparator);
        return results;
    }

    private Set<String> collectInternshipTitles() {
        Set<String> titles = new LinkedHashSet<>();
        titles.add(ALL_INTERNSHIPS);
        if (context.internships != null) {
            for (Internship internship : context.internships) {
                String title = TextUtils.safe(internship.getTitle());
                if (!title.isEmpty()) {
                    titles.add(title);
                }
            }
        }
        return titles;
    }

    private int countActiveFilters() {
        int count = 0;
        if (!ALL_STATUSES.equalsIgnoreCase(selectedStatusFilter)) count++;
        if (!ALL_INTERNSHIPS.equalsIgnoreCase(selectedInternshipFilter)) count++;
        return count;
    }

    private static String formatResultCount(int count) {
        return count + (count == 1 ? " application found" : " applications found");
    }

    private String resolveStudentName(Student student, Application application) {
        if (student == null) {
            return TextUtils.safeOrFallback(application.getStudentEmail(), "Student");
        }
        String fullName = (TextUtils.safe(student.getFirstName()) + " " + TextUtils.safe(student.getLastName())).trim();
        return TextUtils.safeOrFallback(fullName, application.getStudentEmail());
    }

    private static ApplicationStatus parseFilterStatus(String value) {
        if (value == null || value.equalsIgnoreCase(ALL_STATUSES)) {
            return null;
        }
        for (ApplicationStatus status : ApplicationStatus.values()) {
            if (formatStatus(status).equalsIgnoreCase(value)) {
                return status;
            }
        }
        return null;
    }

    private static String formatStatus(ApplicationStatus status) {
        if (status == null) {
            return "New";
        }
        String[] parts = status.name().toLowerCase().split("_");
        StringBuilder out = new StringBuilder();
        for (String part : parts) {
            if (!out.isEmpty()) {
                out.append(" ");
            }
            if (!part.isEmpty()) {
                out.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
            }
        }
        return out.toString();
    }

    private static String statusStyleClass(ApplicationStatus status) {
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
