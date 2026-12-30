package com.abol.fxml.organization;

import com.abol.common.AppFonts;
import com.abol.common.MessageRequestHelper;
import com.abol.common.ProfileDialogHelper;
import com.abol.common.TextUtils;
import com.abol.model.Application;
import com.abol.model.ApplicationStatus;
import com.abol.model.Internship;
import com.abol.model.Student;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.Separator;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;

import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;
import org.kordamp.ikonli.javafx.FontIcon;

import static com.abol.fxml.organization.OrganizationViews.*;

import com.abol.fxml.organization.OrganizationFindStudentsController.StudentMatch;

// Dashboard landing page.
public final class OrganizationOverviewController {

    private  OrganizationDashboardContext context;
    private  OrganizationDashboardController dashboard;
    private  OrganizationFindStudentsController findStudents;
    private  OrganizationApplicationsController applications;

    private Internship selectedInternship;

    /**
     * Public no-arg constructor for Scene Builder and FXMLLoader.
     */
    public OrganizationOverviewController() {
    }

    OrganizationOverviewController(
            OrganizationDashboardContext context,
            OrganizationDashboardController dashboard,
            OrganizationFindStudentsController findStudents,
            OrganizationApplicationsController applications
    ) {
        this.context = context;
        this.dashboard = dashboard;
        this.findStudents = findStudents;
        this.applications = applications;
    }


    // ========================================
    // SHOW DASHBOARD
    // ========================================

    void show() {

        context.pageContent.getChildren().clear();

        if (!context.pageContent.getStyleClass().contains(
                "organization-dashboard-content"
        )) {

            context.pageContent.getStyleClass().add(
                    "organization-dashboard-content"
            );
        }

        context.pageContent.getChildren().addAll(
                createWelcomeSection(),
                createStatisticsSection(),
                createDashboardSections(),
                createRecentApplicationsSection()
        );

        context.scrollToTop();
    }


    // ========================================
    // WELCOME SECTION
    // ========================================

    private VBox createWelcomeSection() {

        VBox section = new VBox();

        section.getStyleClass().addAll(
                "organization-welcome-section",
                "hero-banner"
        );

        VBox textContent = new VBox(8);

        Label heading = createLabel(
                "Welcome Back!",
                "hero-heading",
                26,
                true
        );

        Label description = createLabel(
                "Manage your internships, review applicants, "
                + "and discover talented students for your organization.",
                "hero-description",
                13,
                false
        );

        description.setWrapText(true);
        description.setMaxWidth(Double.MAX_VALUE);

        textContent.getChildren().addAll(
                heading,
                description
        );

        Button postButton = createButton(
                "+  Post Internship",
                "primary-button",
                13
        );

        postButton.setOnAction(
                event -> dashboard.showCreateInternship()
        );

        HBox content = new HBox(20);

        content.setAlignment(Pos.CENTER_LEFT);

        HBox.setHgrow(
                textContent,
                Priority.ALWAYS
        );

        content.getChildren().addAll(
                textContent,
                postButton
        );

        section.getChildren().add(content);

        return section;
    }


    // ========================================
    // DASHBOARD STATISTICS SECTION
    // ========================================

    private GridPane createStatisticsSection() {

        GridPane grid = new GridPane();

        grid.getStyleClass().add(
                "organization-stats-grid"
        );

        grid.setHgap(18);
        grid.setVgap(18);

        addEqualColumns(grid, 2);

        int totalApplications =
                context.applications.size();

        int newApplications =
                countApplications(ApplicationStatus.NEW);

        int activeInternships = 0;

        for (Internship internship : context.internships) {

            if ("ACTIVE".equalsIgnoreCase(
                    internship.getStatus()
            )) {
                activeInternships++;
            }
        }

        int recommendedStudents =
                findStudents.getAllRecommendedStudents().size();

        VBox totalCard = createStatisticCard(
                "Total Applications",
                String.valueOf(totalApplications),
                "All applications received",
                "applications",
                FontAwesomeSolid.FILE_ALT,
                "stat-icon-blue"
        );

        VBox newCard = createStatisticCard(
                "New Applicants",
                String.valueOf(newApplications),
                "Applications awaiting review",
                "new",
                FontAwesomeSolid.USERS,
                "stat-icon-cyan"
        );

        VBox internshipCard = createStatisticCard(
                "Active Internships",
                String.valueOf(activeInternships),
                "Currently published internships",
                "internships",
                FontAwesomeSolid.BRIEFCASE,
                "stat-icon-purple"
        );

        VBox studentCard = createStatisticCard(
                "Recommended Students",
                String.valueOf(recommendedStudents),
                "Students matching your requirements",
                "students",
                FontAwesomeSolid.USER_CHECK,
                "stat-icon-green"
        );

        grid.add(totalCard, 0, 0);
        grid.add(newCard, 1, 0);
        grid.add(internshipCard, 0, 1);
        grid.add(studentCard, 1, 1);

        return grid;
    }


    // ========================================
    // CREATE STATISTIC CARD
    // ========================================

    private VBox createStatisticCard(
            String title,
            String number,
            String description,
            String destination,
            FontAwesomeSolid iconCode,
            String iconStyle
    ) {

        VBox card = new VBox(12);

        card.getStyleClass().addAll(
                "stat-card",
                "organization-stat-card"
        );

        card.setAlignment(Pos.CENTER_LEFT);
        card.setMinHeight(150);
        card.setPrefHeight(150);
        card.setMaxHeight(150);
        card.setMaxWidth(Double.MAX_VALUE);

        FontIcon icon = new FontIcon(iconCode);
        icon.setIconSize(19);

        icon.getStyleClass().add(
                "organization-stat-icon"
        );

        StackPane iconContainer = new StackPane(icon);

        iconContainer.getStyleClass().addAll(
                "organization-stat-icon-container",
                iconStyle
        );

        iconContainer.setMinSize(42, 42);
        iconContainer.setPrefSize(42, 42);
        iconContainer.setMaxSize(42, 42);

        HBox topRow = new HBox();

        topRow.setAlignment(Pos.CENTER_LEFT);

        Label arrow = new Label("↗");
        arrow.setFont(com.abol.common.AppFonts.poppinsSemiBold(16));

        arrow.getStyleClass().add(
                "organization-stat-arrow"
        );

        Region spacer = new Region();

        HBox.setHgrow(
                spacer,
                Priority.ALWAYS
        );

        topRow.getChildren().addAll(
                iconContainer,
                spacer,
                arrow
        );

        Label numberLabel = createLabel(
                number,
                "stat-number",
                26,
                true
        );

        Label titleLabel = createLabel(
                title,
                "stat-title",
                13,
                true
        );

        card.getChildren().addAll(
                topRow,
                numberLabel,
                titleLabel
        );

        card.setCursor(Cursor.HAND);

        card.setOnMouseClicked(event -> {

            switch (destination) {

                case "applications" -> {
                    dashboard.showApplications(null);
                }

                case "new" -> {
                    dashboard.showApplications(ApplicationStatus.NEW);
                }

                case "internships" -> dashboard.showManageInternships();

                case "students" -> dashboard.showFindStudents(
                        OrganizationFindStudentsController.SCOPE_RECOMMENDED_MATCHES
                );
            }
        });

        return card;
    }


    // ========================================
    // DASHBOARD CONTENT SECTIONS
    // ========================================

    private HBox createDashboardSections() {

        HBox sections = new HBox(20);

        sections.getStyleClass().add(
                "organization-dashboard-sections"
        );

        VBox recruitmentSection =
                createRecruitmentSection();

        VBox recommendedSection =
                createRecommendedSection();

        recruitmentSection.setMinWidth(0);
        recommendedSection.setMinWidth(0);

        HBox.setHgrow(recruitmentSection, Priority.ALWAYS);
        HBox.setHgrow(recommendedSection, Priority.ALWAYS);

        recruitmentSection.prefWidthProperty().bind(
                sections.widthProperty().subtract(20).divide(2)
        );

        recommendedSection.prefWidthProperty().bind(
                sections.widthProperty().subtract(20).divide(2)
        );

        sections.getChildren().addAll(
                recruitmentSection,
                recommendedSection
        );

        return sections;
    }


    // ========================================
    // RECRUITMENT OVERVIEW
    // ========================================

    private VBox createRecruitmentSection() {

        VBox section = createSectionCard();

        section.setFillWidth(true);

        Label heading = createLabel(
                "Recruitment Overview",
                "section-heading",
                18,
                true
        );

        GridPane statusGrid = new GridPane();

        statusGrid.getStyleClass().add(
                "recruitment-status-grid"
        );

        statusGrid.setHgap(12);
        statusGrid.setVgap(12);

        addEqualColumns(statusGrid, 2);

        addRecruitmentStatus(
                statusGrid,
                "New",
                ApplicationStatus.NEW,
                "recruitment-new",
                0,
                0
        );

        addRecruitmentStatus(
                statusGrid,
                "Under Review",
                ApplicationStatus.UNDER_REVIEW,
                "recruitment-under-review",
                1,
                0
        );

        addRecruitmentStatus(
                statusGrid,
                "Shortlisted",
                ApplicationStatus.SHORTLISTED,
                "recruitment-shortlisted",
                0,
                1
        );

        addRecruitmentStatus(
                statusGrid,
                "Accepted",
                ApplicationStatus.ACCEPTED,
                "recruitment-accepted",
                1,
                1
        );

        Separator viewAllDivider = new Separator();

        viewAllDivider.getStyleClass().add(
                "recommended-view-all-divider"
        );

        Label viewAll = createLink(
                "View All Applications"
        );

        viewAll.setOnMouseClicked(event -> {
            event.consume();
            if (!event.isSynthesized()) {
                dashboard.showApplications(null);
            }
        });
        viewAll.setOnTouchReleased(event -> {
            event.consume();
            dashboard.showApplications(null);
        });

        Region spacer = new Region();

        VBox.setVgrow(spacer, Priority.ALWAYS);

        VBox content = new VBox(
                14,
                statusGrid,
                spacer,
                viewAllDivider,
                viewAll
        );

        content.getStyleClass().add(
                "organization-section-content"
        );

        VBox.setVgrow(content, Priority.ALWAYS);

        section.getChildren().addAll(
                heading,
                content
        );

        return section;
    }


    // ========================================
    // ADD RECRUITMENT STATUS CARD
    // ========================================

    private void addRecruitmentStatus(
            GridPane grid,
            String title,
            ApplicationStatus status,
            String styleClass,
            int column,
            int row
    ) {

        VBox card = new VBox(7);

        card.getStyleClass().addAll(
                "recruitment-status-card",
                styleClass
        );

        Label number = createLabel(
                String.valueOf(countApplications(status)),
                "recruitment-status-number",
                22,
                true
        );

        Label name = createLabel(
                title,
                "recruitment-status-label",
                12,
                true
        );

        card.getChildren().addAll(
                number,
                name
        );

        card.setMaxWidth(Double.MAX_VALUE);
        card.setCursor(Cursor.HAND);

        card.setOnMouseClicked(event -> {
            dashboard.showApplications(status);
        });

        grid.add(card, column, row);
    }


    // ========================================
    // COUNT APPLICATIONS
    // ========================================

    private int countApplications(ApplicationStatus status) {

        int count = 0;

        for (Application application : context.applications) {

            if (application.getStatus() == status) {
                count++;
            }
        }

        return count;
    }


    // ========================================
    // RECOMMENDED STUDENTS SECTION
    // ========================================

    private VBox createRecommendedSection() {

        VBox section = createSectionCard();

        Label heading = createLabel(
                "Recommended Students",
                "section-heading",
                18,
                true
        );

        ComboBox<Internship> internshipComboBox =
                createInternshipComboBox();

        Label selectorLabel = createLabel(
                "Select Internship",
                "common-label",
                13,
                true
        );

        VBox selector = new VBox(
                7,
                selectorLabel,
                internshipComboBox
        );

        selector.getStyleClass().add(
                "recommended-internship-selector"
        );

        VBox studentContainer = new VBox();

        studentContainer.setFillWidth(true);

        internshipComboBox.valueProperty().addListener(
                (observable, oldValue, newValue) -> {

                    selectedInternship = newValue;

                    updateRecommendedStudent(
                            studentContainer,
                            newValue
                    );
                }
        );

        if (!internshipComboBox.getItems().isEmpty()) {

            selectedInternship =
                    internshipComboBox.getItems().get(0);

            internshipComboBox.setValue(selectedInternship);

            updateRecommendedStudent(
                    studentContainer,
                    selectedInternship
            );

        } else {

            studentContainer.getChildren().add(
                    createLabel(
                            "Post an active internship to see "
                            + "recommended students.",
                            "body-text",
                            13,
                            false
                    )
            );
        }

        Separator viewAllDivider = new Separator();

        viewAllDivider.getStyleClass().add(
                "recommended-view-all-divider"
        );

        Label viewAll = createLink(
                "View All Recommended Students"
        );

        viewAll.setOnMouseClicked(event -> {
            event.consume();
            if (!event.isSynthesized()) {
                dashboard.showFindStudents(
                        OrganizationFindStudentsController.SCOPE_RECOMMENDED_MATCHES
                );
            }
        });
        viewAll.setOnTouchReleased(event -> {
            event.consume();
            dashboard.showFindStudents(
                    OrganizationFindStudentsController.SCOPE_RECOMMENDED_MATCHES
            );
        });

        VBox content = new VBox(
                14,
                selector,
                studentContainer,
                viewAllDivider,
                viewAll
        );

        content.getStyleClass().add(
                "organization-section-content"
        );

        section.getChildren().addAll(
                heading,
                content
        );

        return section;
    }


    // ========================================
    // CREATE INTERNSHIP COMBO BOX
    // ========================================

    private ComboBox<Internship> createInternshipComboBox() {

        ComboBox<Internship> comboBox = new ComboBox<>();

        comboBox.setEditable(false);

        comboBox.getStyleClass().addAll(
                "common-combo",
                "recommended-internship-combo"
        );

        List<Internship> activeInternships =
                new ArrayList<>();

        for (Internship internship : context.internships) {

            if ("ACTIVE".equalsIgnoreCase(
                    internship.getStatus()
            )) {
                activeInternships.add(internship);
            }
        }

        comboBox.getItems().setAll(activeInternships);

        comboBox.setPromptText(
                "Select an active internship"
        );

        comboBox.setMaxWidth(Double.MAX_VALUE);

        comboBox.setConverter(new StringConverter<>() {

            @Override
            public String toString(Internship internship) {
                return internship == null
                        ? ""
                        : internship.getTitle();
            }

            @Override
            public Internship fromString(String text) {
                return null;
            }
        });

        comboBox.setCellFactory(listView -> new ListCell<>() {

            @Override
            protected void updateItem(
                    Internship internship,
                    boolean empty
            ) {

                super.updateItem(internship, empty);

                setText(
                        empty || internship == null
                                ? null
                                : internship.getTitle()
                );

                setFont(AppFonts.inputText());
            }
        });

        comboBox.setButtonCell(new ListCell<>() {

            @Override
            protected void updateItem(
                    Internship internship,
                    boolean empty
            ) {

                super.updateItem(internship, empty);

                setText(
                        empty || internship == null
                                ? comboBox.getPromptText()
                                : internship.getTitle()
                );

                setFont(AppFonts.inputText());
            }
        });

        return comboBox;
    }


    // ========================================
    // UPDATE RECOMMENDED STUDENT
    // ========================================

    private void updateRecommendedStudent(
            VBox container,
            Internship internship
    ) {

        container.getChildren().clear();

        if (internship == null) {
            return;
        }

        List<StudentMatch> matches =
                findStudents.getRecommendedStudents(internship);

        if (matches.isEmpty()) {

            container.getChildren().add(
                    createLabel(
                            "No students currently match this internship.",
                            "body-text",
                            13,
                            false
                    )
            );

            return;
        }

        StudentMatch bestMatch = matches.get(0);

        container.getChildren().add(
                createRecommendedStudentCard(bestMatch)
        );
    }


    // ========================================
    // CREATE RECOMMENDED STUDENT CARD
    // ========================================

    private VBox createRecommendedStudentCard(
            StudentMatch match
    ) {

        VBox card = new VBox(12);

        card.getStyleClass().add(
                "recommended-student-card"
        );

        HBox header = new HBox(12);

        header.getStyleClass().add(
                "recommended-student-header"
        );

        header.setCursor(Cursor.HAND);
        header.setOnMouseClicked(event -> {
            event.consume();
            if (!event.isSynthesized()) {
                openRecommendedStudentProfile(match);
            }
        });
        header.setOnTouchReleased(event -> {
            event.consume();
            openRecommendedStudentProfile(match);
        });

        Label initials = createLabel(
                getInitials(match.fullName),
                "recommended-student-avatar",
                14,
                true
        );

        Label name = createLabel(
                match.fullName,
                "recommended-student-name",
                15,
                true
        );
        name.getStyleClass().add("clickable-profile-link");

        Label university = createLabel(
                match.university,
                "recommended-student-university",
                12,
                false
        );

        VBox details = new VBox(4);

        details.getStyleClass().add(
                "recommended-student-details"
        );

        details.getChildren().addAll(
                name,
                university
        );

        header.getChildren().addAll(
                initials,
                details
        );

        HBox information = new HBox(12);

        information.getStyleClass().add(
                "recommended-student-information"
        );

        VBox fieldColumn = createStudentInfoColumn(
                "Field Of Study",
                match.fieldOfStudy
        );

        VBox skillsColumn = createStudentInfoColumn(
                "Matching Skills",
                String.join(", ", match.matchingSkills)
        );

        fieldColumn.setMaxWidth(Double.MAX_VALUE);
        skillsColumn.setMaxWidth(Double.MAX_VALUE);

        HBox.setHgrow(fieldColumn, Priority.ALWAYS);
        HBox.setHgrow(skillsColumn, Priority.ALWAYS);

        information.getChildren().addAll(
                fieldColumn,
                skillsColumn
        );

        Separator actionsDivider = new Separator();

        actionsDivider.getStyleClass().add(
                "recommended-actions-divider"
        );

        Button viewProfile = createRecommendedActionButton("View Profile");
        viewProfile.setOnAction(event -> openRecommendedStudentProfile(match));

        Button contact = createRecommendedActionButton("Contact");
        contact.setOnAction(event -> openRecommendedStudentContact(match));

        HBox actions = new HBox();

        actions.getStyleClass().add(
                "recommended-student-actions"
        );

        actions.getChildren().addAll(
                viewProfile,
                createSpacer(),
                contact
        );

        card.getChildren().addAll(
                header,
                information,
                actionsDivider,
                actions
        );

        return card;
    }


    // ========================================
    // CREATE STUDENT INFORMATION COLUMN
    // ========================================

    private VBox createStudentInfoColumn(
            String title,
            String value
    ) {

        VBox column = new VBox(5);

        column.getStyleClass().add(
                "recommended-student-info-column"
        );

        Label titleLabel = createLabel(
                title,
                "recommended-student-info-title",
                11,
                false
        );

        Label valueLabel = createLabel(
                value == null || value.isBlank()
                        ? "Not provided"
                        : value,
                "recommended-student-info-value",
                12,
                true
        );

        valueLabel.setWrapText(true);

        column.getChildren().addAll(
                titleLabel,
                valueLabel
        );

        return column;
    }


    // ========================================
    // RECENT APPLICATIONS SECTION
    // ========================================

    private VBox createRecentApplicationsSection() {

        VBox section = createSectionCard();

        Label heading = createLabel(
                "Recent Applications",
                "section-heading",
                18,
                true
        );

        Label viewAll = createLink("View All");

        viewAll.setOnMouseClicked(event -> {
            event.consume();
            if (!event.isSynthesized()) {
                dashboard.showApplications(null);
            }
        });
        viewAll.setOnTouchReleased(event -> {
            event.consume();
            dashboard.showApplications(null);
        });

        HBox header = new HBox(
                heading,
                createSpacer(),
                viewAll
        );

        header.getStyleClass().add(
                "organization-section-header"
        );

        VBox table = new VBox(0);

        table.getStyleClass().add(
                "organization-applications-table"
        );

        table.getChildren().add(
                createApplicationTableHeader()
        );

        List<Application> recentApplications =
                new ArrayList<>(context.applications);

        recentApplications.sort(
                Comparator.comparing(
                        Application::getApplicationDate,
                        Comparator.nullsLast(
                                Comparator.reverseOrder()
                        )
                )
        );

        int limit = Math.min(5, recentApplications.size());

        for (int i = 0; i < limit; i++) {

            table.getChildren().add(
                    createApplicationRow(
                            recentApplications.get(i)
                    )
            );
        }

        if (recentApplications.isEmpty()) {

            Label emptyMessage = createLabel(
                    "No applications have been received yet.",
                    "body-text",
                    13,
                    false
            );

            VBox emptyContainer = new VBox(emptyMessage);

            emptyContainer.setPadding(
                    new Insets(20)
            );

            table.getChildren().add(emptyContainer);
        }

        VBox content = new VBox(table);

        content.getStyleClass().add(
                "organization-section-content"
        );

        section.getChildren().addAll(
                header,
                content
        );

        return section;
    }


    // ========================================
    // APPLICATION TABLE HEADER
    // ========================================

    private HBox createApplicationTableHeader() {

        HBox row = new HBox(10);

        row.getStyleClass().add(
                "application-table-header"
        );

        row.getChildren().addAll(
                createTableHeaderCell("Student", 2),
                createTableHeaderCell("Internship", 2),
                createTableHeaderCell("Date", 1),
                createTableHeaderCell("Status", 1),
                createTableHeaderCell("", 0.3)
        );

        return row;
    }


    // ========================================
    // APPLICATION TABLE ROW
    // ========================================

    private HBox createApplicationRow(
            Application application
    ) {

        HBox row = new HBox(10);

        row.getStyleClass().add(
                "application-table-row"
        );

        Student student = context.findStudent(
                application.getStudentEmail()
        );

        Internship internship = context.findInternship(
                application.getInternshipId()
        );

        String studentName = student == null
                ? application.getStudentEmail()
                : student.getFirstName() + " "
                + student.getLastName();

        String internshipTitle = internship == null
                ? "Internship"
                : internship.getTitle();

        String date = application.getApplicationDate() == null
                ? "-"
                : application.getApplicationDate().format(
                        DateTimeFormatter.ofPattern("dd MMM yyyy")
                );

        Label studentCell = createTableCell(studentName, 2);
        studentCell.getStyleClass().add("clickable-profile-link");
        studentCell.setCursor(Cursor.HAND);
        studentCell.setOnMouseClicked(event -> {
            event.consume();
            openApplicantProfile(application.getStudentEmail());
        });

        row.getChildren().addAll(
                studentCell,
                createTableCell(internshipTitle, 2),
                createTableCell(date, 1),
                createApplicationStatus(application.getStatus()),
                createTableCell("›", 0.3)
        );

        row.setCursor(Cursor.HAND);

        row.setOnMouseClicked(
                event -> applications.showApplicationDetails(application)
        );

        return row;
    }

    private void openApplicantProfile(String studentEmail) {
        if (TextUtils.safe(studentEmail).isEmpty()) {
            return;
        }
        String orgEmail = context != null && context.organization != null
                ? TextUtils.safe(context.organization.getEmail())
                : "";
        String orgName = context != null && context.organization != null
                ? TextUtils.safeOrFallback(context.organization.getOrganizationName(), orgEmail)
                : "Organization";
        ProfileDialogHelper.showStudentProfile(
                studentEmail,
                orgEmail,
                orgName,
                "ORGANIZATION",
                dashboard == null ? null : dashboard::openMessagesWith,
                dashboard == null ? null : dashboard::refreshNotificationBadge
        );
    }

    private Button createRecommendedActionButton(String text) {
        Button button = new Button(text);
        button.getStyleClass().addAll("text-button", "recommended-action-link");
        button.setFont(AppFonts.badgeText());
        button.setCursor(Cursor.HAND);
        return button;
    }

    private void openRecommendedStudentProfile(StudentMatch match) {
        if (match == null || match.student == null) {
            return;
        }
        String orgEmail = context != null && context.organization != null
                ? TextUtils.safe(context.organization.getEmail())
                : "";
        String orgName = context != null && context.organization != null
                ? TextUtils.safeOrFallback(context.organization.getOrganizationName(), orgEmail)
                : "Organization";
        ProfileDialogHelper.showStudentProfile(
                match.student.getEmail(),
                orgEmail,
                orgName,
                "ORGANIZATION",
                match.matchingSkills,
                dashboard == null ? null : dashboard::openMessagesWith,
                dashboard == null ? null : dashboard::refreshNotificationBadge
        );
    }

    private void openRecommendedStudentContact(StudentMatch match) {
        if (match == null || match.student == null) {
            return;
        }
        if (dashboard == null) {
            openRecommendedStudentProfile(match);
            return;
        }
        String orgEmail = context != null && context.organization != null
                ? TextUtils.safe(context.organization.getEmail())
                : "";
        String orgName = context != null && context.organization != null
                ? TextUtils.safeOrFallback(context.organization.getOrganizationName(), orgEmail)
                : "Organization";
        MessageRequestHelper.handleContactAction(
                orgEmail,
                orgName,
                "ORGANIZATION",
                match.student.getEmail(),
                match.fullName,
                "STUDENT",
                dashboard::openMessagesWith,
                dashboard::refreshNotificationBadge
        );
    }


    // ========================================
    // CREATE TABLE CELL
    // ========================================

    private Label createTableHeaderCell(
            String text,
            double grow
    ) {

        Label label = createLabel(
                text,
                "application-table-header-cell",
                12,
                true
        );

        label.setPrefWidth(grow * 110);
        label.setMaxWidth(Double.MAX_VALUE);

        HBox.setHgrow(label, Priority.ALWAYS);

        return label;
    }

    private Label createTableCell(
            String text,
            double grow
    ) {

        Label label = createLabel(
                text,
                "application-table-cell",
                13,
                false
        );

        label.setWrapText(true);
        label.setPrefWidth(grow * 110);
        label.setMaxWidth(Double.MAX_VALUE);

        HBox.setHgrow(label, Priority.ALWAYS);

        return label;
    }


    // ========================================
    // CREATE APPLICATION STATUS
    // ========================================

    private HBox createApplicationStatus(
            ApplicationStatus status
    ) {

        HBox container = new HBox(7);

        container.getStyleClass().add(
                "application-status"
        );
        container.setPrefWidth(110);
        container.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(container, Priority.ALWAYS);

        String statusText = "New";

        String statusStyle = "application-status-new";

        if (status != null) {

            switch (status) {

                case NEW -> {
                    statusText = "New";
                    statusStyle = "application-status-new";
                }

                case UNDER_REVIEW -> {
                    statusText = "Under Review";
                    statusStyle =
                            "application-status-under-review";
                }

                case SHORTLISTED -> {
                    statusText = "Shortlisted";
                    statusStyle =
                            "application-status-shortlisted";
                }

                case ACCEPTED -> {
                    statusText = "Accepted";
                    statusStyle =
                            "application-status-accepted";
                }

                case REJECTED -> {
                    statusText = "Rejected";
                    statusStyle = "application-status-rejected";
                }
            }
        }

        Label dot = new Label();

        dot.getStyleClass().addAll(
                "application-status-dot",
                statusStyle
        );

        Label text = createLabel(
                statusText,
                "application-status-text",
                12,
                true
        );

        container.getChildren().addAll(
                dot,
                text
        );

        return container;
    }
}

