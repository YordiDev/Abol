package com.abol.fxml.student;

import com.abol.common.AppFonts;
import com.abol.common.FilterBarHelper;
import com.abol.common.InternshipFilterUtils;
import com.abol.common.PaginationUtils;
import com.abol.common.PreferenceMatchStrategy;
import com.abol.common.ProfileOptions;
import com.abol.common.RecommendationStrategy;
import com.abol.common.TextUtils;
import com.abol.storage.ApplicationStorage;
import com.abol.model.Internship;
import com.abol.storage.InternshipStorage;
import com.abol.storage.OrganizationProfileStorage;
import com.abol.storage.SavedInternshipStorage;

import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Properties;
import java.util.Set;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;
import org.kordamp.ikonli.javafx.FontIcon;

import static com.abol.common.AlertUtils.showMessage;
import static com.abol.common.DashboardViews.bodyText;
import static com.abol.common.DashboardViews.emptyCard;
import static com.abol.common.DashboardViews.heading;
import static com.abol.common.DashboardViews.sectionHeading;

public final class StudentBrowseInternshipsController {

    private static final Logger LOGGER = Logger.getLogger(StudentBrowseInternshipsController.class.getName());
    static final int INTERNSHIPS_PER_PAGE = 10;

    private final AllInternshipsPage allInternshipsPage;

    StudentBrowseInternshipsController(StudentDashboardContext context) {
        this.allInternshipsPage = new AllInternshipsPage(context);
    }

    void show() {
        allInternshipsPage.show();
    }

    static FontIcon createIcon(FontAwesomeSolid iconCode, int size, String styleClass) {
        FontIcon icon = new FontIcon(iconCode);
        icon.setIconSize(size);
        icon.getStyleClass().add(styleClass);
        return icon;
    }

    static final class ApplicationValidationException extends RuntimeException {
        ApplicationValidationException(String message) {
            super(message);
        }
    }

    static boolean isSaved(String studentEmail, String internshipId) {
        return SavedInternshipStorage.isSaved(studentEmail, internshipId);
    }

    static int countSavedInternships(String studentEmail) {
        if (studentEmail == null || studentEmail.isBlank()) {
            return 0;
        }
        return loadSavedInternships(studentEmail).size();
    }

    static boolean hasAlreadyApplied(String studentEmail, String internshipId) {
        if (studentEmail == null || studentEmail.isBlank()
                || internshipId == null || internshipId.isBlank()) {
            return false;
        }
        try {
            return ApplicationStorage.loadApplicationsByStudent(studentEmail).stream()
                    .anyMatch(app -> internshipId.equals(app.getInternshipId()));
        } catch (IOException exception) {
            return false;
        }
    }

    static List<Internship> loadActiveInternships() {
        Supplier<List<Internship>> loader = () -> {
            try {
                return InternshipStorage.loadInternships();
            } catch (IOException exception) {
                return new ArrayList<>();
            }
        };

        Predicate<Internship> isActive = internship ->
                internship != null
                        && (internship.getStatus() == null
                        || internship.getStatus().isBlank()
                        || "ACTIVE".equalsIgnoreCase(internship.getStatus().trim()));

        return loader.get().stream()
                .filter(isActive)
                .collect(Collectors.toList());
    }

    static List<Internship> loadSavedInternships(String studentEmail) {
        Set<String> savedIds = SavedInternshipStorage.getSavedIds(studentEmail);
        if (savedIds.isEmpty()) {
            return new ArrayList<>();
        }

        return loadActiveInternships().stream()
                .filter(internship -> savedIds.contains(safe(internship.getInternshipId())))
                .collect(Collectors.toList());
    }

    static boolean toggleSaved(String studentEmail, String internshipId, Runnable onSaveChanged) {
        try {
            boolean nowSaved = SavedInternshipStorage.toggle(studentEmail, internshipId);
            if (onSaveChanged != null) {
                onSaveChanged.run();
            }
            return nowSaved;
        } catch (IOException exception) {
            showMessage(
                    Alert.AlertType.ERROR,
                    "Save Error",
                    "Could not update saved internships. " + exception.getMessage()
            );
        } catch (IllegalArgumentException exception) {
            showMessage(
                    Alert.AlertType.WARNING,
                    "Save Warning",
                    exception.getMessage()
            );
        }
        return isSaved(studentEmail, internshipId);
    }

    static Properties loadOrgProfileCached(String orgEmail) {
        if (orgEmail == null || orgEmail.isBlank()) {
            return new Properties();
        }
        try {
            return OrganizationProfileStorage.loadProfile(orgEmail);
        } catch (IOException exception) {
            LOGGER.log(Level.WARNING, "Failed to load organization profile for " + orgEmail, exception);
            return new Properties();
        }
    }

    static String formatDate(LocalDate date) {
        return date == null ? "Not specified" : TextUtils.formatDate(date);
    }

    static Set<String> collectStudentKeywords(StudentDashboardContext context) {
        Set<String> tokens = new LinkedHashSet<>();
        if (context == null) {
            return tokens;
        }
        String fieldOfStudy = context.profileData.getProperty(
                "fieldOfStudy",
                context.currentStudent == null ? "" : context.currentStudent.getFieldOfStudy()
        );
        String skills = context.profileData.getProperty("skills", "");
        tokens.addAll(TextUtils.splitKeywords(fieldOfStudy));
        tokens.addAll(TextUtils.splitKeywords(skills));
        return tokens;
    }

    abstract static class StudentInternshipPage {
        protected final StudentDashboardContext context;
        protected VBox cardsContainer;
        protected int currentPage = 1;

        protected StudentInternshipPage(StudentDashboardContext context) {
            this.context = context;
        }

        protected abstract String getPageTitle();

        protected abstract String getPageSubtitle();

        protected abstract String getEmptyTitle();

        protected abstract String getEmptyDescription();

        protected abstract List<Internship> loadInternships();

        protected Node buildControlsBar() {
            return null;
        }

        protected List<Internship> filterInternships(List<Internship> source) {
            return source;
        }

        protected List<Internship> sortInternships(List<Internship> source) {
            return source;
        }

        protected void onAfterSaveToggled() {
            refreshCards();
        }

        protected void onResultsUpdated(int totalCount) {
        }

        protected void setCurrentPage(int page) {
            this.currentPage = Math.max(1, page);
        }

        final void show() {
            currentPage = 1;
            context.pageContent.getChildren().clear();
            context.scrollToTop();

            Label title = heading(getPageTitle());
            Label subtitle = bodyText(getPageSubtitle());
            VBox header = new VBox(6, title, subtitle);

            context.pageContent.getChildren().add(header);

            Node controls = buildControlsBar();
            if (controls != null) {
                context.pageContent.getChildren().add(controls);
            }

            cardsContainer = new VBox(16);
            cardsContainer.setFillWidth(true);

            context.pageContent.getChildren().add(cardsContainer);
            refreshCards();
        }

        final void refreshCards() {
            if (cardsContainer == null) {
                return;
            }
            cardsContainer.getChildren().clear();

            List<Internship> processed = sortInternships(
                    filterInternships(loadInternships())
            );
            onResultsUpdated(processed.size());

            PaginationUtils.PageResult<Internship> pageResult =
                    PaginationUtils.paginate(processed, currentPage, INTERNSHIPS_PER_PAGE);
            currentPage = pageResult.getCurrentPage();

            if (processed.isEmpty()) {
                cardsContainer.getChildren().add(
                        emptyCard(getEmptyTitle(), getEmptyDescription())
                );
            } else {
                for (Internship internship : pageResult.getItems()) {
                    Node card = buildSharedCard(
                            context,
                            internship,
                            this::show,
                            this::onAfterSaveToggled
                    );
                    cardsContainer.getChildren().add(card);
                }
            }

            cardsContainer.getChildren().add(
                    FilterBarHelper.createPaginationBar(
                            pageResult.getCurrentPage(),
                            pageResult.getTotalPages(),
                            newPage -> {
                                currentPage = newPage;
                                refreshCards();
                                context.scrollToTop();
                            }
                    )
            );
        }
    }

    abstract static class FilterableInternshipPage extends StudentInternshipPage {
        private boolean filtersExpanded = false;
        private String searchQuery = "";
        private String sortOption = "Best Match";
        private String selectedScope = "All Internships";
        private String selectedArrangement = "All";

        private String filterPreferredField = "All";
        private String filterLocation = "All";
        private String filterDuration = "All";
        private int filterMinPositions = 0;
        private String filterCompensation = "All";
        private String filterTimeCommitment = "All";
        private String filterExperienceLevel = "All";
        private String filterLanguage = "All";

        private Label countLabel;
        private final RecommendationStrategy recommendationStrategy = new PreferenceMatchStrategy();

        protected FilterableInternshipPage(StudentDashboardContext context) {
            super(context);
        }

        protected String getSearchPrompt() {
            return "Search internships by title, organization, or skill...";
        }

        protected boolean showScopeFilter() {
            return false;
        }

        protected boolean hasActiveCriteria() {
            return !searchQuery.isEmpty() || countActiveFilters() > 0;
        }

        @Override
        protected void onResultsUpdated(int totalCount) {
            if (countLabel != null) {
                countLabel.setText(formatResultCount(totalCount));
            }
        }

        @Override
        protected Node buildControlsBar() {
            boolean includeScope = showScopeFilter();
            FilterBarHelper.SearchBox search = FilterBarHelper.createSearchBox(
                    getSearchPrompt(),
                    searchQuery
            );
            Button filterBtn = FilterBarHelper.createFilterButton(countActiveFilters());
            ComboBox<String> sortCombo = FilterBarHelper.createSortCombo(
                    sortOption,
                    "Best Match",
                    "Newest First",
                    "Oldest First",
                    "Earliest Deadline",
                    "Most Positions",
                    "Title A-Z"
            );

            HBox toolbar = FilterBarHelper.createToolbar(search.box, filterBtn, sortCombo);

            List<Internship> all = loadInternships();
            Set<String> fieldOptions = collectFieldOptions(all);
            Set<String> locationOptions = InternshipFilterUtils.distinctValues(all, Internship::getLocation);
            Set<String> durationOptions = InternshipFilterUtils.distinctValues(all, Internship::getDuration);

            ComboBox<String> scopeCombo = includeScope
                    ? FilterBarHelper.createFilterCombo(
                            selectedScope,
                            "All Internships",
                            "Recommended Matches"
                    )
                    : null;
            ComboBox<String> arrangementCombo = FilterBarHelper.createFilterCombo(
                    selectedArrangement,
                    "All",
                    "Hybrid",
                    "On-site",
                    "Remote"
            );
            ComboBox<String> preferredFieldsCombo = FilterBarHelper.createFilterCombo(
                    fieldOptions,
                    filterPreferredField,
                    "All"
            );
            ComboBox<String> locationCombo = FilterBarHelper.createFilterCombo(
                    locationOptions,
                    filterLocation,
                    "All"
            );
            ComboBox<String> durationCombo = FilterBarHelper.createFilterCombo(
                    durationOptions,
                    filterDuration,
                    "All"
            );
            ComboBox<String> compensationCombo = FilterBarHelper.createFilterCombo(
                    filterCompensation,
                    "All",
                    "Paid",
                    "Unpaid",
                    "Stipend",
                    "Other Benefits",
                    "To Be Discussed"
            );

            Set<String> timeOptions = new LinkedHashSet<>();
            timeOptions.add("All");
            timeOptions.addAll(ProfileOptions.TIME_COMMITMENTS);
            ComboBox<String> timeCommitmentCombo = FilterBarHelper.createFilterCombo(
                    timeOptions,
                    filterTimeCommitment,
                    "All"
            );

            Set<String> expOptions = new LinkedHashSet<>();
            expOptions.add("All");
            expOptions.addAll(ProfileOptions.EXPERIENCE_LEVELS);
            ComboBox<String> experienceLevelCombo = FilterBarHelper.createFilterCombo(
                    expOptions,
                    filterExperienceLevel,
                    "All"
            );

            Set<String> languageOptions = InternshipFilterUtils.distinctCommaValues(all, Internship::getLanguages);
            ComboBox<String> languageCombo = FilterBarHelper.createFilterCombo(
                    languageOptions,
                    filterLanguage,
                    "All"
            );

            TextField minPositionsField = new TextField(
                    filterMinPositions > 0 ? String.valueOf(filterMinPositions) : ""
            );
            minPositionsField.setPromptText("e.g., 2");
            minPositionsField.setFont(AppFonts.inputText());
            minPositionsField.setMaxWidth(Double.MAX_VALUE);
            minPositionsField.getStyleClass().add("flat-input");

            GridPane grid = FilterBarHelper.buildFilterGrid(3);
            int cell = 0;
            if (includeScope) {
                grid.add(FilterBarHelper.labeledFilter("View", scopeCombo), cell % 3, cell / 3);
                cell++;
            }
            grid.add(FilterBarHelper.labeledFilter("Working Arrangement", arrangementCombo), cell % 3, cell / 3);
            cell++;
            grid.add(FilterBarHelper.labeledFilter("Preferred Field", preferredFieldsCombo), cell % 3, cell / 3);
            cell++;
            grid.add(FilterBarHelper.labeledFilter("Location", locationCombo), cell % 3, cell / 3);
            cell++;
            grid.add(FilterBarHelper.labeledFilter("Duration", durationCombo), cell % 3, cell / 3);
            cell++;
            grid.add(FilterBarHelper.labeledFilter("Compensation", compensationCombo), cell % 3, cell / 3);
            cell++;
            grid.add(FilterBarHelper.labeledFilter("Time Commitment", timeCommitmentCombo), cell % 3, cell / 3);
            cell++;
            grid.add(FilterBarHelper.labeledFilter("Experience Level", experienceLevelCombo), cell % 3, cell / 3);
            cell++;
            grid.add(FilterBarHelper.labeledFilter("Language", languageCombo), cell % 3, cell / 3);
            cell++;
            grid.add(FilterBarHelper.labeledFilter("Minimum Positions", minPositionsField), cell % 3, cell / 3);

            VBox filterPanel = FilterBarHelper.buildFilterPanel(
                    grid,
                    () -> {
                        searchQuery = "";
                        selectedScope = "All Internships";
                        selectedArrangement = "All";
                        filterPreferredField = "All";
                        filterLocation = "All";
                        filterDuration = "All";
                        filterMinPositions = 0;
                        filterCompensation = "All";
                        filterTimeCommitment = "All";
                        filterExperienceLevel = "All";
                        filterLanguage = "All";
                        sortOption = "Best Match";

                        search.field.clear();
                        if (scopeCombo != null) {
                            scopeCombo.setValue("All Internships");
                        }
                        arrangementCombo.setValue("All");
                        preferredFieldsCombo.setValue("All");
                        locationCombo.setValue("All");
                        durationCombo.setValue("All");
                        compensationCombo.setValue("All");
                        timeCommitmentCombo.setValue("All");
                        experienceLevelCombo.setValue("All");
                        languageCombo.setValue("All");
                        minPositionsField.clear();
                        sortCombo.setValue("Best Match");

                        FilterBarHelper.updateFilterButton(filterBtn, 0);
                        setCurrentPage(1);
                        refreshCards();
                    },
                    () -> {
                        try {
                            String rawMin = minPositionsField.getText() == null
                                    ? ""
                                    : minPositionsField.getText().trim();
                            int parsedMin = rawMin.isEmpty() ? 0 : Integer.parseInt(rawMin);
                            if (parsedMin < 0) {
                                throw new IllegalArgumentException("Minimum positions must be 0 or greater.");
                            }

                            if (scopeCombo != null) {
                                selectedScope = TextUtils.safeOrFallback(scopeCombo.getValue(), "All Internships");
                            }
                            selectedArrangement = TextUtils.safeOrFallback(arrangementCombo.getValue(), "All");
                            filterPreferredField = TextUtils.safeOrFallback(preferredFieldsCombo.getValue(), "All");
                            filterLocation = TextUtils.safeOrFallback(locationCombo.getValue(), "All");
                            filterDuration = TextUtils.safeOrFallback(durationCombo.getValue(), "All");
                            filterMinPositions = parsedMin;
                            filterCompensation = TextUtils.safeOrFallback(compensationCombo.getValue(), "All");
                            filterTimeCommitment = TextUtils.safeOrFallback(timeCommitmentCombo.getValue(), "All");
                            filterExperienceLevel = TextUtils.safeOrFallback(experienceLevelCombo.getValue(), "All");
                            filterLanguage = TextUtils.safeOrFallback(languageCombo.getValue(), "All");

                            FilterBarHelper.updateFilterButton(filterBtn, countActiveFilters());
                            setCurrentPage(1);
                            refreshCards();
                        } catch (NumberFormatException exception) {
                            showMessage(
                                    Alert.AlertType.WARNING,
                                    "Invalid Number",
                                    "Please enter a valid whole number for Minimum Positions."
                            );
                        } catch (IllegalArgumentException exception) {
                            showMessage(
                                    Alert.AlertType.WARNING,
                                    "Invalid Filter",
                                    exception.getMessage()
                            );
                        }
                    }
            );

            FilterBarHelper.bindFilterToggle(
                    filterBtn,
                    filterPanel,
                    filtersExpanded,
                    expanded -> filtersExpanded = expanded
            );

            countLabel = FilterBarHelper.createCountLabel("");

            search.field.textProperty().addListener((obs, oldVal, newVal) -> {
                searchQuery = newVal == null ? "" : newVal.trim();
                setCurrentPage(1);
                refreshCards();
            });

            sortCombo.setOnAction(event -> {
                sortOption = sortCombo.getValue() == null ? "Best Match" : sortCombo.getValue();
                setCurrentPage(1);
                refreshCards();
            });

            return new VBox(14, toolbar, filterPanel, countLabel);
        }

        @Override
        protected List<Internship> filterInternships(List<Internship> source) {
            Set<String> keywords = collectStudentKeywords(context);
            boolean recommendedOnly = showScopeFilter() && "Recommended Matches".equals(selectedScope);
            return InternshipFilterUtils.filter(source, internship ->
                    (!recommendedOnly || recommendationStrategy.score(
                            internship,
                            keywords,
                            context.profileData,
                            StudentBrowseInternshipsController::loadOrgProfileCached
                    ) > 0)
                            && InternshipFilterUtils.matchesSearch(internship, searchQuery)
                            && InternshipFilterUtils.matchesArrangement(internship, selectedArrangement)
                            && InternshipFilterUtils.matchesPreferredField(internship, filterPreferredField)
                            && InternshipFilterUtils.matchesLocation(internship, filterLocation)
                            && InternshipFilterUtils.matchesDuration(internship, filterDuration)
                            && InternshipFilterUtils.matchesMinPositions(internship, filterMinPositions)
                            && InternshipFilterUtils.matchesCompensation(
                                    internship,
                                    filterCompensation,
                                    StudentBrowseInternshipsController::loadOrgProfileCached
                            )
                            && InternshipFilterUtils.matchesTimeCommitment(internship, filterTimeCommitment)
                            && InternshipFilterUtils.matchesExperienceLevel(internship, filterExperienceLevel)
                            && InternshipFilterUtils.matchesLanguage(internship, filterLanguage)
            );
        }

        @Override
        protected List<Internship> sortInternships(List<Internship> source) {
            if ("Best Match".equals(sortOption)) {
                Set<String> keywords = collectStudentKeywords(context);
                if (keywords.isEmpty() && (context.profileData == null || context.profileData.isEmpty())) {
                    return InternshipFilterUtils.sort(source, "Newest First");
                }
                List<Internship> copy = new ArrayList<>(source);
                copy.sort(Comparator.comparingInt(
                        (Internship i) -> recommendationStrategy.score(
                                i,
                                keywords,
                                context.profileData,
                                StudentBrowseInternshipsController::loadOrgProfileCached
                        )
                ).reversed());
                return copy;
            }
            return InternshipFilterUtils.sort(source, sortOption);
        }

        private Set<String> collectFieldOptions(List<Internship> all) {
            Set<String> fieldOptions = new LinkedHashSet<>();
            fieldOptions.add("All");
            for (Internship item : all) {
                if (!safe(item.getCategory()).isEmpty()) {
                    fieldOptions.add(item.getCategory().trim());
                }
                for (String token : safe(item.getPreferredFields()).split(",")) {
                    if (!token.trim().isEmpty()) {
                        fieldOptions.add(token.trim());
                    }
                }
            }
            return fieldOptions;
        }

        private int countActiveFilters() {
            int count = 0;
            if (showScopeFilter() && !"All Internships".equals(selectedScope)) count++;
            if (!isAll(selectedArrangement)) count++;
            if (!isAll(filterPreferredField)) count++;
            if (!isAll(filterLocation)) count++;
            if (!isAll(filterDuration)) count++;
            if (!isAll(filterCompensation)) count++;
            if (!isAll(filterTimeCommitment)) count++;
            if (!isAll(filterExperienceLevel)) count++;
            if (!isAll(filterLanguage)) count++;
            if (filterMinPositions > 0) count++;
            return count;
        }

        private static boolean isAll(String value) {
            return value == null || value.isBlank() || "All".equalsIgnoreCase(value.trim());
        }

        private static String formatResultCount(int count) {
            return count + (count == 1 ? " internship found" : " internships found");
        }
    }

    private static final class AllInternshipsPage extends FilterableInternshipPage {

        AllInternshipsPage(StudentDashboardContext context) {
            super(context);
        }

        @Override
        protected String getPageTitle() {
            return "Browse Internships";
        }

        @Override
        protected String getPageSubtitle() {
            return "Explore active internship opportunities and find your best match.";
        }

        @Override
        protected String getEmptyTitle() {
            return "No Internships Found";
        }

        @Override
        protected String getEmptyDescription() {
            return "Try adjusting your search keywords or clearing your active filters.";
        }

        @Override
        protected boolean showScopeFilter() {
            return true;
        }

        @Override
        protected List<Internship> loadInternships() {
            return loadActiveInternships();
        }
    }

    static Node buildSharedCard(
            StudentDashboardContext context,
            Internship internship,
            Runnable onBackToCaller,
            Runnable onSaveChanged
    ) {
        String studentEmail = context.currentStudent == null
                ? ""
                : context.currentStudent.getEmail();

        Label titleLabel = new Label(safeOrFallback(internship.getTitle(), "Untitled Internship"));
        titleLabel.setFont(AppFonts.sectionHeading());
        titleLabel.getStyleClass().add("browse-text-primary");
        titleLabel.setWrapText(true);

        Label companyLabel = new Label(safeOrFallback(internship.getOrganizationName(), "Organization"));
        companyLabel.setFont(AppFonts.description());
        companyLabel.getStyleClass().addAll("browse-text-muted", "clickable-profile-link");
        companyLabel.setCursor(Cursor.HAND);
        companyLabel.setOnMouseClicked(event -> {
            event.consume();
            if (!event.isSynthesized()) {
                StudentInternshipApplicationView.openOrganizationProfile(context, internship);
            }
        });
        companyLabel.setOnTouchReleased(event -> {
            event.consume();
            StudentInternshipApplicationView.openOrganizationProfile(context, internship);
        });

        VBox titleBlock = new VBox(3, titleLabel, companyLabel);
        HBox.setHgrow(titleBlock, Priority.ALWAYS);

        boolean initiallySaved = isSaved(studentEmail, internship.getInternshipId());
        Button bookmarkBtn = createBookmarkButton(initiallySaved);
        bookmarkBtn.setOnAction(event -> {
            boolean nowSaved = toggleSaved(studentEmail, internship.getInternshipId(), onSaveChanged);
            applyBookmarkStyle(bookmarkBtn, nowSaved);
        });

        String arrangement = safeOrFallback(internship.getWorkingArrangement(), "On-site");
        Label arrangementBadge = new Label(arrangement);
        arrangementBadge.setFont(AppFonts.badgeText());
        arrangementBadge.getStyleClass().add("browse-arrangement-badge");

        HBox rightHeader = new HBox(10, bookmarkBtn, arrangementBadge);
        rightHeader.setAlignment(Pos.CENTER_RIGHT);

        HBox topRow = new HBox(16, titleBlock, rightHeader);
        topRow.setAlignment(Pos.TOP_LEFT);

        Label descLabel = new Label(safeOrFallback(
                internship.getDescription(),
                "No description provided for this internship."
        ));
        descLabel.setFont(AppFonts.description());
        descLabel.getStyleClass().add("browse-text-secondary");
        descLabel.setWrapText(true);

        GridPane infoBox = new GridPane();
        infoBox.setHgap(16);
        infoBox.setVgap(8);
        infoBox.setPadding(new Insets(14));
        infoBox.getStyleClass().add("browse-info-box");

        for (int i = 0; i < 5; i++) {
            ColumnConstraints col = new ColumnConstraints();
            col.setPercentWidth(20);
            infoBox.getColumnConstraints().add(col);
        }

        infoBox.add(createInfoItem(FontAwesomeSolid.CALENDAR_ALT, "Deadline", formatDate(internship.getDeadline())), 0, 0);
        infoBox.add(createInfoItem(FontAwesomeSolid.USERS, "Positions", String.valueOf(internship.getAvailablePositions())), 1, 0);
        infoBox.add(createInfoItem(FontAwesomeSolid.CLOCK, "Duration", safeOrFallback(internship.getDuration(), "N/A")), 2, 0);
        infoBox.add(createInfoItem(FontAwesomeSolid.MAP_MARKED_ALT, "Location", safeOrFallback(internship.getLocation(), "N/A")), 3, 0);
        infoBox.add(createInfoItem(FontAwesomeSolid.BRIEFCASE, "Preferred Field", safeOrFallback(internship.getCategory(), "General")), 4, 0);

        Separator divider = new Separator();
        divider.getStyleClass().add("browse-card-divider");

        FlowPane skillsPane = new FlowPane(8, 8);
        String rawSkills = safe(internship.getRequiredSkills());
        if (!rawSkills.isEmpty()) {
            Arrays.stream(rawSkills.split(","))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .limit(5)
                    .forEach(skill -> skillsPane.getChildren().add(createSkillChip(skill)));
        }
        HBox.setHgrow(skillsPane, Priority.ALWAYS);

        FontIcon arrowIcon = createIcon(FontAwesomeSolid.ARROW_RIGHT, 11, "internship-details-arrow-icon");

        Button viewDetailsBtn = new Button("View Details");
        viewDetailsBtn.setGraphic(arrowIcon);
        viewDetailsBtn.setContentDisplay(ContentDisplay.RIGHT);
        viewDetailsBtn.setGraphicTextGap(6);
        viewDetailsBtn.setFont(AppFonts.compactButtonText());
        viewDetailsBtn.setCursor(Cursor.HAND);
        viewDetailsBtn.getStyleClass().add("browse-view-details-btn");
        viewDetailsBtn.setOnAction(event ->
                showDetailsFor(context, internship, onBackToCaller, onSaveChanged)
        );

        HBox footerRow = new HBox(12, skillsPane, viewDetailsBtn);
        footerRow.setAlignment(Pos.CENTER_LEFT);

        VBox card = new VBox(14, topRow, descLabel, infoBox, divider, footerRow);
        card.setPadding(new Insets(20));
        card.setMaxWidth(Double.MAX_VALUE);
        card.getStyleClass().add("browse-card");
        return card;
    }

    private static Button createBookmarkButton(boolean saved) {
        Button button = new Button();
        button.setCursor(Cursor.HAND);
        button.setGraphic(createIcon(FontAwesomeSolid.BOOKMARK, 13, "internship-bookmark-icon"));
        applyBookmarkStyle(button, saved);
        return button;
    }

    private static void applyBookmarkStyle(Button button, boolean saved) {
        button.getStyleClass().removeAll("internship-bookmark-button", "internship-bookmark-button-saved");
        button.getStyleClass().add(saved ? "internship-bookmark-button-saved" : "internship-bookmark-button");
    }

    static VBox createInfoItem(FontAwesomeSolid iconType, String title, String value) {
        FontIcon icon = createIcon(iconType, 13, "internship-info-icon");

        Label titleLabel = new Label(title);
        titleLabel.setFont(AppFonts.chipText());
        titleLabel.getStyleClass().add("browse-text-muted");

        HBox labelRow = new HBox(6, icon, titleLabel);
        labelRow.setAlignment(Pos.CENTER_LEFT);

        Label valueLabel = new Label(value);
        valueLabel.setFont(AppFonts.metaStrong());
        valueLabel.getStyleClass().add("browse-text-primary");
        valueLabel.setWrapText(true);

        return new VBox(4, labelRow, valueLabel);
    }

    private static Label createSkillChip(String text) {
        Label chip = new Label(text);
        chip.setFont(AppFonts.chipText());
        chip.getStyleClass().add("browse-skill-chip");
        return chip;
    }

    static void showDetailsFor(
            StudentDashboardContext context,
            Internship internship,
            Runnable onBack,
            Runnable onSaveChanged
    ) {
        StudentInternshipApplicationView.showDetailsFor(context, internship, onBack, onSaveChanged);
    }

    static String safe(String value) {
        return TextUtils.safe(value);
    }

    static String safeOrFallback(String value, String fallback) {
        return TextUtils.safeOrFallback(value, fallback);
    }
}
