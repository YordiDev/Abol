package com.abol.fxml.organization;

import com.abol.common.AlertUtils;
import com.abol.common.AppFonts;
import com.abol.common.ComboBoxUtils;
import com.abol.common.DashboardViews;
import com.abol.common.FilterBarHelper;
import com.abol.common.InternshipFilterUtils;
import com.abol.common.PaginationUtils;
import com.abol.common.ProfileOptions;
import com.abol.common.TextUtils;
import com.abol.common.ValidationUtils;
import com.abol.model.Application;
import com.abol.model.Internship;
import com.abol.storage.InternshipStorage;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Separator;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;
import org.kordamp.ikonli.javafx.FontIcon;

import static com.abol.fxml.organization.OrganizationViews.*;
import static com.abol.fxml.organization.OrganizationInternshipForm.*;

// Manage Internships page: list, filters, pagination, edit, view, close, delete.
public final class OrganizationManageInternshipsController {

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

    /**
     * Public no-arg constructor for Scene Builder and FXMLLoader.
     */
    public OrganizationManageInternshipsController() {
    }

    OrganizationManageInternshipsController(
            OrganizationDashboardContext context,
            OrganizationDashboardController dashboard
    ) {
        this.context = context;
        this.dashboard = dashboard;
    }


    // ========================================
    // MANAGE INTERNSHIPS PAGE
    // ========================================

    void show() {
        internshipStatusFilter = ALL;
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


    // ========================================
    // CREATE INTERNSHIP STATISTICS
    // ========================================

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
                        "stat-icon-blue"
                ),
                0,
                0
        );

        grid.add(
                createInternshipStatistic(
                        "Active Internships",
                        String.valueOf(active),
                        FontAwesomeSolid.CHECK_CIRCLE,
                        "stat-icon-green"
                ),
                1,
                0
        );

        grid.add(
                createInternshipStatistic(
                        "Closed Internships",
                        String.valueOf(closed),
                        FontAwesomeSolid.TIMES_CIRCLE,
                        "stat-icon-purple"
                ),
                2,
                0
        );

        grid.add(
                createInternshipStatistic(
                        "Total Applications",
                        String.valueOf(totalApplications),
                        FontAwesomeSolid.USERS,
                        "stat-icon-cyan"
                ),
                3,
                0
        );

        return grid;
    }


    // ========================================
    // CREATE INTERNSHIP STATISTIC CARD
    // ========================================

    private VBox createInternshipStatistic(
            String title,
            String number,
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


    // ========================================
    // COUNT INTERNSHIP APPLICATIONS
    // ========================================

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


    // ========================================
    // UPDATE INTERNSHIP CARDS
    // ========================================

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


    // ========================================
    // CREATE MANAGED INTERNSHIP CARD
    // ========================================

    private VBox createManagedInternshipCard(
            Internship internship
    ) {

        VBox card = new VBox(16);

        card.getStyleClass().add(
                "managed-internship-card"
        );

        // Card Heading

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

        // Internship Information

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

        // Footer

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

        // Action Buttons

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
                event -> showEditInternship(internship)
        );

        viewButton.setOnAction(
                event -> showViewInternship(internship)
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


    // ========================================
    // CREATE INTERNSHIP INFORMATION ITEM
    // ========================================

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


    // ========================================
    // CREATE INTERNSHIP ACTION BUTTON
    // ========================================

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


    // ========================================
    // FORMAT INTERNSHIP DATE
    // ========================================

    private String formatInternshipDate(LocalDate date) {

        if (date == null) {
            return "Not specified";
        }

        return date.format(
                DateTimeFormatter.ofPattern("dd MMM yyyy")
        );
    }





    // ========================================
    // EDIT INTERNSHIP
    // ========================================

    private void showEditInternship(Internship internship) {

        Dialog<ButtonType> dialog = new Dialog<>();

        dialog.setTitle("Edit Internship");
        dialog.setHeaderText("Update Internship Information");
        AlertUtils.styleDialogPane(dialog.getDialogPane(), FontAwesomeSolid.EDIT);

        ButtonType saveButtonType = new ButtonType(
                "Save Changes",
                ButtonBar.ButtonData.OK_DONE
        );

        dialog.getDialogPane().getButtonTypes().addAll(
                saveButtonType,
                ButtonType.CANCEL
        );

        // Basic Information

        VBox basicSection = createInternshipFormSection(
                "Basic Information"
        );

        GridPane basicGrid = createInternshipFormGrid();

        TextField titleField = createInternshipTextField(
                "Internship title"
        );

        titleField.setText(internship.getTitle());

        ComboBox<String> categoryCombo = createInternshipCombo(
                "Select category",
                "Software Development",
                "IT and Networking",
                "Data Science",
                "Engineering",
                "Business and Management",
                "Marketing",
                "Finance and Accounting",
                "Design and Creative",
                "Healthcare",
                "Education"
        );

        categoryCombo.setEditable(true);
        categoryCombo.setValue(internship.getCategory());

        TextField positionsField = createInternshipTextField(
                "Available positions"
        );

        positionsField.setText(
                String.valueOf(internship.getAvailablePositions())
        );

        ValidationUtils.applyDigitsOnlyFilter(positionsField);

        TextArea descriptionField = createInternshipTextArea(
                "Internship description"
        );

        descriptionField.setText(internship.getDescription());

        addInternshipFormField(
                basicGrid,
                "Internship Title *",
                titleField,
                0,
                0
        );

        addInternshipFormField(
                basicGrid,
                "Category *",
                categoryCombo,
                1,
                0
        );

        addInternshipFormField(
                basicGrid,
                "Available Positions *",
                positionsField,
                0,
                1
        );

        addInternshipFormField(
                basicGrid,
                "Description *",
                descriptionField,
                0,
                2,
                2
        );

        basicSection.getChildren().add(basicGrid);

        // Requirements

        VBox requirementsSection = createInternshipFormSection(
                "Requirements"
        );

        GridPane requirementsGrid = createInternshipFormGrid();

        TextArea skillsField = createInternshipTextArea(
                "Required skills separated by commas"
        );

        skillsField.setText(internship.getRequiredSkills());

        TextArea preferredFieldsField = createInternshipTextArea(
                "Preferred fields separated by commas"
        );

        preferredFieldsField.setText(
                internship.getPreferredFields()
        );

        TextArea qualificationsField = createInternshipTextArea(
                "Additional qualifications"
        );

        qualificationsField.setText(
                internship.getQualifications()
        );

        addInternshipFormField(
                requirementsGrid,
                "Required Skills *",
                skillsField,
                0,
                0
        );

        addInternshipFormField(
                requirementsGrid,
                "Preferred Fields of Study *",
                preferredFieldsField,
                1,
                0
        );

        addInternshipFormField(
                requirementsGrid,
                "Additional Qualifications",
                qualificationsField,
                0,
                1,
                2
        );

        requirementsSection.getChildren().add(requirementsGrid);

        // Internship Details

        VBox detailsSection = createInternshipFormSection(
                "Internship Details"
        );

        GridPane detailsGrid = createInternshipFormGrid();

        ComboBox<String> arrangementCombo = createInternshipCombo(
                "Select arrangement",
                "On-site",
                "Remote",
                "Hybrid"
        );

        arrangementCombo.setValue(
                internship.getWorkingArrangement()
        );

        ComboBox<String> durationCombo = createInternshipCombo(
                "Select duration",
                "1 Month",
                "2 Months",
                "3 Months",
                "4 Months",
                "6 Months",
                "9 Months",
                "12 Months"
        );

        durationCombo.setEditable(true);
        durationCombo.setValue(internship.getDuration());

        ComboBox<String> locationCombo = createInternshipCombo(
                "Select location",
                "Addis Ababa",
                "Adama",
                "Hawassa",
                "Bahir Dar",
                "Mekelle",
                "Dire Dawa",
                "Jimma",
                "Remote"
        );

        locationCombo.setEditable(true);
        locationCombo.setValue(internship.getLocation());

        DatePicker deadlinePicker = new DatePicker();

        deadlinePicker.getStyleClass().add("date-picker");
        deadlinePicker.setMaxWidth(Double.MAX_VALUE);
        deadlinePicker.setEditable(true);
        if (deadlinePicker.getEditor() != null) {
            deadlinePicker.getEditor().setFont(AppFonts.inputText());
        }
        deadlinePicker.setValue(internship.getDeadline());

        ComboBox<String> compensationCombo = createInternshipCombo(
                "Select compensation",
                ProfileOptions.COMPENSATION_TYPES.toArray(new String[0])
        );
        if (!TextUtils.safe(internship.getCompensation()).isEmpty()) {
            compensationCombo.setValue(
                    ProfileOptions.normalizeOption(ProfileOptions.COMPENSATION_TYPES, internship.getCompensation())
            );
        }

        ComboBox<String> timeCommitmentCombo = createInternshipCombo(
                "Select time commitment",
                ProfileOptions.TIME_COMMITMENTS.toArray(new String[0])
        );
        if (!TextUtils.safe(internship.getTimeCommitment()).isEmpty()) {
            timeCommitmentCombo.setValue(
                    ProfileOptions.normalizeOption(ProfileOptions.TIME_COMMITMENTS, internship.getTimeCommitment())
            );
        }

        ComboBox<String> experienceLevelCombo = createInternshipCombo(
                "Select experience level",
                ProfileOptions.EXPERIENCE_LEVELS.toArray(new String[0])
        );
        if (!TextUtils.safe(internship.getExperienceLevel()).isEmpty()) {
            experienceLevelCombo.setValue(
                    ProfileOptions.normalizeOption(ProfileOptions.EXPERIENCE_LEVELS, internship.getExperienceLevel())
            );
        }

        TextField languagesField = createInternshipTextField(
                "Example: English, Amharic"
        );
        languagesField.setText(TextUtils.safe(internship.getLanguages()));

        TextArea instructionsField = createInternshipTextArea(
                "Application instructions"
        );

        instructionsField.setText(
                internship.getInstructions()
        );

        addInternshipFormField(
                detailsGrid,
                "Working Arrangement *",
                arrangementCombo,
                0,
                0
        );

        addInternshipFormField(
                detailsGrid,
                "Duration *",
                durationCombo,
                1,
                0
        );

        addInternshipFormField(
                detailsGrid,
                "Location *",
                locationCombo,
                0,
                1
        );

        addInternshipFormField(
                detailsGrid,
                "Application Deadline *",
                deadlinePicker,
                1,
                1
        );

        addInternshipFormField(
                detailsGrid,
                "Compensation",
                compensationCombo,
                0,
                2
        );

        addInternshipFormField(
                detailsGrid,
                "Time Commitment",
                timeCommitmentCombo,
                1,
                2
        );

        addInternshipFormField(
                detailsGrid,
                "Experience Level",
                experienceLevelCombo,
                0,
                3
        );

        addInternshipFormField(
                detailsGrid,
                "Languages",
                languagesField,
                1,
                3
        );

        addInternshipFormField(
                detailsGrid,
                "Application Instructions",
                instructionsField,
                0,
                4,
                2
        );

        detailsSection.getChildren().add(detailsGrid);

        // Dialog Content

        VBox formContent = new VBox(
                16,
                basicSection,
                requirementsSection,
                detailsSection
        );

        formContent.setPadding(new Insets(10, 16, 12, 10));

        ScrollPane scrollPane = new ScrollPane(formContent);

        scrollPane.setFitToWidth(true);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scrollPane.setPrefViewportWidth(720);
        scrollPane.setPrefViewportHeight(AlertUtils.computeMaxViewportHeight(560));

        dialog.setResizable(true);
        dialog.getDialogPane().setContent(scrollPane);

        dialog.getDialogPane().setPrefWidth(780);
        dialog.getDialogPane().setPrefHeight(AlertUtils.computeMaxViewportHeight(640) + 120);

        // Save Button Validation

        Button saveButton = (Button) dialog.getDialogPane()
                .lookupButton(saveButtonType);

        saveButton.addEventFilter(
                javafx.event.ActionEvent.ACTION,
                event -> {

                    String title = titleField.getText().trim();

                    if (title.isEmpty()) {

                        showFormError(
                                "Please enter an internship title."
                        );

                        titleField.requestFocus();
                        event.consume();
                        return;
                    }

                    String category = getComboValue(categoryCombo);

                    if (category.isEmpty()) {

                        showFormError(
                                "Please enter an internship category."
                        );

                        event.consume();
                        return;
                    }

                    String positionsText =
                            positionsField.getText().trim();

                    int positions;

                    try {

                        positions = Integer.parseInt(positionsText);

                        if (positions <= 0) {
                            throw new NumberFormatException();
                        }

                    } catch (NumberFormatException exception) {

                        showFormError(
                                "Available positions must be "
                                + "a number greater than zero."
                        );

                        positionsField.requestFocus();
                        event.consume();
                        return;
                    }

                    String description =
                            descriptionField.getText().trim();

                    if (description.isEmpty()) {

                        showFormError(
                                "Please enter an internship description."
                        );

                        descriptionField.requestFocus();
                        event.consume();
                        return;
                    }

                    String skills = normalizeCommaSeparated(
                            skillsField.getText()
                    );

                    if (skills == null) {

                        showFormError(
                                "Enter required skills separated by commas."
                        );

                        skillsField.requestFocus();
                        event.consume();
                        return;
                    }

                    String preferredFields =
                            normalizeCommaSeparated(
                                    preferredFieldsField.getText()
                            );

                    if (preferredFields == null) {

                        showFormError(
                                "Enter preferred fields separated "
                                + "by commas."
                        );

                        preferredFieldsField.requestFocus();
                        event.consume();
                        return;
                    }

                    String arrangement =
                            getComboValue(arrangementCombo);

                    if (arrangement.isEmpty()) {

                        showFormError(
                                "Please select a working arrangement."
                        );

                        event.consume();
                        return;
                    }

                    String duration =
                            getComboValue(durationCombo);

                    if (duration.isEmpty()) {

                        showFormError(
                                "Please enter an internship duration."
                        );

                        event.consume();
                        return;
                    }

                    String location =
                            getComboValue(locationCombo);

                    if (location.isEmpty()) {

                        showFormError(
                                "Please enter an internship location."
                        );

                        event.consume();
                        return;
                    }

                    LocalDate deadline =
                            deadlinePicker.getValue();

                    if (deadline == null
                            || !deadline.isAfter(LocalDate.now())) {

                        showFormError(
                                "Please select a future application deadline."
                        );

                        event.consume();
                        return;
                    }

                    // Update Internship

                    internship.setTitle(title);
                    internship.setCategory(category);
                    internship.setAvailablePositions(positions);
                    internship.setDescription(description);
                    internship.setRequiredSkills(skills);
                    internship.setPreferredFields(preferredFields);
                    internship.setQualifications(
                            qualificationsField.getText().trim()
                    );
                    internship.setWorkingArrangement(arrangement);
                    internship.setDuration(duration);
                    internship.setLocation(location);
                    internship.setDeadline(deadline);
                    internship.setCompensation(getComboValue(compensationCombo));
                    internship.setTimeCommitment(getComboValue(timeCommitmentCombo));
                    internship.setExperienceLevel(getComboValue(experienceLevelCombo));
                    internship.setLanguages(ComboBoxUtils.formatCommaSeparated(languagesField.getText()));
                    internship.setInstructions(
                            instructionsField.getText().trim()
                    );

                    try {

                        InternshipStorage.saveInternship(internship);

                        if (!context.loadData()) {
                            event.consume();
                        }

                    } catch (IOException exception) {

                        exception.printStackTrace();

                        showFormError(
                                "Unable to update the internship. "
                                + "Please try again."
                        );

                        event.consume();
                    }
                }
        );

        dialog.showAndWait().ifPresent(response -> {

            if (response == saveButtonType) {

                dashboard.showManageInternships();
            }
        });
    }


    // ========================================
    // VIEW INTERNSHIP
    // ========================================

    private void showViewInternship(Internship internship) {
        String details =
                "Category: " + internship.getCategory()
                + "\n\nStatus: " + internship.getStatus()
                + "\n\nDescription:\n" + internship.getDescription()
                + "\n\nRequired Skills:\n"
                + internship.getRequiredSkills()
                + "\n\nPreferred Fields:\n"
                + internship.getPreferredFields()
                + "\n\nQualifications:\n"
                + internship.getQualifications()
                + "\n\nLocation: " + internship.getLocation()
                + "\nDuration: " + internship.getDuration()
                + "\nWorking Arrangement: "
                + internship.getWorkingArrangement()
                + (TextUtils.safe(internship.getCompensation()).isEmpty() ? "" : "\nCompensation: " + internship.getCompensation())
                + (TextUtils.safe(internship.getTimeCommitment()).isEmpty() ? "" : "\nTime Commitment: " + internship.getTimeCommitment())
                + (TextUtils.safe(internship.getExperienceLevel()).isEmpty() ? "" : "\nExperience Level: " + internship.getExperienceLevel())
                + (TextUtils.safe(internship.getLanguages()).isEmpty() ? "" : "\nLanguages: " + internship.getLanguages())
                + "\nAvailable Positions: "
                + internship.getAvailablePositions()
                + "\nApplication Deadline: "
                + formatInternshipDate(internship.getDeadline())
                + "\n\nApplication Instructions:\n"
                + internship.getInstructions();

        Alert alert = AlertUtils.createStyledAlert(
                Alert.AlertType.INFORMATION,
                "Internship Details",
                internship.getTitle(),
                details
        );
        alert.getDialogPane().setPrefWidth(550);
        alert.showAndWait();
    }


    // ========================================
    // CLOSE INTERNSHIP
    // ========================================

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
            exception.printStackTrace();
            showFormError("Unable to close this internship.");
        }
    }


    // ========================================
    // DELETE INTERNSHIP
    // ========================================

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
            exception.printStackTrace();
            showFormError("Unable to delete this internship.");
        }
    }
}

