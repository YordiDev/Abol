package com.abol.fxml.organization;

import com.abol.common.AppFonts;
import com.abol.common.MessageRequestHelper;
import com.abol.common.ProfileDialogHelper;
import com.abol.common.TextUtils;
import com.abol.fxml.organization.OrganizationFindStudentsController.StudentMatch;
import com.abol.model.Application;
import com.abol.model.ApplicationStatus;
import com.abol.model.Internship;
import com.abol.model.Student;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import javafx.geometry.Insets;
import javafx.scene.Cursor;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import static com.abol.common.DashboardViews.createLabel;
import static com.abol.common.DashboardViews.createLink;
import static com.abol.common.DashboardViews.createSpacer;
import static com.abol.fxml.organization.OrganizationViews.createSectionCard;
import static com.abol.fxml.organization.OrganizationViews.getInitials;

final class OrganizationOverviewCards {

    private OrganizationOverviewCards() {
    }

    static VBox createRecommendedStudentCard(
            OrganizationDashboardContext context,
            OrganizationDashboardController dashboard,
            StudentMatch match
    ) {
        VBox card = new VBox(12);
        card.getStyleClass().add("recommended-student-card");

        HBox header = new HBox(12);
        header.getStyleClass().add("recommended-student-header");
        header.setCursor(Cursor.HAND);
        header.setOnMouseClicked(event -> {
            event.consume();
            if (!event.isSynthesized()) {
                openRecommendedStudentProfile(context, dashboard, match);
            }
        });
        header.setOnTouchReleased(event -> {
            event.consume();
            openRecommendedStudentProfile(context, dashboard, match);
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
        details.getStyleClass().add("recommended-student-details");
        details.getChildren().addAll(name, university);
        header.getChildren().addAll(initials, details);

        HBox information = new HBox(12);
        information.getStyleClass().add("recommended-student-information");

        VBox fieldColumn = createStudentInfoColumn("Field Of Study", match.fieldOfStudy);
        VBox skillsColumn = createStudentInfoColumn("Matching Skills", String.join(", ", match.matchingSkills));

        fieldColumn.setMaxWidth(Double.MAX_VALUE);
        skillsColumn.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(fieldColumn, Priority.ALWAYS);
        HBox.setHgrow(skillsColumn, Priority.ALWAYS);
        information.getChildren().addAll(fieldColumn, skillsColumn);

        Separator actionsDivider = new Separator();
        actionsDivider.getStyleClass().add("recommended-actions-divider");

        Button viewProfile = createRecommendedActionButton("View Profile");
        viewProfile.setOnAction(event -> openRecommendedStudentProfile(context, dashboard, match));

        Button contact = createRecommendedActionButton("Contact");
        contact.setOnAction(event -> openRecommendedStudentContact(context, dashboard, match));

        HBox actions = new HBox();
        actions.getStyleClass().add("recommended-student-actions");
        actions.getChildren().addAll(viewProfile, createSpacer(), contact);

        card.getChildren().addAll(header, information, actionsDivider, actions);
        return card;
    }

    static VBox createRecentApplicationsSection(
            OrganizationDashboardContext context,
            OrganizationDashboardController dashboard,
            OrganizationApplicationsController applications
    ) {
        VBox section = createSectionCard();

        Label heading = createLabel("Recent Applications", "section-heading", 18, true);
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

        HBox header = new HBox(heading, createSpacer(), viewAll);
        header.getStyleClass().add("organization-section-header");

        VBox table = new VBox(0);
        table.getStyleClass().add("organization-applications-table");
        table.getChildren().add(createApplicationTableHeader());

        List<Application> recentApplications = new ArrayList<>(context.applications);
        recentApplications.sort(
                Comparator.comparing(
                        Application::getApplicationDate,
                        Comparator.nullsLast(Comparator.reverseOrder())
                )
        );

        int limit = Math.min(5, recentApplications.size());
        for (int i = 0; i < limit; i++) {
            table.getChildren().add(
                    createApplicationRow(context, dashboard, applications, recentApplications.get(i))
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
            emptyContainer.setPadding(new Insets(20));
            table.getChildren().add(emptyContainer);
        }

        VBox content = new VBox(table);
        content.getStyleClass().add("organization-section-content");
        section.getChildren().addAll(header, content);
        return section;
    }

    private static VBox createStudentInfoColumn(String title, String value) {
        VBox column = new VBox(5);
        column.getStyleClass().add("recommended-student-info-column");

        Label titleLabel = createLabel(title, "recommended-student-info-title", 11, false);
        Label valueLabel = createLabel(
                value == null || value.isBlank() ? "Not provided" : value,
                "recommended-student-info-value",
                12,
                true
        );
        valueLabel.setWrapText(true);

        column.getChildren().addAll(titleLabel, valueLabel);
        return column;
    }

    private static HBox createApplicationTableHeader() {
        HBox row = new HBox(10);
        row.getStyleClass().add("application-table-header");
        row.getChildren().addAll(
                createTableHeaderCell("Student", 2),
                createTableHeaderCell("Internship", 2),
                createTableHeaderCell("Date", 1),
                createTableHeaderCell("Status", 1),
                createTableHeaderCell("", 0.3)
        );
        return row;
    }

    private static HBox createApplicationRow(
            OrganizationDashboardContext context,
            OrganizationDashboardController dashboard,
            OrganizationApplicationsController applications,
            Application application
    ) {
        HBox row = new HBox(10);
        row.getStyleClass().add("application-table-row");

        Student student = context.findStudent(application.getStudentEmail());
        Internship internship = context.findInternship(application.getInternshipId());

        String studentName = student == null
                ? application.getStudentEmail()
                : student.getFirstName() + " " + student.getLastName();
        String internshipTitle = internship == null ? "Internship" : internship.getTitle();
        String date = TextUtils.formatDate(application.getApplicationDate());

        Label studentCell = createTableCell(studentName, 2);
        studentCell.getStyleClass().add("clickable-profile-link");
        studentCell.setCursor(Cursor.HAND);
        studentCell.setOnMouseClicked(event -> {
            event.consume();
            openApplicantProfile(context, dashboard, application.getStudentEmail());
        });

        row.getChildren().addAll(
                studentCell,
                createTableCell(internshipTitle, 2),
                createTableCell(date, 1),
                createApplicationStatus(application.getStatus()),
                createTableCell("›", 0.3)
        );
        row.setCursor(Cursor.HAND);
        row.setOnMouseClicked(event -> applications.showApplicationDetails(application));
        return row;
    }

    private static void openApplicantProfile(
            OrganizationDashboardContext context,
            OrganizationDashboardController dashboard,
            String studentEmail
    ) {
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

    private static Button createRecommendedActionButton(String text) {
        Button button = new Button(text);
        button.getStyleClass().addAll("text-button", "recommended-action-link");
        button.setFont(AppFonts.badgeText());
        button.setCursor(Cursor.HAND);
        return button;
    }

    private static void openRecommendedStudentProfile(
            OrganizationDashboardContext context,
            OrganizationDashboardController dashboard,
            StudentMatch match
    ) {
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

    private static void openRecommendedStudentContact(
            OrganizationDashboardContext context,
            OrganizationDashboardController dashboard,
            StudentMatch match
    ) {
        if (match == null || match.student == null) {
            return;
        }
        if (dashboard == null) {
            openRecommendedStudentProfile(context, null, match);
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

    private static Label createTableHeaderCell(String text, double grow) {
        Label label = createLabel(text, "application-table-header-cell", 12, true);
        label.setPrefWidth(grow * 110);
        label.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(label, Priority.ALWAYS);
        return label;
    }

    private static Label createTableCell(String text, double grow) {
        Label label = createLabel(text, "application-table-cell", 13, false);
        label.setWrapText(true);
        label.setPrefWidth(grow * 110);
        label.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(label, Priority.ALWAYS);
        return label;
    }

    private static HBox createApplicationStatus(ApplicationStatus status) {
        HBox container = new HBox(7);
        container.getStyleClass().add("application-status");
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
                    statusStyle = "application-status-under-review";
                }
                case SHORTLISTED -> {
                    statusText = "Shortlisted";
                    statusStyle = "application-status-shortlisted";
                }
                case ACCEPTED -> {
                    statusText = "Accepted";
                    statusStyle = "application-status-accepted";
                }
                case REJECTED -> {
                    statusText = "Rejected";
                    statusStyle = "application-status-rejected";
                }
            }
        }

        Label dot = new Label();
        dot.getStyleClass().addAll("application-status-dot", statusStyle);
        Label text = createLabel(statusText, "application-status-text", 12, true);

        container.getChildren().addAll(dot, text);
        return container;
    }
}
