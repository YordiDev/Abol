package com.abol.fxml.student;

import com.abol.common.AppFonts;
import com.abol.common.DashboardViews;
import com.abol.common.FilterBarHelper;
import com.abol.common.InternshipFilterUtils;
import com.abol.common.PaginationUtils;
import com.abol.common.PreferenceMatchStrategy;
import com.abol.common.ProfileDialogHelper;
import com.abol.common.ProfileOptions;
import com.abol.common.RecommendationStrategy;
import com.abol.common.TextUtils;
import com.abol.model.Application;
import com.abol.model.ApplicationStatus;
import com.abol.storage.ApplicationStorage;
import com.abol.model.Internship;
import com.abol.storage.InternshipStorage;
import com.abol.storage.NotificationStorage;
import com.abol.storage.OrganizationProfileStorage;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;
import org.kordamp.ikonli.javafx.FontIcon;

import static com.abol.fxml.student.StudentViews.*;

// Browse Internships hub: OOP page hierarchy, filters, file-backed saved store,
// shared card renderer, details view, and Google-Form-style apply page wired to ApplicationStorage.
public final class StudentBrowseInternshipsController {

    // ========================================
    // SHARED CONSTANTS & CACHES
    // ========================================

    static final int INTERNSHIPS_PER_PAGE = 10;
    private static final int MOTIVATION_MIN_CHARS = 50;
    private static final int MOTIVATION_MAX_CHARS = 1000;
    private static final int NOTES_MAX_CHARS = 300;
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd MMM yyyy");

    // Week 9: File separator ensures cross-platform path compatibility.
    private static final String SAVED_FILE_PATH =
            "data" + File.separator + "internships" + File.separator + "saved_internships.properties";

    private static final SavedInternshipStore SAVED_STORE = new SavedInternshipStore(SAVED_FILE_PATH);
    private static final Map<String, Properties> ORG_PROFILE_CACHE = new LinkedHashMap<>();

    private  StudentDashboardContext context;
    private  AllInternshipsPage allInternshipsPage;

    /**
     * Public no-arg constructor for Scene Builder and FXMLLoader.
     */
    public StudentBrowseInternshipsController() {
    }

    StudentBrowseInternshipsController(StudentDashboardContext context) {
        this.context = context;
        this.allInternshipsPage = new AllInternshipsPage(context);
    }

    void show() {
        allInternshipsPage.show();
    }

    // ========================================
    // CSS-BASED ICON HELPER
    // ========================================

    private static FontIcon createIcon(FontAwesomeSolid iconCode, int size, String styleClass) {
        FontIcon icon = new FontIcon(iconCode);
        icon.setIconSize(size);
        icon.getStyleClass().add(styleClass);
        return icon;
    }

    // ========================================
    // WEEK 8: USER-DEFINED EXCEPTIONS
    // ========================================

    static final class ApplicationValidationException extends RuntimeException {
        ApplicationValidationException(String message) {
            super(message);
        }
    }

    static final class SavedStorageException extends Exception {
        SavedStorageException(String message, Throwable cause) {
            super(message, cause);
        }
    }

    // ========================================
    // SAVED INTERNSHIPS STORE (FILE I/O)
    // ========================================

    static final class SavedInternshipStore {
        private final String filePath;

        SavedInternshipStore() {
            this(SAVED_FILE_PATH);
        }

        SavedInternshipStore(String filePath) {
            if (filePath == null || filePath.isBlank()) {
                throw new IllegalArgumentException("Saved internships file path cannot be empty.");
            }
            this.filePath = filePath;
        }

        private File getFile() {
            return new File(filePath);
        }

        Set<String> getSavedIds(String studentEmail) {
            if (studentEmail == null || studentEmail.isBlank()) {
                return new LinkedHashSet<>();
            }
            String key = normalizeEmail(studentEmail);
            try {
                Map<String, Set<String>> all = readAll();
                return new LinkedHashSet<>(all.getOrDefault(key, new LinkedHashSet<>()));
            } catch (SavedStorageException exception) {
                return new LinkedHashSet<>();
            }
        }

        boolean isSaved(String studentEmail, String internshipId) {
            if (internshipId == null || internshipId.isBlank()) {
                return false;
            }
            return getSavedIds(studentEmail).contains(internshipId.trim());
        }

        boolean toggle(String studentEmail, String internshipId) throws SavedStorageException {
            if (studentEmail == null || studentEmail.isBlank()
                    || internshipId == null || internshipId.isBlank()) {
                throw new IllegalArgumentException("Student email and internship ID are required.");
            }

            String emailKey = normalizeEmail(studentEmail);
            String cleanId = internshipId.trim();

            Map<String, Set<String>> all = readAll();
            Set<String> ids = all.computeIfAbsent(emailKey, k -> new LinkedHashSet<>());

            boolean nowSaved;
            if (ids.contains(cleanId)) {
                ids.remove(cleanId);
                nowSaved = false;
            } else {
                ids.add(cleanId);
                nowSaved = true;
            }

            writeAll(all);
            return nowSaved;
        }

        private Map<String, Set<String>> readAll() throws SavedStorageException {
            Map<String, Set<String>> data = new LinkedHashMap<>();
            File file = getFile();

            if (!file.exists() || file.length() == 0) {
                return data;
            }

            try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    String trimmed = line.trim();
                    if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                        continue;
                    }

                    int separatorIndex = findUnescapedEquals(trimmed);
                    if (separatorIndex <= 0) {
                        continue;
                    }

                    String rawEmail = trimmed.substring(0, separatorIndex)
                            .replace("\\:", ":")
                            .replace("\\=", "=")
                            .trim();
                    String rawIds = trimmed.substring(separatorIndex + 1).trim();

                    Set<String> idSet = Arrays.stream(rawIds.split(","))
                            .map(String::trim)
                            .filter(id -> !id.isEmpty())
                            .collect(Collectors.toCollection(LinkedHashSet::new));

                    if (!rawEmail.isEmpty()) {
                        data.put(normalizeEmail(rawEmail), idSet);
                    }
                }
            } catch (FileNotFoundException exception) {
                return data;
            } catch (IOException exception) {
                throw new SavedStorageException("Could not read saved internships file.", exception);
            }

            return data;
        }

        private void writeAll(Map<String, Set<String>> data) throws SavedStorageException {
            File file = getFile();
            File parent = file.getParentFile();

            if (parent != null && !parent.exists() && !parent.mkdirs()) {
                throw new SavedStorageException(
                        "Unable to create directory: " + parent.getAbsolutePath(),
                        null
                );
            }

            try (BufferedWriter writer = new BufferedWriter(new FileWriter(file, false))) {
                writer.write("# ABOL Saved Internships");
                writer.newLine();

                for (Map.Entry<String, Set<String>> entry : data.entrySet()) {
                    String joined = String.join(",", entry.getValue());
                    if (!joined.isEmpty()) {
                        writer.write(entry.getKey() + "=" + joined);
                        writer.newLine();
                    }
                }
            } catch (IOException exception) {
                throw new SavedStorageException("Could not write saved internships file.", exception);
            }
        }

        private int findUnescapedEquals(String line) {
            for (int i = 0; i < line.length(); i++) {
                if (line.charAt(i) == '=' && (i == 0 || line.charAt(i - 1) != '\\')) {
                    return i;
                }
            }
            return -1;
        }

        private String normalizeEmail(String email) {
            return email.trim().toLowerCase();
        }
    }

    // ========================================
    // SHARED STATIC SAVED, APPLICATION & DATA HELPERS
    // ========================================

    static boolean isSaved(String studentEmail, String internshipId) {
        return SAVED_STORE.isSaved(studentEmail, internshipId);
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
        Set<String> savedIds = SAVED_STORE.getSavedIds(studentEmail);
        if (savedIds.isEmpty()) {
            return new ArrayList<>();
        }

        return loadActiveInternships().stream()
                .filter(internship -> savedIds.contains(safe(internship.getInternshipId())))
                .collect(Collectors.toList());
    }

    static boolean toggleSaved(String studentEmail, String internshipId, Runnable onSaveChanged) {
        try {
            boolean nowSaved = SAVED_STORE.toggle(studentEmail, internshipId);
            if (onSaveChanged != null) {
                onSaveChanged.run();
            }
            return nowSaved;
        } catch (SavedStorageException exception) {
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
        String key = orgEmail.trim().toLowerCase();
        if (ORG_PROFILE_CACHE.containsKey(key)) {
            return ORG_PROFILE_CACHE.get(key);
        }

        Properties profile;
        try {
            profile = OrganizationProfileStorage.loadProfile(orgEmail);
        } catch (IOException exception) {
            profile = new Properties();
        }
        ORG_PROFILE_CACHE.put(key, profile);
        return profile;
    }

    static String formatDate(LocalDate date) {
        return date == null ? "Not specified" : date.format(DATE_FORMAT);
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

    // ========================================
    // ABSTRACT BASE PAGE CLASS
    // ========================================

    /**
     * Template Method pattern base class for student internship listing pages.
     * Defines the shared toolbar, pagination, and card-rendering flow while subclasses
     * provide page-specific titles, empty states, loading, filtering, and sorting.
     */
    abstract static class StudentInternshipPage {
        protected final StudentDashboardContext context;
        protected VBox cardsContainer;
        protected Label pageLabel;
        protected Button prevButton;
        protected Button nextButton;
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

            HBox paginationBar = buildPaginationBar();

            context.pageContent.getChildren().addAll(cardsContainer, paginationBar);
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

            if (processed.isEmpty()) {
                cardsContainer.getChildren().add(
                        emptyCard(getEmptyTitle(), getEmptyDescription())
                );
                updatePaginationUI(1, 1);
                return;
            }

            PaginationUtils.PageResult<Internship> pageResult =
                    PaginationUtils.paginate(processed, currentPage, INTERNSHIPS_PER_PAGE);
            currentPage = pageResult.getCurrentPage();

            for (Internship internship : pageResult.getItems()) {
                Node card = buildSharedCard(
                        context,
                        internship,
                        this::show,
                        this::onAfterSaveToggled
                );
                cardsContainer.getChildren().add(card);
            }

            updatePaginationUI(pageResult.getCurrentPage(), pageResult.getTotalPages());
        }

        private HBox buildPaginationBar() {
            prevButton = createPaginationButton(FontAwesomeSolid.ARROW_LEFT);
            nextButton = createPaginationButton(FontAwesomeSolid.ARROW_RIGHT);

            prevButton.setOnAction(event -> {
                if (currentPage > 1) {
                    currentPage--;
                    refreshCards();
                    context.scrollToTop();
                }
            });

            nextButton.setOnAction(event -> {
                currentPage++;
                refreshCards();
                context.scrollToTop();
            });

            pageLabel = new Label("Page 1 of 1");
            pageLabel.setFont(AppFonts.metaStrong());
            pageLabel.getStyleClass().add("browse-page-label");

            HBox bar = new HBox(14, prevButton, pageLabel, nextButton);
            bar.setAlignment(Pos.CENTER);
            bar.setPadding(new Insets(10, 0, 12, 0));
            return bar;
        }

        private Button createPaginationButton(FontAwesomeSolid iconType) {
            FontIcon icon = createIcon(iconType, 12, "internship-pagination-icon");

            Button button = new Button();
            button.setGraphic(icon);
            button.getStyleClass().add("internship-pagination-button");
            button.setCursor(Cursor.HAND);
            return button;
        }

        private void updatePaginationUI(int page, int totalPages) {
            if (pageLabel != null) {
                pageLabel.setText("Page " + page + " of " + totalPages);
            }
            if (prevButton != null) {
                prevButton.setDisable(page <= 1);
                prevButton.setOpacity(page <= 1 ? 0.45 : 1.0);
            }
            if (nextButton != null) {
                nextButton.setDisable(page >= totalPages);
                nextButton.setOpacity(page >= totalPages ? 0.45 : 1.0);
            }
        }
    }

    // ========================================
    // BROWSE ALL INTERNSHIPS PAGE SUBCLASS
    // ========================================

    private static final class AllInternshipsPage extends StudentInternshipPage {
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
        protected List<Internship> loadInternships() {
            return loadActiveInternships();
        }

        @Override
        protected void onResultsUpdated(int totalCount) {
            if (countLabel != null) {
                countLabel.setText(formatResultCount(totalCount));
            }
        }

        @Override
        protected Node buildControlsBar() {
            FilterBarHelper.SearchBox search = FilterBarHelper.createSearchBox(
                    "Search internships by title, organization, or skill...",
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

            List<Internship> all = loadActiveInternships();
            Set<String> fieldOptions = collectFieldOptions(all);
            Set<String> locationOptions = InternshipFilterUtils.distinctValues(all, Internship::getLocation);
            Set<String> durationOptions = InternshipFilterUtils.distinctValues(all, Internship::getDuration);

            ComboBox<String> scopeCombo = FilterBarHelper.createFilterCombo(
                    selectedScope,
                    "All Internships",
                    "Recommended Matches"
            );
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
            grid.add(FilterBarHelper.labeledFilter("View", scopeCombo), 0, 0);
            grid.add(FilterBarHelper.labeledFilter("Working Arrangement", arrangementCombo), 1, 0);
            grid.add(FilterBarHelper.labeledFilter("Preferred Field", preferredFieldsCombo), 2, 0);
            grid.add(FilterBarHelper.labeledFilter("Location", locationCombo), 0, 1);
            grid.add(FilterBarHelper.labeledFilter("Duration", durationCombo), 1, 1);
            grid.add(FilterBarHelper.labeledFilter("Compensation", compensationCombo), 2, 1);
            grid.add(FilterBarHelper.labeledFilter("Time Commitment", timeCommitmentCombo), 0, 2);
            grid.add(FilterBarHelper.labeledFilter("Experience Level", experienceLevelCombo), 1, 2);
            grid.add(FilterBarHelper.labeledFilter("Language", languageCombo), 2, 2);
            grid.add(FilterBarHelper.labeledFilter("Minimum Positions", minPositionsField), 0, 3);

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
                        scopeCombo.setValue("All Internships");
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

                            selectedScope = TextUtils.safeOrFallback(scopeCombo.getValue(), "All Internships");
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

        private final RecommendationStrategy recommendationStrategy = new PreferenceMatchStrategy();

        @Override
        protected List<Internship> filterInternships(List<Internship> source) {
            Set<String> keywords = collectStudentKeywords(context);
            boolean recommendedOnly = "Recommended Matches".equals(selectedScope);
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
            if (!"All Internships".equals(selectedScope)) count++;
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

    // ========================================
    // SHARED ORGANIZATION-STYLE CARD BUILDER
    // ========================================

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
                openOrganizationProfile(context, internship);
            }
        });
        companyLabel.setOnTouchReleased(event -> {
            event.consume();
            openOrganizationProfile(context, internship);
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

    private static VBox createInfoItem(FontAwesomeSolid iconType, String title, String value) {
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

    // ========================================
    // INTERNSHIP DETAILS VIEW
    // ========================================

    static void showDetailsFor(
            StudentDashboardContext context,
            Internship internship,
            Runnable onBack,
            Runnable onSaveChanged
    ) {
        context.pageContent.getChildren().clear();
        context.scrollToTop();

        String studentEmail = context.currentStudent == null
                ? ""
                : context.currentStudent.getEmail();

        Button backBtn = DashboardViews.backLink("Back");
        backBtn.setOnAction(event -> {
            if (onBack != null) {
                onBack.run();
            }
        });

        Label title = new Label(safeOrFallback(internship.getTitle(), "Untitled Internship"));
        title.setFont(AppFonts.pageHeading());
        title.getStyleClass().add("browse-text-primary");
        title.setWrapText(true);

        Label company = new Label(safeOrFallback(internship.getOrganizationName(), "Organization"));
        company.setFont(AppFonts.description());
        company.getStyleClass().addAll("browse-text-muted", "clickable-profile-link");
        company.setCursor(Cursor.HAND);
        company.setOnMouseClicked(event -> {
            event.consume();
            if (!event.isSynthesized()) {
                openOrganizationProfile(context, internship);
            }
        });
        company.setOnTouchReleased(event -> {
            event.consume();
            openOrganizationProfile(context, internship);
        });

        GridPane infoGrid = new GridPane();
        infoGrid.setHgap(18);
        infoGrid.setVgap(12);
        infoGrid.setPadding(new Insets(14));
        infoGrid.getStyleClass().add("browse-info-box");
        for (int i = 0; i < 5; i++) {
            ColumnConstraints col = new ColumnConstraints();
            col.setPercentWidth(20);
            infoGrid.getColumnConstraints().add(col);
        }
        infoGrid.add(createInfoItem(FontAwesomeSolid.CALENDAR_ALT, "Deadline", formatDate(internship.getDeadline())), 0, 0);
        infoGrid.add(createInfoItem(FontAwesomeSolid.USERS, "Positions", String.valueOf(internship.getAvailablePositions())), 1, 0);
        infoGrid.add(createInfoItem(FontAwesomeSolid.CLOCK, "Duration", safeOrFallback(internship.getDuration(), "N/A")), 2, 0);
        infoGrid.add(createInfoItem(FontAwesomeSolid.MAP_MARKED_ALT, "Location", safeOrFallback(internship.getLocation(), "N/A")), 3, 0);
        infoGrid.add(createInfoItem(FontAwesomeSolid.BRIEFCASE, "Preferred Field", safeOrFallback(internship.getCategory(), "General")), 4, 0);

        VBox contentCard = new VBox(18);
        contentCard.setPadding(new Insets(24));
        contentCard.getStyleClass().add("browse-details-card");

        contentCard.getChildren().addAll(new VBox(4, title, company), infoGrid);

        Consumer<VBox> addSection = section -> contentCard.getChildren().add(section);
        addSection.accept(createDetailSection("Description", safeOrFallback(internship.getDescription(), "Not specified.")));
        addSection.accept(createDetailSection("Qualifications", safeOrFallback(internship.getQualifications(), "Not specified.")));
        addSection.accept(createDetailSection("Required Skills", safeOrFallback(internship.getRequiredSkills(), "Not specified.")));
        addSection.accept(createDetailSection("Preferred Fields", safeOrFallback(internship.getPreferredFields(), safeOrFallback(internship.getCategory(), "Not specified."))));

        StringBuilder terms = new StringBuilder();
        if (!safe(internship.getCompensation()).isEmpty()) {
            terms.append("Compensation: ").append(internship.getCompensation()).append("\n");
        }
        if (!safe(internship.getTimeCommitment()).isEmpty()) {
            terms.append("Time Commitment: ").append(internship.getTimeCommitment()).append("\n");
        }
        if (!safe(internship.getExperienceLevel()).isEmpty()) {
            terms.append("Experience Level: ").append(internship.getExperienceLevel()).append("\n");
        }
        if (!safe(internship.getLanguages()).isEmpty()) {
            terms.append("Languages: ").append(internship.getLanguages());
        }
        if (terms.length() > 0) {
            addSection.accept(createDetailSection("Role Details", terms.toString().trim()));
        }

        Properties orgProfile = loadOrgProfileCached(internship.getOrganizationEmail());
        if (orgProfile != null && !orgProfile.isEmpty()) {
            String orgIndustry = safe(orgProfile.getProperty("industry", ""));
            String orgComp = safe(orgProfile.getProperty("compensation", ""));
            String orgWebsite = safe(orgProfile.getProperty("website", ""));
            String orgBenefits = safe(orgProfile.getProperty("benefits", ""));

            StringBuilder about = new StringBuilder();
            if (!orgIndustry.isEmpty()) about.append("Industry: ").append(orgIndustry).append("\n");
            if (!orgComp.isEmpty()) about.append("Compensation: ").append(orgComp).append("\n");
            if (!orgWebsite.isEmpty()) about.append("Website: ").append(orgWebsite).append("\n");
            if (!orgBenefits.isEmpty()) about.append("Benefits: ").append(orgBenefits);

            if (about.length() > 0) {
                addSection.accept(createDetailSection("About The Organization", about.toString().trim()));
            }
        }

        // Bottom Actions: Save Internship on LEFT, Apply Now / Applied on RIGHT
        boolean savedNow = isSaved(studentEmail, internship.getInternshipId());
        Button saveBtn = new Button(savedNow ? "Saved" : "Save Internship");
        saveBtn.setGraphic(createIcon(FontAwesomeSolid.BOOKMARK, 13, "internship-save-icon"));
        saveBtn.setGraphicTextGap(8);
        saveBtn.setFont(AppFonts.buttonText());
        saveBtn.setCursor(Cursor.HAND);
        updateDetailsSaveButton(saveBtn, savedNow);
        saveBtn.setOnAction(event -> {
            boolean updated = toggleSaved(studentEmail, internship.getInternshipId(), onSaveChanged);
            updateDetailsSaveButton(saveBtn, updated);
        });

        boolean alreadyApplied = hasAlreadyApplied(studentEmail, internship.getInternshipId());
        Button applyBtn = primaryButton(alreadyApplied ? "Applied" : "Apply Now");
        if (alreadyApplied) {
            applyBtn.setDisable(true);
            applyBtn.setOpacity(0.65);
        } else {
            applyBtn.setOnAction(event ->
                    showApplyForm(context, internship, () -> showDetailsFor(context, internship, onBack, onSaveChanged))
            );
        }

        Button orgProfileBtn = createButton("Organization Profile", "secondary-action-button", 12);
        orgProfileBtn.setCursor(Cursor.HAND);
        orgProfileBtn.setOnAction(event -> openOrganizationProfile(context, internship));

        Region actionSpacer = new Region();
        HBox.setHgrow(actionSpacer, Priority.ALWAYS);
        HBox actionBar = new HBox(12, saveBtn, orgProfileBtn, actionSpacer, applyBtn);
        actionBar.setAlignment(Pos.CENTER_LEFT);
        actionBar.setPadding(new Insets(10, 0, 0, 0));

        contentCard.getChildren().addAll(new Separator(), actionBar);

        context.pageContent.getChildren().addAll(backBtn, contentCard);
    }

    private static void openOrganizationProfile(StudentDashboardContext context, Internship internship) {
        if (context == null || internship == null) {
            return;
        }
        String studentEmail = context.currentStudent == null
                ? ""
                : safe(context.currentStudent.getEmail());
        ProfileDialogHelper.showOrganizationProfile(
                internship.getOrganizationEmail(),
                studentEmail,
                context.currentStudentName(),
                "STUDENT",
                context.openMessagesHandler,
                context.notificationRefresher
        );
    }

    private static void updateDetailsSaveButton(Button button, boolean saved) {
        button.setText(saved ? "Saved" : "Save Internship");
        button.getStyleClass().removeAll("internship-save-button", "internship-save-button-saved");
        button.getStyleClass().add(saved ? "internship-save-button-saved" : "internship-save-button");
    }

    private static VBox createDetailSection(String headingText, String contentText) {
        Label headingLabel = new Label(headingText);
        headingLabel.setFont(AppFonts.cardTitle());
        headingLabel.getStyleClass().add("browse-text-primary");

        Label bodyLabel = new Label(contentText);
        bodyLabel.setFont(AppFonts.description());
        bodyLabel.getStyleClass().add("browse-text-secondary");
        bodyLabel.setWrapText(true);

        return new VBox(6, headingLabel, bodyLabel);
    }

    // ========================================
    // GOOGLE-FORM-STYLE APPLY NOW VIEW
    // ========================================

    private static void showApplyForm(
            StudentDashboardContext context,
            Internship internship,
            Runnable onBackToDetails
    ) {
        context.pageContent.getChildren().clear();
        context.scrollToTop();

        Button backBtn = DashboardViews.backLink("Back to Details");
        backBtn.setOnAction(event -> {
            if (onBackToDetails != null) {
                onBackToDetails.run();
            }
        });

        VBox formWrapper = new VBox(16);
        formWrapper.setMaxWidth(760);

        Label formTitle = new Label("Apply for " + safeOrFallback(internship.getTitle(), "Internship"));
        formTitle.setFont(AppFonts.pageHeading());
        formTitle.getStyleClass().add("browse-text-primary");
        formTitle.setWrapText(true);

        Label formSub = new Label(
                safeOrFallback(internship.getOrganizationName(), "Organization")
                        + "  •  " + safeOrFallback(internship.getLocation(), "Location N/A")
        );
        formSub.setFont(AppFonts.description());
        formSub.getStyleClass().add("browse-text-secondary");

        Label reqHint = new Label("* Indicates required question");
        reqHint.setFont(AppFonts.metaText());
        reqHint.getStyleClass().add("browse-required-text");

        VBox headerCard = new VBox(8, formTitle, formSub, new Separator(), reqHint);
        headerCard.setPadding(new Insets(20, 24, 20, 24));
        headerCard.getStyleClass().add("browse-form-header-card");

        String fullName = context.profileData.getProperty(
                "fullName",
                context.currentStudent == null
                        ? ""
                        : (safe(context.currentStudent.getFirstName()) + " " + safe(context.currentStudent.getLastName())).trim()
        );
        String email = context.currentStudent == null ? "" : safe(context.currentStudent.getEmail());

        TextField nameField = createFlatTextField(fullName, "Full Name");
        nameField.setEditable(false);

        TextField emailField = createFlatTextField(email, "Email Address");
        emailField.setEditable(false);

        VBox applicantCard = createFormCard(
                "Applicant Details",
                false,
                new VBox(10,
                        labeledInput("Full Name", nameField),
                        labeledInput("Email Address", emailField)
                )
        );

        String defaultPhone = context.profileData.getProperty("phoneNumber", "");
        TextField phoneField = createFlatTextField(defaultPhone, "e.g., +251 911 234 567");
        VBox phoneCard = createFormCard("Phone Number", true, phoneField);

        DatePicker startDatePicker = new DatePicker();
        startDatePicker.setPromptText("Select your earliest start date");
        startDatePicker.setMaxWidth(Double.MAX_VALUE);
        startDatePicker.getStyleClass().add("flat-input");
        if (startDatePicker.getEditor() != null) {
            startDatePicker.getEditor().setFont(AppFonts.inputText());
        }
        VBox startDateCard = createFormCard("Earliest Start Date", true, startDatePicker);

        String defaultPortfolio = context.profileData.getProperty("portfolioUrl", "");
        TextField portfolioField = createFlatTextField(defaultPortfolio, "https://github.com/yourusername");
        VBox portfolioCard = createFormCard("Portfolio / GitHub Link (Optional)", false, portfolioField);

        TextArea motivationArea = createFlatTextArea("Write why you are a great fit for this internship (min 50 characters)...");
        StackPane motivationBox = wrapTextAreaWithCountdown(motivationArea, MOTIVATION_MAX_CHARS);
        VBox motivationCard = createFormCard("Motivation Letter", true, motivationBox);

        TextArea notesArea = createFlatTextArea("Any additional details you'd like to share...");
        StackPane notesBox = wrapTextAreaWithCountdown(notesArea, NOTES_MAX_CHARS);
        VBox notesCard = createFormCard("Additional Notes (Optional)", false, notesBox);

        Button submitBtn = primaryButton("Submit Application");
        submitBtn.setOnAction(event -> {
            try {
                String studentEmail = context.currentStudent == null
                        ? ""
                        : safe(context.currentStudent.getEmail());

                if (studentEmail.isEmpty()) {
                    throw new ApplicationValidationException("Student session expired. Please log in again.");
                }

                if (hasAlreadyApplied(studentEmail, internship.getInternshipId())) {
                    throw new ApplicationValidationException("You have already applied to this internship.");
                }

                validateApplicationForm(
                        phoneField.getText(),
                        startDatePicker.getValue(),
                        portfolioField.getText(),
                        motivationArea.getText()
                );

                StringBuilder coverLetter = new StringBuilder();
                coverLetter.append("Phone: ").append(safe(phoneField.getText())).append("\n");
                coverLetter.append("Earliest Start Date: ").append(startDatePicker.getValue()).append("\n");
                String portfolio = safe(portfolioField.getText());
                if (!portfolio.isEmpty()) {
                    coverLetter.append("Portfolio / GitHub: ").append(portfolio).append("\n");
                }
                coverLetter.append("\nMotivation Letter:\n").append(safe(motivationArea.getText()));

                String notes = safe(notesArea.getText());
                if (!notes.isEmpty()) {
                    coverLetter.append("\n\nAdditional Notes:\n").append(notes);
                }

                Application application = new Application(
                        ApplicationStorage.generateApplicationId(),
                        internship.getInternshipId(),
                        studentEmail,
                        coverLetter.toString(),
                        "",
                        LocalDate.now(),
                        ApplicationStatus.NEW,
                        ""
                );

                ApplicationStorage.saveApplication(application);

                String studentDisplay = safeOrFallback(fullName, studentEmail);
                NotificationStorage.create(
                        internship.getOrganizationEmail(),
                        "APPLICATION",
                        "New Application Received",
                        studentDisplay + " applied for \"" + safeOrFallback(internship.getTitle(), "Internship") + "\"."
                );

                showMessage(
                        Alert.AlertType.INFORMATION,
                        "Application Submitted",
                        "Your application for \"" + safeOrFallback(internship.getTitle(), "Internship")
                                + "\" has been submitted successfully."
                );

                if (onBackToDetails != null) {
                    onBackToDetails.run();
                }

            } catch (ApplicationValidationException exception) {
                showMessage(
                        Alert.AlertType.WARNING,
                        "Validation Error",
                        exception.getMessage()
                );
            } catch (IOException exception) {
                showMessage(
                        Alert.AlertType.ERROR,
                        "Submission Error",
                        "Could not save your application. Please try again."
                );
            }
        });

        HBox footer = new HBox(submitBtn);
        footer.setAlignment(Pos.CENTER_RIGHT);
        footer.setPadding(new Insets(4, 0, 20, 0));

        formWrapper.getChildren().addAll(
                headerCard,
                applicantCard,
                phoneCard,
                startDateCard,
                portfolioCard,
                motivationCard,
                notesCard,
                footer
        );

        HBox centeredContainer = new HBox(formWrapper);
        centeredContainer.setAlignment(Pos.TOP_CENTER);
        HBox.setHgrow(formWrapper, Priority.ALWAYS);

        context.pageContent.getChildren().addAll(backBtn, centeredContainer);
    }

    private static void validateApplicationForm(
            String phone,
            LocalDate startDate,
            String portfolioUrl,
            String motivation
    ) {
        if (phone == null || phone.trim().isEmpty()) {
            throw new ApplicationValidationException("Please enter your phone number.");
        }
        if (startDate == null) {
            throw new ApplicationValidationException("Please select your earliest start date.");
        }
        if (startDate.isBefore(LocalDate.now())) {
            throw new ApplicationValidationException("Earliest start date cannot be in the past.");
        }
        if (portfolioUrl != null && !portfolioUrl.trim().isEmpty()) {
            String trimmedUrl = portfolioUrl.trim().toLowerCase();
            if (!trimmedUrl.startsWith("http://") && !trimmedUrl.startsWith("https://")) {
                throw new ApplicationValidationException("Portfolio/GitHub link must start with http:// or https://");
            }
        }
        String trimmedMotivation = motivation == null ? "" : motivation.trim();
        if (trimmedMotivation.length() < MOTIVATION_MIN_CHARS) {
            throw new ApplicationValidationException(
                    "Motivation letter must be at least " + MOTIVATION_MIN_CHARS + " characters."
            );
        }
    }

    private static VBox createFormCard(String title, boolean required, Node input) {
        Label titleLabel = new Label(title);
        titleLabel.setFont(AppFonts.cardTitle());
        titleLabel.getStyleClass().add("browse-text-primary");

        HBox titleRow = new HBox(4, titleLabel);
        titleRow.setAlignment(Pos.CENTER_LEFT);
        if (required) {
            Label star = new Label("*");
            star.setFont(AppFonts.cardTitle());
            star.getStyleClass().add("browse-required-text");
            titleRow.getChildren().add(star);
        }

        VBox card = new VBox(10, titleRow, input);
        card.setPadding(new Insets(20));
        card.getStyleClass().add("content-card");
        return card;
    }

    private static VBox labeledInput(String labelText, Node node) {
        Label label = new Label(labelText);
        label.setFont(AppFonts.fieldLabel());
        label.getStyleClass().add("browse-text-muted");
        return new VBox(4, label, node);
    }

    // Flat white bordered TextField styled via CSS class to prevent double inner focus box.
    private static TextField createFlatTextField(String initialValue, String prompt) {
        TextField field = new TextField(initialValue == null ? "" : initialValue);
        field.setPromptText(prompt);
        field.setFont(AppFonts.inputText());
        field.getStyleClass().add("flat-input");
        return field;
    }

    // Flat white bordered TextArea styled via CSS class to prevent double inner focus box.
    private static TextArea createFlatTextArea(String prompt) {
        TextArea area = new TextArea();
        area.setPromptText(prompt);
        area.setWrapText(true);
        area.setPrefRowCount(4);
        area.setFont(AppFonts.inputText());
        area.getStyleClass().addAll("flat-input", "flat-text-area");
        return area;
    }

    private static StackPane wrapTextAreaWithCountdown(TextArea area, int maxChars) {
        Label counter = new Label(maxChars + " left");
        counter.setFont(AppFonts.chipText());
        counter.getStyleClass().add("browse-counter");
        counter.setMouseTransparent(true);

        area.textProperty().addListener((obs, oldVal, newVal) -> {
            String text = newVal == null ? "" : newVal;
            if (text.length() > maxChars) {
                area.setText(text.substring(0, maxChars));
                return;
            }
            int remaining = maxChars - text.length();
            counter.setText(remaining + " left");
            counter.getStyleClass().removeAll("browse-counter", "browse-counter-warning");
            counter.getStyleClass().add(remaining <= 20 ? "browse-counter-warning" : "browse-counter");
        });

        StackPane stack = new StackPane(area, counter);
        StackPane.setAlignment(counter, Pos.BOTTOM_RIGHT);
        StackPane.setMargin(counter, new Insets(0, 12, 8, 0));
        return stack;
    }

    // ========================================
    // STRING HELPERS
    // ========================================

    static String safe(String value) {
        return TextUtils.safe(value);
    }

    static String safeOrFallback(String value, String fallback) {
        return TextUtils.safeOrFallback(value, fallback);
    }
}
