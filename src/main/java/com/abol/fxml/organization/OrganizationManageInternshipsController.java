package com.abol.fxml.organization;

import com.abol.common.AlertUtils;
import com.abol.common.FilterBarHelper;
import com.abol.common.InternshipFilterUtils;
import com.abol.common.PaginationUtils;
import com.abol.common.TextUtils;
import com.abol.model.Application;
import com.abol.model.Internship;
import com.abol.storage.InternshipStorage;

import java.io.IOException;
import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;
import org.kordamp.ikonli.javafx.FontIcon;

import static com.abol.common.DashboardViews.addEqualColumns;
import static com.abol.common.DashboardViews.createButton;
import static com.abol.common.DashboardViews.createLabel;
import static com.abol.common.DashboardViews.createSpacer;
import static com.abol.fxml.organization.OrganizationInternshipForm.*;

public final class OrganizationManageInternshipsController {

    private static final Logger LOGGER = Logger.getLogger(OrganizationManageInternshipsController.class.getName());
    private static final String ALL = "All";
    private static final int INTERNSHIPS_PER_PAGE = 10;

    private OrganizationDashboardContext context;
    private OrganizationDashboardController dashboard;

    private boolean filtersExpanded = false;
    private String internshipStatusFilter = ALL;
    private String internshipCategoryFilter = ALL;
    private String internshipArrangementFilter = ALL;
    private String internshipSearchText = "";
    private String internshipSortOption = "Newest First";
    private int internshipCurrentPage = 1;

    private Label internshipCountLabel;
    private VBox internshipCardsContainer;

    OrganizationManageInternshipsController(
            OrganizationDashboardContext context,
            OrganizationDashboardController dashboard
    ) {
        this.context = context;
        this.dashboard = dashboard;
    }

    void show() {
        show(ALL);
    }

    void show(String initialStatusFilter) {
        internshipStatusFilter = TextUtils.safeOrFallback(initialStatusFilter, ALL);
        internshipCategoryFilter = ALL;
        internshipArrangementFilter = ALL;
        internshipSearchText = "";
        internshipSortOption = "Newest First";
        internshipCurrentPage = 1;

        context.pageContent.getChildren().clear();

        Label heading = createLabel(
                "Manage Internships",
                "page-heading",
                26,
                true
        );

        Label description = createLabel(
                "Manage your organization's internship postings.",
                "body-text",
                13,
                false
        );

        Button postButton = createButton(
                "+  Post Internship",
                "primary-button",
                13
        );
        postButton.setOnAction(event -> dashboard.showCreateInternship());

        VBox headingText = new VBox(6, heading, description);
        HBox headingRow = new HBox(15, headingText, createSpacer(), postButton);
        headingRow.setAlignment(Pos.CENTER_LEFT);

        GridPane statistics = createInternshipStatistics();

        FilterBarHelper.SearchBox search = FilterBarHelper.createSearchBox(
                "Search internships by title, category, skills, or location...",
                internshipSearchText
        );
        Button filterBtn = FilterBarHelper.createFilterButton(countActiveFilters());
        ComboBox<String> sortCombo = FilterBarHelper.createSortCombo(
                internshipSortOption,
                "Newest First",
                "Oldest First",
                "Earliest Deadline",
                "Most Applications",
                "Title A-Z"
        );
        HBox toolbar = FilterBarHelper.createToolbar(search.box, filterBtn, sortCombo);

        Set<String> categories = collectCategories();
        ComboBox<String> statusCombo = FilterBarHelper.createFilterCombo(
                internshipStatusFilter,
                ALL,
                "ACTIVE",
                "CLOSED"
        );
        ComboBox<String> categoryCombo = FilterBarHelper.createFilterCombo(
                categories,
                internshipCategoryFilter,
                ALL
        );
        ComboBox<String> arrangementCombo = FilterBarHelper.createFilterCombo(
                internshipArrangementFilter,
                ALL,
                "On-site",
                "Remote",
                "Hybrid"
        );

        GridPane filterGrid = FilterBarHelper.buildFilterGrid(3);
        filterGrid.add(FilterBarHelper.labeledFilter("Status", statusCombo), 0, 0);
        filterGrid.add(FilterBarHelper.labeledFilter("Category", categoryCombo), 1, 0);
        filterGrid.add(FilterBarHelper.labeledFilter("Working Arrangement", arrangementCombo), 2, 0);

        VBox filterPanel = FilterBarHelper.buildFilterPanel(
                filterGrid,
                () -> {
                    internshipSearchText = "";
                    internshipStatusFilter = ALL;
                    internshipCategoryFilter = ALL;
                    internshipArrangementFilter = ALL;
                    internshipSortOption = "Newest First";

                    search.field.clear();
                    statusCombo.setValue(ALL);
                    categoryCombo.setValue(ALL);
                    arrangementCombo.setValue(ALL);
                    sortCombo.setValue("Newest First");

                    FilterBarHelper.updateFilterButton(filterBtn, 0);
                    internshipCurrentPage = 1;
                    updateInternshipCards();
                },
                () -> {
                    internshipStatusFilter = TextUtils.safeOrFallback(statusCombo.getValue(), ALL);
                    internshipCategoryFilter = TextUtils.safeOrFallback(categoryCombo.getValue(), ALL);
                    internshipArrangementFilter = TextUtils.safeOrFallback(arrangementCombo.getValue(), ALL);
                    FilterBarHelper.updateFilterButton(filterBtn, countActiveFilters());
                    internshipCurrentPage = 1;
                    updateInternshipCards();
                }
        );

        FilterBarHelper.bindFilterToggle(
                filterBtn,
                filterPanel,
                filtersExpanded,
                expanded -> filtersExpanded = expanded
        );

        internshipCountLabel = FilterBarHelper.createCountLabel("");

        search.field.textProperty().addListener((observable, oldValue, newValue) -> {
            internshipSearchText = newValue == null ? "" : newValue.trim().toLowerCase();
            internshipCurrentPage = 1;
            updateInternshipCards();
        });

        sortCombo.setOnAction(event -> {
            internshipSortOption = TextUtils.safeOrFallback(sortCombo.getValue(), "Newest First");
            internshipCurrentPage = 1;
            updateInternshipCards();
        });

        internshipCardsContainer = new VBox(16);
        internshipCardsContainer.getStyleClass().add("managed-internship-cards");

        context.pageContent.getChildren().addAll(
                headingRow,
                statistics,
                toolbar,
                filterPanel,
                internshipCountLabel,
                internshipCardsContainer
        );

        updateInternshipCards();
        context.scrollToTop();
    }

    private GridPane createInternshipStatistics() {

        GridPane grid = new GridPane();

        grid.getStyleClass().add(
                "organization-stats-grid"
        );

        grid.setHgap(16);
        grid.setVgap(16);

        addEqualColumns(grid, 4);

        int total = context.internships.size();

        int active = 0;
        int closed = 0;

        for (Internship internship : context.internships) {

            if ("ACTIVE".equalsIgnoreCase(internship.getStatus())) {
                active++;
            } else if ("CLOSED".equalsIgnoreCase(
                    internship.getStatus()
            )) {
                closed++;
            }
        }

        int totalApplications = context.applications.size();

        grid.add(
                createInternshipStatistic(
                        "Total Internships",
                        String.valueOf(total),
                        FontAwesomeSolid.BRIEFCASE,
                        "stat-icon-blue",
                        () -> show(ALL)
                ),
                0,
                0
        );

        grid.add(
                createInternshipStatistic(
                        "Active Internships",
                        String.valueOf(active),
                        FontAwesomeSolid.CHECK_CIRCLE,
                        "stat-icon-green",
                        () -> show("ACTIVE")
                ),
                1,
                0
        );

        grid.add(
                createInternshipStatistic(
                        "Closed Internships",
                        String.valueOf(closed),
                        FontAwesomeSolid.TIMES_CIRCLE,
                        "stat-icon-purple",
                        () -> show("CLOSED")
                ),
                2,
                0
        );

        grid.add(
                createInternshipStatistic(
                        "Total Applications",
                        String.valueOf(totalApplications),
                        FontAwesomeSolid.USERS,
                        "stat-icon-cyan",
                        () -> dashboard.showApplications(null)
                ),
                3,
                0
        );

        return grid;
    }

    private VBox createInternshipStatistic(
            String title,
            String number,
            FontAwesomeSolid iconCode,
            String iconStyle,
            Runnable onClick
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
                iconContainer,
                numberLabel,
                titleLabel
        );

        if (onClick != null) {
            card.setCursor(Cursor.HAND);
            card.setOnMouseClicked(event -> onClick.run());
        }

        return card;
    }

    private List<Internship> getFilteredInternships() {
        List<Internship> filtered = InternshipFilterUtils.filter(
                context.internships,
                internship -> InternshipFilterUtils.matchesStatus(internship, internshipStatusFilter)
                        && (ALL.equalsIgnoreCase(internshipCategoryFilter)
                                || TextUtils.safe(internship.getCategory()).equalsIgnoreCase(internshipCategoryFilter))
                        && InternshipFilterUtils.matchesArrangement(internship, internshipArrangementFilter)
                        && InternshipFilterUtils.matchesSearch(internship, internshipSearchText)
        );

        return InternshipFilterUtils.sort(
                filtered,
                internshipSortOption,
                internship -> getInternshipApplicationCount(internship.getInternshipId())
        );
    }

    private Set<String> collectCategories() {
        Set<String> categories = new LinkedHashSet<>();
        categories.add(ALL);
        if (context.internships != null) {
            for (Internship internship : context.internships) {
                String category = TextUtils.safe(internship.getCategory());
                if (!category.isEmpty()) {
                    categories.add(category);
                }
            }
        }
        return categories;
    }

    private int countActiveFilters() {
        int count = 0;
        if (!ALL.equalsIgnoreCase(internshipStatusFilter)) count++;
        if (!ALL.equalsIgnoreCase(internshipCategoryFilter)) count++;
        if (!ALL.equalsIgnoreCase(internshipArrangementFilter)) count++;
        return count;
    }

    private static String formatResultCount(int count) {
        return count + (count == 1 ? " internship found" : " internships found");
    }

    private int getInternshipApplicationCount(
            String internshipId
    ) {

        int count = 0;

        for (Application application : context.applications) {

            if (internshipId.equals(
                    application.getInternshipId()
            )) {
                count++;
            }
        }

        return count;
    }

    private void updateInternshipCards() {
        if (internshipCardsContainer == null) {
            return;
        }

        internshipCardsContainer.getChildren().clear();

        List<Internship> filtered = getFilteredInternships();
        if (internshipCountLabel != null) {
            internshipCountLabel.setText(formatResultCount(filtered.size()));
        }

        PaginationUtils.PageResult<Internship> pageResult =
                PaginationUtils.paginate(filtered, internshipCurrentPage, INTERNSHIPS_PER_PAGE);
        internshipCurrentPage = pageResult.getCurrentPage();

        if (filtered.isEmpty()) {
            internshipCardsContainer.getChildren().add(
                    DashboardViews.emptyCard(
                            "No Internships Found",
                            "There are no internships matching your search or active filters."
                    )
            );
        } else {
            for (Internship internship : pageResult.getItems()) {
                internshipCardsContainer.getChildren().add(createManagedInternshipCard(internship));
            }
        }

        internshipCardsContainer.getChildren().add(
                FilterBarHelper.createPaginationBar(
                        pageResult.getCurrentPage(),
                        pageResult.getTotalPages(),
                        newPage -> {
                            internshipCurrentPage = newPage;
                            updateInternshipCards();
                            context.scrollToTop();
                        }
                )
        );
    }

    private VBox createManagedInternshipCard(
            Internship internship
    ) {

        VBox card = new VBox(16);

        card.getStyleClass().add(
                "managed-internship-card"
        );

        Label title = createLabel(
                internship.getTitle(),
                "managed-internship-title",
                15,
                true
        );

        Label category = createLabel(
                internship.getCategory() == null
                        ? "Uncategorized"
                        : internship.getCategory(),
                "managed-internship-category",
                12,
                false
        );

        VBox titleContainer = new VBox(
                5,
                title,
                category
        );

        String statusText =
                internship.getStatus() == null
                        ? "UNKNOWN"
                        : internship.getStatus().toUpperCase();

        Label status = createLabel(
                statusText,
                "internship-status-label",
                11,
                true
        );

        status.getStyleClass().add(
                "internship-status-" + statusText.toLowerCase()
        );

        HBox heading = new HBox(
                12,
                titleContainer,
                createSpacer(),
                status
        );

        heading.setAlignment(Pos.CENTER_LEFT);

        HBox information = new HBox(12);

        information.getStyleClass().add(
                "managed-internship-information"
        );

        information.getChildren().addAll(
                createInternshipInfoItem(
                        FontAwesomeSolid.CALENDAR_ALT,
                        "Deadline",
                        formatInternshipDate(
                                internship.getDeadline()
                        )
                ),
                createInternshipInfoItem(
                        FontAwesomeSolid.USERS,
                        "Positions",
                        String.valueOf(
                                internship.getAvailablePositions()
                        )
                ),
                createInternshipInfoItem(
                        FontAwesomeSolid.CLOCK,
                        "Duration",
                        internship.getDuration()
                ),
                createInternshipInfoItem(
                        FontAwesomeSolid.MAP_MARKED_ALT,
                        "Arrangement",
                        internship.getWorkingArrangement()
                )
        );

        int applicationCount =
                getInternshipApplicationCount(
                        internship.getInternshipId()
                );

        Label applicationLabel = createLabel(
                applicationCount + " Applications",
                "managed-internship-application-count",
                12,
                true
        );

        Button editButton = createInternshipActionButton(
                FontAwesomeSolid.EDIT,
                "Edit",
                "internship-action-button"
        );

        Button viewButton = createInternshipActionButton(
                FontAwesomeSolid.EYE,
                "View",
                "internship-action-button"
        );

        Button closeButton = createInternshipActionButton(
                FontAwesomeSolid.TIMES,
                "Close",
                "internship-action-button"
        );

        Button deleteButton = createInternshipActionButton(
                FontAwesomeSolid.TRASH_ALT,
                "Delete",
                "internship-action-button"
        );

        editButton.setOnAction(
                event -> OrganizationInternshipDialogs.showEditInternship(
                        context,
                        internship,
                        dashboard::showManageInternships
                )
        );

        viewButton.setOnAction(
                event -> OrganizationInternshipDialogs.showViewInternship(internship)
        );

        closeButton.setOnAction(
                event -> closeInternship(internship)
        );

        deleteButton.setOnAction(
                event -> deleteInternship(internship)
        );

        if ("CLOSED".equalsIgnoreCase(internship.getStatus())) {

            closeButton.setDisable(true);
        }

        HBox actions = new HBox(
                8,
                editButton,
                viewButton,
                closeButton,
                deleteButton
        );

        actions.setAlignment(Pos.CENTER_RIGHT);

        HBox footer = new HBox(
                applicationLabel,
                createSpacer(),
                actions
        );

        footer.setAlignment(Pos.CENTER_LEFT);

        Separator divider = new Separator();

        card.getChildren().addAll(
                heading,
                information,
                divider,
                footer
        );

        return card;
    }

    private VBox createInternshipInfoItem(
            FontAwesomeSolid iconCode,
            String title,
            String value
    ) {

        FontIcon icon = new FontIcon(iconCode);

        icon.setIconSize(13);

        icon.getStyleClass().add(
                "internship-info-icon"
        );

        Label titleLabel = createLabel(
                title,
                "internship-info-title",
                11,
                false
        );

        Label valueLabel = createLabel(
                value == null || value.isBlank()
                        ? "Not provided"
                        : value,
                "internship-info-value",
                12,
                true
        );

        valueLabel.setWrapText(true);

        HBox heading = new HBox(
                7,
                icon,
                titleLabel
        );

        heading.setAlignment(Pos.CENTER_LEFT);

        VBox item = new VBox(
                7,
                heading,
                valueLabel
        );

        item.getStyleClass().add(
                "internship-info-item"
        );

        item.setMaxWidth(Double.MAX_VALUE);

        HBox.setHgrow(item, Priority.ALWAYS);

        return item;
    }

    private Button createInternshipActionButton(
            FontAwesomeSolid iconCode,
            String tooltip,
            String styleClass
    ) {

        FontIcon icon = new FontIcon(iconCode);

        icon.setIconSize(13);

        Button button = new Button();

        button.setGraphic(icon);

        button.getStyleClass().add(styleClass);

        button.setTooltip(
                new javafx.scene.control.Tooltip(tooltip)
        );

        button.setCursor(Cursor.HAND);

        button.setMinSize(34, 34);
        button.setPrefSize(34, 34);
        button.setMaxSize(34, 34);

        return button;
    }

    private String formatInternshipDate(LocalDate date) {
        return date == null ? "Not specified" : TextUtils.formatDate(date);
    }

    private void closeInternship(Internship internship) {
        boolean confirmed = AlertUtils.confirm(
                "Close Internship",
                "Close " + internship.getTitle() + "?",
                "Students will no longer be able to apply to this internship."
        );
        if (!confirmed) {
            return;
        }
        try {
            internship.setStatus("CLOSED");
            InternshipStorage.saveInternship(internship);
            if (context.loadData()) {
                dashboard.showManageInternships();
            }
        } catch (IOException exception) {
            LOGGER.log(Level.SEVERE, "Failed to close internship", exception);
            showFormError("Unable to close this internship.");
        }
    }

    private void deleteInternship(Internship internship) {
        boolean confirmed = AlertUtils.confirm(
                "Delete Internship",
                "Delete " + internship.getTitle() + "?",
                "This action permanently deletes the internship. This cannot be undone."
        );
        if (!confirmed) {
            return;
        }
        try {
            InternshipStorage.deleteInternship(internship.getInternshipId());
            if (context.loadData()) {
                dashboard.showManageInternships();
            }
        } catch (IOException exception) {
            LOGGER.log(Level.SEVERE, "Failed to delete internship", exception);
            showFormError("Unable to delete this internship.");
        }
    }
}
