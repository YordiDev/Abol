package com.abol.fxml.student;

import com.abol.common.AppFonts;
import com.abol.common.ProfileDialogHelper;
import com.abol.common.TextUtils;
import com.abol.model.Application;
import com.abol.model.ApplicationStatus;
import com.abol.model.Internship;
import com.abol.storage.ApplicationStorage;
import com.abol.storage.InternshipStorage;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import static com.abol.common.DashboardViews.bodyText;
import static com.abol.common.DashboardViews.heading;

public final class StudentApplicationsController {

    private static final Logger LOGGER = Logger.getLogger(StudentApplicationsController.class.getName());

    private StudentDashboardContext context;

    StudentApplicationsController(StudentDashboardContext context) {
        this.context = context;
    }

    void show() {
        if (context == null) {
            return;
        }
        context.clearPage();

        TableView<StudentApplicationRow> table = createApplicationsTable();
        table.setPrefHeight(460);

        context.pageContent.getChildren().addAll(
                new VBox(
                        4,
                        heading("My Applications"),
                        bodyText("Track the progress of your internship applications.")
                ),
                table
        );
    }

    static int countApplications(String studentEmail) {
        if (studentEmail == null || studentEmail.isBlank()) {
            return 0;
        }
        try {
            return ApplicationStorage.loadApplicationsByStudent(studentEmail).size();
        } catch (IOException exception) {
            LOGGER.log(Level.WARNING, "Failed to count applications for " + studentEmail, exception);
            return 0;
        }
    }

    TableView<StudentApplicationRow> createApplicationsTable() {
        return createApplicationsTable(0);
    }

    TableView<StudentApplicationRow> createApplicationsTable(int maxRows) {
        TableView<StudentApplicationRow> table = new TableView<>();

        Label tablePlaceholder = new Label("You have not submitted any applications yet.");
        tablePlaceholder.setFont(AppFonts.poppinsRegular(13));
        tablePlaceholder.getStyleClass().add("applications-placeholder");
        table.setPlaceholder(tablePlaceholder);

        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.getStyleClass().addAll("applications-table", "common-table");
        table.setPrefHeight(maxRows > 0 ? 290 : 460);

        table.getColumns().addAll(
                createTextColumn("Internship", "internship", false),
                createTextColumn("Organization", "organization", false),
                createTextColumn("Date Applied", "dateApplied", false),
                createTextColumn("Status", "status", true)
        );

        table.setItems(loadApplicationRows(maxRows));
        table.skinProperty().addListener((obs, oldSkin, newSkin) -> {
            if (newSkin != null) {
                Platform.runLater(() -> {
                    for (Node header : table.lookupAll(".column-header .label")) {
                        if (header instanceof Label label) {
                            label.setFont(AppFonts.metaStrong());
                        }
                    }
                });
            }
        });
        return table;
    }

    private ObservableList<StudentApplicationRow> loadApplicationRows(int maxRows) {
        ObservableList<StudentApplicationRow> rows = FXCollections.observableArrayList();
        if (context == null || context.currentStudent == null
                || TextUtils.safe(context.currentStudent.getEmail()).isEmpty()) {
            return rows;
        }

        String studentEmail = context.currentStudent.getEmail();
        try {
            List<Application> applications = new ArrayList<>(
                    ApplicationStorage.loadApplicationsByStudent(studentEmail)
            );
            applications.sort(Comparator.comparing(
                    Application::getApplicationDate,
                    Comparator.nullsLast(Comparator.reverseOrder())
            ));

            Map<String, Internship> internshipMap = loadInternshipMap();
            int limit = maxRows > 0
                    ? Math.min(maxRows, applications.size())
                    : applications.size();

            for (int i = 0; i < limit; i++) {
                Application application = applications.get(i);
                Internship internship = internshipMap.get(application.getInternshipId());

                String title = internship != null
                        ? TextUtils.safeOrFallback(internship.getTitle(), "Internship")
                        : "Internship";
                String organization = internship != null
                        ? TextUtils.safeOrFallback(internship.getOrganizationName(), "Organization")
                        : "Organization";
                String orgEmail = internship != null
                        ? TextUtils.safe(internship.getOrganizationEmail())
                        : "";

                rows.add(new StudentApplicationRow(
                        title,
                        organization,
                        orgEmail,
                        TextUtils.formatDate(application.getApplicationDate()),
                        formatStatus(application.getStatus())
                ));
            }
        } catch (IOException exception) {
            LOGGER.log(Level.WARNING, "Failed to load student application rows", exception);
            return rows;
        }

        return rows;
    }

    private Map<String, Internship> loadInternshipMap() {
        Map<String, Internship> map = new HashMap<>();
        try {
            for (Internship internship : InternshipStorage.loadInternships()) {
                if (internship != null && internship.getInternshipId() != null) {
                    map.put(internship.getInternshipId(), internship);
                }
            }
        } catch (IOException exception) {
            LOGGER.log(Level.WARNING, "Failed to load internships map", exception);
        }
        return map;
    }

    private TableColumn<StudentApplicationRow, String> createTextColumn(
            String title,
            String propertyName,
            boolean isStatusColumn
    ) {
        TableColumn<StudentApplicationRow, String> column = new TableColumn<>(title);
        column.setCellValueFactory(new PropertyValueFactory<>(propertyName));
        column.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                getStyleClass().removeAll("applications-cell", "clickable-profile-link");
                setCursor(Cursor.DEFAULT);
                setOnMouseClicked(null);

                if (empty || item == null) {
                    setText(null);
                    setGraphic(null);
                    return;
                }

                if (isStatusColumn) {
                    setText(null);
                    setGraphic(buildStatusBadge(item));
                } else {
                    setGraphic(null);
                    setText(item);
                    setFont(AppFonts.description());
                    getStyleClass().add("applications-cell");
                    if ("organization".equals(propertyName)) {
                        StudentApplicationRow row = getTableRow() == null ? null : getTableRow().getItem();
                        if (row != null && !TextUtils.safe(row.getOrganizationEmail()).isEmpty()) {
                            getStyleClass().add("clickable-profile-link");
                            setCursor(Cursor.HAND);
                            setOnMouseClicked(event -> openOrganizationProfile(row.getOrganizationEmail()));
                        }
                    }
                }
            }
        });
        return column;
    }

    private HBox buildStatusBadge(String statusText) {
        Label dot = new Label();
        dot.getStyleClass().addAll("application-status-dot", statusDotStyleClass(statusText));

        Label text = new Label(statusText);
        text.setFont(AppFonts.metaStrong());
        text.getStyleClass().add("application-status-text");

        HBox box = new HBox(7, dot, text);
        box.setAlignment(Pos.CENTER_LEFT);
        box.getStyleClass().add("application-status");
        return box;
    }

    private void openOrganizationProfile(String organizationEmail) {
        if (context == null || TextUtils.safe(organizationEmail).isEmpty()) {
            return;
        }
        String studentEmail = context.currentStudent == null
                ? ""
                : TextUtils.safe(context.currentStudent.getEmail());
        ProfileDialogHelper.showOrganizationProfile(
                organizationEmail,
                studentEmail,
                context.currentStudentName(),
                "STUDENT",
                context.openMessagesHandler,
                context.notificationRefresher
        );
    }

    private String formatStatus(ApplicationStatus status) {
        if (status == null) {
            return "New";
        }
        return switch (status) {
            case NEW -> "New";
            case UNDER_REVIEW -> "Under Review";
            case SHORTLISTED -> "Shortlisted";
            case ACCEPTED -> "Accepted";
            case REJECTED -> "Rejected";
        };
    }

    private String statusDotStyleClass(String statusText) {
        return switch (statusText) {
            case "Accepted" -> "application-status-accepted";
            case "Shortlisted" -> "application-status-shortlisted";
            case "Under Review" -> "application-status-under-review";
            case "Rejected" -> "application-status-rejected";
            default -> "application-status-new";
        };
    }
}
