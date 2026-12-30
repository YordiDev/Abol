package com.abol.fxml.organization;

import com.abol.common.AlertUtils;
import com.abol.common.AppFonts;
import com.abol.common.DashboardViews;
import com.abol.common.FilterBarHelper;
import com.abol.common.MessageRequestHelper;
import com.abol.common.PaginationUtils;
import com.abol.common.PaginationUtils.PageResult;
import com.abol.common.ProfileOptions;
import com.abol.common.ReviewsPanelHelper;
import com.abol.common.TextUtils;
import com.abol.model.Internship;
import com.abol.model.Review;
import com.abol.model.Student;
import com.abol.storage.ReviewStorage;
import com.abol.storage.StudentProfileStorage;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.function.Function;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;
import org.kordamp.ikonli.javafx.FontIcon;

/**
 * Organization Find Students page: skill matching plus searchable, filterable, sortable,
 * paginated student directory with profile details and direct messaging.
 */
public final class OrganizationFindStudentsController {

    static final String SCOPE_ALL_STUDENTS = "All Students";
    static final String SCOPE_RECOMMENDED_MATCHES = "Recommended Matches";

    private static final String ALL = "All";
    private static final int PAGE_SIZE = 6;

    private OrganizationDashboardContext context;
    private OrganizationDashboardController dashboard;

    private boolean filtersExpanded = false;
    private String searchQuery = "";
    private String selectedUniversity = ALL;
    private String selectedField = ALL;
    private String selectedYear = ALL;
    private String selectedAvailability = ALL;
    private String selectedLocation = ALL;
    private String selectedWorkMode = ALL;
    private String selectedCompensation = ALL;
    private String selectedTimeCommitment = ALL;
    private String selectedExperienceLevel = ALL;
    private String selectedLanguage = ALL;
    private String selectedScope = SCOPE_ALL_STUDENTS;
    private String selectedSort = "Best Match";
    private int currentPage = 1;

    private final Map<String, Properties> profileCache = new HashMap<>();

    /**
     * Public no-arg constructor for Scene Builder and FXMLLoader.
     */
    public OrganizationFindStudentsController() {
    }

    OrganizationFindStudentsController(OrganizationDashboardContext context) {
        this(context, null);
    }

    OrganizationFindStudentsController(
            OrganizationDashboardContext context,
            OrganizationDashboardController dashboard
    ) {
        this.context = context;
        this.dashboard = dashboard;
    }

    private static final class StudentCardData {
        final Student student;
        final String fullName;
        final String email;
        final String phoneNumber;
        final String headline;
        final String university;
        final String fieldOfStudy;
        final String academicYear;
        final String graduationYear;
        final String availabilityStatus;
        final String skills;
        final String biography;
        final String experience;
        final String languages;
        final String address;
        final String preferredLocation;
        final String preferredWorkMode;
        final String preferredCompensation;
        final String preferredTimeCommitment;
        final String experienceLevel;
        final String portfolioUrl;
        final String linkedInUrl;
        final List<String> matchingSkills;

        StudentCardData(Student student, Properties profile, List<String> matchingSkills) {
            this.student = student;
            this.email = TextUtils.safe(student.getEmail());
            this.phoneNumber = TextUtils.safe(profile.getProperty("phoneNumber", ""));
            String fallbackName = (TextUtils.safe(student.getFirstName())
                    + " " + TextUtils.safe(student.getLastName())).trim();
            this.fullName = TextUtils.safeOrFallback(
                    profile.getProperty("fullName", fallbackName),
                    email
            );
            this.headline = TextUtils.safe(profile.getProperty("headline", ""));
            this.university = TextUtils.safeOrFallback(
                    profile.getProperty("university", student.getUniversity()),
                    "Not specified"
            );
            this.fieldOfStudy = TextUtils.safeOrFallback(
                    profile.getProperty("fieldOfStudy", student.getFieldOfStudy()),
                    "Not specified"
            );
            this.academicYear = TextUtils.safe(profile.getProperty("academicYear", ""));
            this.graduationYear = TextUtils.safe(profile.getProperty("graduationYear", ""));
            this.availabilityStatus = TextUtils.safe(profile.getProperty("availabilityStatus", ""));
            this.skills = TextUtils.safe(profile.getProperty("skills", ""));
            this.biography = TextUtils.safe(profile.getProperty("biography", ""));
            this.experience = TextUtils.safe(profile.getProperty("experience", ""));
            this.languages = TextUtils.safe(profile.getProperty("languages", ""));
            this.address = TextUtils.safe(profile.getProperty("address", ""));
            this.preferredLocation = TextUtils.safe(profile.getProperty("preferredLocation", ""));
            this.preferredWorkMode = TextUtils.safe(profile.getProperty("preferredWorkMode", ""));
            this.preferredCompensation = TextUtils.safe(profile.getProperty("preferredCompensation", ""));
            this.preferredTimeCommitment = TextUtils.safe(profile.getProperty("preferredTimeCommitment", ""));
            this.experienceLevel = TextUtils.safe(profile.getProperty("experienceLevel", ""));
            this.portfolioUrl = TextUtils.safe(profile.getProperty("portfolioUrl", ""));
            this.linkedInUrl = TextUtils.safe(profile.getProperty("linkedInUrl", ""));
            this.matchingSkills = matchingSkills == null ? new ArrayList<>() : matchingSkills;
        }
    }

    // ========================================
    // FIND STUDENTS DIRECTORY PAGE
    // ========================================

    void show() {
        show(SCOPE_ALL_STUDENTS);
    }

    void show(String initialScope) {
        profileCache.clear();
        resetFilters();
        selectedScope = SCOPE_RECOMMENDED_MATCHES.equalsIgnoreCase(initialScope)
                ? SCOPE_RECOMMENDED_MATCHES
                : SCOPE_ALL_STUDENTS;
        filtersExpanded = SCOPE_RECOMMENDED_MATCHES.equalsIgnoreCase(selectedScope);
        render();
    }

    private void resetFilters() {
        searchQuery = "";
        selectedScope = SCOPE_ALL_STUDENTS;
        selectedUniversity = ALL;
        selectedField = ALL;
        selectedYear = ALL;
        selectedAvailability = ALL;
        selectedLocation = ALL;
        selectedWorkMode = ALL;
        selectedCompensation = ALL;
        selectedTimeCommitment = ALL;
        selectedExperienceLevel = ALL;
        selectedLanguage = ALL;
        selectedSort = "Best Match";
        currentPage = 1;
    }

    private void render() {
        if (context == null || context.pageContent == null) {
            return;
        }
        context.clearPage();

        Label heading = DashboardViews.heading("Find Students");
        Label subtitle = DashboardViews.bodyText(
                "Discover talented students, view their contact details, send message requests, and reach out directly."
        );

        List<StudentCardData> allStudents = loadAllStudentData();
        Set<String> universities = collectDistinct(allStudents, s -> s.university);
        Set<String> fields = collectDistinct(allStudents, s -> s.fieldOfStudy);
        Set<String> years = collectDistinct(allStudents, s -> s.academicYear);
        Set<String> availabilities = collectDistinct(allStudents, s -> s.availabilityStatus);
        Set<String> locations = collectDistinctLocations(allStudents);
        Set<String> languages = collectDistinctLanguages(allStudents);

        List<StudentCardData> filtered = filterAndSort(allStudents);
        PageResult<StudentCardData> page = PaginationUtils.paginate(filtered, currentPage, PAGE_SIZE);
        currentPage = page.getCurrentPage();

        FilterBarHelper.SearchBox search = FilterBarHelper.createSearchBox(
                "Search students by name, skills, university, field, or language...",
                searchQuery
        );
        Button filterBtn = FilterBarHelper.createFilterButton(countActiveFilters());
        ComboBox<String> sortCombo = FilterBarHelper.createSortCombo(
                selectedSort,
                "Best Match",
                "Name A-Z",
                "Name Z-A",
                "University A-Z",
                "Graduation Year"
        );

        HBox toolbar = FilterBarHelper.createToolbar(search.box, filterBtn, sortCombo);

        VBox filterPanel = buildFilterPanel(universities, fields, years, availabilities, locations, languages);
        FilterBarHelper.bindFilterToggle(
                filterBtn,
                filterPanel,
                filtersExpanded,
                expanded -> filtersExpanded = expanded
        );

        Label countLabel = FilterBarHelper.createCountLabel(formatResultCount(filtered.size()));

        VBox resultsBox = new VBox(14);

        Runnable refreshResults = () -> {
            List<StudentCardData> latest = filterAndSort(allStudents);
            PageResult<StudentCardData> pr = PaginationUtils.paginate(latest, currentPage, PAGE_SIZE);
            currentPage = pr.getCurrentPage();
            countLabel.setText(formatResultCount(latest.size()));
            populateGrid(resultsBox, pr, allStudents.isEmpty());
        };

        search.field.textProperty().addListener((obs, oldVal, newVal) -> {
            searchQuery = TextUtils.safe(newVal);
            currentPage = 1;
            refreshResults.run();
        });

        sortCombo.setOnAction(event -> {
            selectedSort = sortCombo.getValue();
            currentPage = 1;
            refreshResults.run();
        });

        populateGrid(resultsBox, page, allStudents.isEmpty());

        context.pageContent.getChildren().addAll(
                new VBox(4, heading, subtitle),
                toolbar,
                filterPanel,
                countLabel,
                resultsBox
        );
        context.scrollToTop();
    }

    private VBox buildFilterPanel(
            Set<String> universities,
            Set<String> fields,
            Set<String> years,
            Set<String> availabilities,
            Set<String> locations,
            Set<String> languages
    ) {
        ComboBox<String> scopeCombo = FilterBarHelper.createFilterCombo(
                selectedScope,
                SCOPE_ALL_STUDENTS,
                SCOPE_RECOMMENDED_MATCHES
        );
        ComboBox<String> uniCombo = FilterBarHelper.createFilterCombo(universities, selectedUniversity, ALL);
        ComboBox<String> fieldCombo = FilterBarHelper.createFilterCombo(fields, selectedField, ALL);
        ComboBox<String> yearCombo = FilterBarHelper.createFilterCombo(years, selectedYear, ALL);
        ComboBox<String> availCombo = FilterBarHelper.createFilterCombo(availabilities, selectedAvailability, ALL);
        ComboBox<String> locationCombo = FilterBarHelper.createFilterCombo(locations, selectedLocation, ALL);

        Set<String> workModeOptions = new LinkedHashSet<>();
        workModeOptions.add(ALL);
        workModeOptions.addAll(ProfileOptions.WORK_MODES);
        ComboBox<String> workModeCombo = FilterBarHelper.createFilterCombo(workModeOptions, selectedWorkMode, ALL);

        Set<String> compOptions = new LinkedHashSet<>();
        compOptions.add(ALL);
        compOptions.add("Paid");
        compOptions.add("Unpaid");
        compOptions.add("Stipend");
        compOptions.add("Other Benefits");
        compOptions.add("To Be Discussed");
        ComboBox<String> compCombo = FilterBarHelper.createFilterCombo(compOptions, selectedCompensation, ALL);

        Set<String> timeOptions = new LinkedHashSet<>();
        timeOptions.add(ALL);
        timeOptions.addAll(ProfileOptions.TIME_COMMITMENTS);
        ComboBox<String> timeCombo = FilterBarHelper.createFilterCombo(timeOptions, selectedTimeCommitment, ALL);

        Set<String> expOptions = new LinkedHashSet<>();
        expOptions.add(ALL);
        expOptions.addAll(ProfileOptions.EXPERIENCE_LEVELS);
        ComboBox<String> expCombo = FilterBarHelper.createFilterCombo(expOptions, selectedExperienceLevel, ALL);

        ComboBox<String> languageCombo = FilterBarHelper.createFilterCombo(languages, selectedLanguage, ALL);

        GridPane grid = FilterBarHelper.buildFilterGrid(3);
        grid.add(FilterBarHelper.labeledFilter("View", scopeCombo), 0, 0);
        grid.add(FilterBarHelper.labeledFilter("University", uniCombo), 1, 0);
        grid.add(FilterBarHelper.labeledFilter("Field of Study", fieldCombo), 2, 0);
        grid.add(FilterBarHelper.labeledFilter("Academic Year", yearCombo), 0, 1);
        grid.add(FilterBarHelper.labeledFilter("Availability", availCombo), 1, 1);
        grid.add(FilterBarHelper.labeledFilter("Location", locationCombo), 2, 1);
        grid.add(FilterBarHelper.labeledFilter("Work Arrangement", workModeCombo), 0, 2);
        grid.add(FilterBarHelper.labeledFilter("Compensation", compCombo), 1, 2);
        grid.add(FilterBarHelper.labeledFilter("Time Commitment", timeCombo), 2, 2);
        grid.add(FilterBarHelper.labeledFilter("Experience Level", expCombo), 0, 3);
        grid.add(FilterBarHelper.labeledFilter("Language", languageCombo), 1, 3);

        return FilterBarHelper.buildFilterPanel(
                grid,
                () -> {
                    resetFilters();
                    render();
                },
                () -> {
                    selectedScope = TextUtils.safeOrFallback(scopeCombo.getValue(), SCOPE_ALL_STUDENTS);
                    selectedUniversity = TextUtils.safeOrFallback(uniCombo.getValue(), ALL);
                    selectedField = TextUtils.safeOrFallback(fieldCombo.getValue(), ALL);
                    selectedYear = TextUtils.safeOrFallback(yearCombo.getValue(), ALL);
                    selectedAvailability = TextUtils.safeOrFallback(availCombo.getValue(), ALL);
                    selectedLocation = TextUtils.safeOrFallback(locationCombo.getValue(), ALL);
                    selectedWorkMode = TextUtils.safeOrFallback(workModeCombo.getValue(), ALL);
                    selectedCompensation = TextUtils.safeOrFallback(compCombo.getValue(), ALL);
                    selectedTimeCommitment = TextUtils.safeOrFallback(timeCombo.getValue(), ALL);
                    selectedExperienceLevel = TextUtils.safeOrFallback(expCombo.getValue(), ALL);
                    selectedLanguage = TextUtils.safeOrFallback(languageCombo.getValue(), ALL);
                    currentPage = 1;
                    render();
                }
        );
    }

    private void populateGrid(
            VBox container,
            PageResult<StudentCardData> page,
            boolean noneAtAll
    ) {
        container.getChildren().clear();
        if (page.getItems().isEmpty()) {
            container.getChildren().add(
                    DashboardViews.emptyCard(
                            noneAtAll ? "No Registered Students Yet" : "No Matching Students",
                            noneAtAll
                                    ? "Student profiles will appear here as students join ABOL."
                                    : "Try adjusting your search or clearing your active filters."
                    )
            );
        } else {
            GridPane grid = new GridPane();
            grid.setHgap(16);
            grid.setVgap(16);
            DashboardViews.addEqualColumns(grid, 2);

            List<StudentCardData> items = page.getItems();
            for (int i = 0; i < items.size(); i++) {
                grid.add(buildStudentCard(items.get(i)), i % 2, i / 2);
            }
            container.getChildren().add(grid);
        }

        container.getChildren().add(
                FilterBarHelper.createPaginationBar(page.getCurrentPage(), page.getTotalPages(), newPage -> {
                    currentPage = newPage;
                    render();
                    context.scrollToTop();
                })
        );
    }

    private VBox buildStudentCard(StudentCardData data) {
        Label avatar = new Label(TextUtils.extractInitials(data.fullName, "ST"));
        avatar.setFont(AppFonts.poppinsSemiBold(14));
        avatar.getStyleClass().add("directory-avatar");

        Label nameLabel = new Label(data.fullName);
        nameLabel.setFont(AppFonts.cardTitle());
        nameLabel.getStyleClass().addAll("directory-name", "clickable-profile-link");

        Label headlineLabel = new Label(TextUtils.safeOrFallback(data.headline, data.fieldOfStudy));
        headlineLabel.setFont(AppFonts.metaText());
        headlineLabel.getStyleClass().add("body-text");

        VBox nameBox = new VBox(2, nameLabel, headlineLabel);
        HBox.setHgrow(nameBox, Priority.ALWAYS);

        HBox header = new HBox(12, avatar, nameBox);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setCursor(Cursor.HAND);
        header.setOnMouseClicked(event -> {
            event.consume();
            openStudentProfileDialog(data, true);
        });

        if (!data.matchingSkills.isEmpty()) {
            Label matchBadge = new Label(data.matchingSkills.size() + " skill match");
            matchBadge.setFont(AppFonts.badgeText());
            matchBadge.getStyleClass().add("directory-chip-match");
            header.getChildren().add(matchBadge);
        } else if (!data.availabilityStatus.isEmpty()) {
            Label statusBadge = new Label(data.availabilityStatus);
            statusBadge.setFont(AppFonts.badgeText());
            statusBadge.getStyleClass().add("directory-status-badge");
            header.getChildren().add(statusBadge);
        }

        HBox uniRow = metaRow(FontAwesomeSolid.UNIVERSITY, data.university);
        String fieldText = data.academicYear.isEmpty()
                ? data.fieldOfStudy
                : data.fieldOfStudy + "  •  " + data.academicYear;
        HBox fieldRow = metaRow(FontAwesomeSolid.GRADUATION_CAP, fieldText);
        HBox emailRow = metaRow(FontAwesomeSolid.AT, data.email);

        FlowPane skillsPane = new FlowPane(6, 6);
        List<String> allSkills = TextUtils.splitCommaValues(data.skills);
        int limit = Math.min(allSkills.size(), 4);
        for (int i = 0; i < limit; i++) {
            String skill = allSkills.get(i);
            boolean matched = TextUtils.containsIgnoreCase(data.matchingSkills, skill);
            Label chip = new Label(skill);
            chip.setFont(AppFonts.poppinsRegular(11));
            chip.getStyleClass().add(matched ? "directory-chip-match" : "directory-chip");
            skillsPane.getChildren().add(chip);
        }
        if (allSkills.size() > 4) {
            Label more = new Label("+" + (allSkills.size() - 4));
            more.setFont(AppFonts.poppinsSemiBold(11));
            more.getStyleClass().add("directory-chip-match");
            skillsPane.getChildren().add(more);
        }

        Button viewBtn = DashboardViews.createButton("Contact & Profile", "secondary-action-button", 12);
        viewBtn.setOnAction(event -> openStudentProfileDialog(data, true));

        Button msgBtn = new Button();
        MessageRequestHelper.configureActionButton(msgBtn, currentOrgEmail(), data.email, "Message");
        msgBtn.setDisable(dashboard == null || msgBtn.isDisabled());
        msgBtn.setOnAction(event -> {
            if (dashboard == null) {
                return;
            }
            MessageRequestHelper.handleContactAction(
                    currentOrgEmail(),
                    currentOrgName(),
                    "ORGANIZATION",
                    data.email,
                    data.fullName,
                    "STUDENT",
                    email -> dashboard.openMessagesWith(email),
                    () -> {
                        dashboard.refreshNotificationBadge();
                        render();
                    }
            );
        });

        HBox footer = new HBox(10, viewBtn, DashboardViews.createSpacer(), msgBtn);
        footer.setAlignment(Pos.CENTER_LEFT);

        VBox card = new VBox(10, header, uniRow, fieldRow, emailRow);
        if (!allSkills.isEmpty()) {
            card.getChildren().add(skillsPane);
        }
        card.getChildren().addAll(DashboardViews.createSpacer(), footer);
        card.getStyleClass().addAll("content-card", "directory-card");
        card.setMaxWidth(Double.MAX_VALUE);
        return card;
    }

    private void openStudentProfileDialog(StudentCardData data, boolean refreshDirectory) {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setResizable(true);
        dialog.setTitle("Student Profile & Contact");
        dialog.setHeaderText(data.fullName);
        AlertUtils.styleDialogPane(dialog.getDialogPane(), FontAwesomeSolid.USER);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);

        VBox content = new VBox(12);
        content.setPadding(new Insets(4, 14, 8, 2));
        content.setPrefWidth(480);
        content.setMinHeight(Region.USE_PREF_SIZE);

        content.getChildren().add(DashboardViews.detailLine("Email", data.email));
        if (!data.phoneNumber.isEmpty()) {
            content.getChildren().add(DashboardViews.detailLine("Phone", data.phoneNumber));
        }
        content.getChildren().add(DashboardViews.detailLine("University", data.university));
        content.getChildren().add(DashboardViews.detailLine(
                "Field & Year",
                data.academicYear.isEmpty() ? data.fieldOfStudy : data.fieldOfStudy + " (" + data.academicYear + ")"
        ));
        if (!data.graduationYear.isEmpty()) {
            content.getChildren().add(DashboardViews.detailLine("Graduation Year", data.graduationYear));
        }
        if (!data.matchingSkills.isEmpty()) {
            content.getChildren().add(DashboardViews.detailLine(
                    "Matching Skills for Your Internships",
                    String.join(", ", data.matchingSkills)
            ));
        }
        if (!data.skills.isEmpty()) {
            content.getChildren().add(DashboardViews.detailLine("All Skills", data.skills));
        }
        if (!data.biography.isEmpty()) {
            content.getChildren().add(DashboardViews.detailLine("About", data.biography));
        }
        if (!data.experience.isEmpty()) {
            content.getChildren().add(DashboardViews.detailLine("Experience", data.experience));
        }
        if (!data.languages.isEmpty()) {
            content.getChildren().add(DashboardViews.detailLine("Languages", data.languages));
        }
        if (!data.experienceLevel.isEmpty()) {
            content.getChildren().add(DashboardViews.detailLine("Experience Level", data.experienceLevel));
        }
        if (!data.preferredLocation.isEmpty()) {
            content.getChildren().add(DashboardViews.detailLine("Preferred Location", data.preferredLocation));
        }
        if (!data.preferredWorkMode.isEmpty()) {
            content.getChildren().add(DashboardViews.detailLine("Preferred Work Arrangement", data.preferredWorkMode));
        }
        if (!data.preferredCompensation.isEmpty()) {
            content.getChildren().add(DashboardViews.detailLine("Preferred Compensation", data.preferredCompensation));
        }
        if (!data.preferredTimeCommitment.isEmpty()) {
            content.getChildren().add(DashboardViews.detailLine("Preferred Time Commitment", data.preferredTimeCommitment));
        }
        if (!data.portfolioUrl.isEmpty()) {
            content.getChildren().add(DashboardViews.detailLine("Portfolio / GitHub", data.portfolioUrl));
        }
        if (!data.linkedInUrl.isEmpty()) {
            content.getChildren().add(DashboardViews.detailLine("LinkedIn", data.linkedInUrl));
        }

        if (dashboard != null) {
            Button messageBtn = new Button();
            MessageRequestHelper.configureActionButton(
                    messageBtn,
                    currentOrgEmail(),
                    data.email,
                    "Message Student"
            );
            messageBtn.setOnAction(event -> MessageRequestHelper.handleContactAction(
                    currentOrgEmail(),
                    currentOrgName(),
                    "ORGANIZATION",
                    data.email,
                    data.fullName,
                    "STUDENT",
                    email -> {
                        dialog.close();
                        dashboard.openMessagesWith(email);
                    },
                    () -> {
                        dashboard.refreshNotificationBadge();
                        MessageRequestHelper.configureActionButton(
                                messageBtn,
                                currentOrgEmail(),
                                data.email,
                                "Message Student"
                        );
                        if (refreshDirectory) {
                            render();
                        }
                    }
            ));
            HBox actions = new HBox(messageBtn);
            actions.setAlignment(Pos.CENTER_RIGHT);
            content.getChildren().add(actions);
        }

        try {
            List<Review> aboutStudent = ReviewStorage.loadReviewsAboutStudent(data.email);
            content.getChildren().add(ReviewsPanelHelper.createReviewSliderSection(
                    aboutStudent,
                    true,
                    "Reviews & Ratings"
            ));
        } catch (IOException ignored) {
            // Ignore review loading errors
        }

        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scroll.setPrefViewportWidth(500);
        scroll.setPrefViewportHeight(AlertUtils.computeMaxViewportHeight(460));
        scroll.getStyleClass().add("request-scroll");

        dialog.getDialogPane().setContent(scroll);
        dialog.showAndWait();
    }

    // ========================================
    // EXISTING API USED BY OrganizationOverviewController
    // ========================================

    List<StudentMatch> getRecommendedStudents(Internship internship) {
        List<StudentMatch> matches = new ArrayList<>();
        List<String> preferredFields = TextUtils.splitCommaValues(internship.getPreferredFields());
        List<String> requiredSkills = TextUtils.splitCommaValues(internship.getRequiredSkills());

        for (Student student : context.students) {
            try {
                Properties profile = StudentProfileStorage.loadProfile(student.getEmail());
                if (profile.isEmpty()) {
                    continue;
                }
                String studentField = profile.getProperty("fieldOfStudy", student.getFieldOfStudy());
                if (!TextUtils.containsIgnoreCase(preferredFields, studentField)) {
                    continue;
                }
                List<String> skills = TextUtils.splitCommaValues(profile.getProperty("skills", ""));
                List<String> matchingSkills = new ArrayList<>();
                for (String requiredSkill : requiredSkills) {
                    if (TextUtils.containsIgnoreCase(skills, requiredSkill)
                            && !TextUtils.containsIgnoreCase(matchingSkills, requiredSkill)) {
                        matchingSkills.add(requiredSkill);
                    }
                }
                if (matchingSkills.isEmpty()) {
                    continue;
                }
                int bonusScore = computePreferenceBonus(profile, internship);
                String fullName = profile.getProperty(
                        "fullName",
                        student.getFirstName() + " " + student.getLastName()
                );
                String university = profile.getProperty("university", student.getUniversity());
                matches.add(new StudentMatch(
                        student,
                        fullName,
                        university,
                        studentField,
                        matchingSkills,
                        matchingSkills.size() * 2 + bonusScore
                ));
            } catch (IOException ignored) {
                // Skip unreadable profile.
            }
        }

        matches.sort(Comparator.comparingInt((StudentMatch m) -> m.matchScore).reversed());
        return matches;
    }

    private static int computePreferenceBonus(Properties profile, Internship internship) {
        int bonus = 0;
        String studentLangs = TextUtils.safe(profile.getProperty("languages", "")).toLowerCase(Locale.ROOT);
        String reqLangs = TextUtils.safe(internship.getLanguages());
        if (!studentLangs.isEmpty() && !reqLangs.isEmpty()) {
            for (String lang : TextUtils.splitCommaValues(reqLangs)) {
                if (studentLangs.contains(lang.toLowerCase(Locale.ROOT))) {
                    bonus++;
                }
            }
        }
        String prefLoc = TextUtils.safe(profile.getProperty("preferredLocation", ""));
        if (prefLoc.isEmpty()) {
            prefLoc = TextUtils.safe(profile.getProperty("address", ""));
        }
        String internLoc = TextUtils.safe(internship.getLocation());
        if (!prefLoc.isEmpty() && !internLoc.isEmpty()
                && internLoc.toLowerCase(Locale.ROOT).contains(prefLoc.toLowerCase(Locale.ROOT))) {
            bonus += 2;
        }
        String prefMode = TextUtils.safe(profile.getProperty("preferredWorkMode", ""));
        if (!prefMode.isEmpty() && prefMode.equalsIgnoreCase(TextUtils.safe(internship.getWorkingArrangement()))) {
            bonus += 2;
        }
        String prefComp = TextUtils.safe(profile.getProperty("preferredCompensation", ""));
        String internComp = TextUtils.safe(internship.getCompensation());
        if (!prefComp.isEmpty() && !internComp.isEmpty()
                && internComp.toLowerCase(Locale.ROOT).contains(prefComp.toLowerCase(Locale.ROOT))) {
            bonus++;
        }
        String prefTime = TextUtils.safe(profile.getProperty("preferredTimeCommitment", ""));
        if (!prefTime.isEmpty() && prefTime.equalsIgnoreCase(TextUtils.safe(internship.getTimeCommitment()))) {
            bonus++;
        }
        String expLevel = TextUtils.safe(profile.getProperty("experienceLevel", ""));
        if (!expLevel.isEmpty() && expLevel.equalsIgnoreCase(TextUtils.safe(internship.getExperienceLevel()))) {
            bonus++;
        }
        return bonus;
    }

    List<StudentMatch> getAllRecommendedStudents() {
        Map<String, StudentMatch> uniqueMatches = new LinkedHashMap<>();
        if (context.internships == null) {
            return new ArrayList<>();
        }
        for (Internship internship : context.internships) {
            if (!"ACTIVE".equalsIgnoreCase(internship.getStatus())) {
                continue;
            }
            for (StudentMatch match : getRecommendedStudents(internship)) {
                String email = match.student.getEmail().toLowerCase(Locale.ROOT);
                StudentMatch existing = uniqueMatches.get(email);
                if (existing == null || match.matchScore > existing.matchScore) {
                    uniqueMatches.put(email, match);
                }
            }
        }
        List<StudentMatch> results = new ArrayList<>(uniqueMatches.values());
        results.sort(Comparator.comparingInt((StudentMatch m) -> m.matchScore).reversed());
        return results;
    }

    void showStudentDetails(StudentMatch match) {
        if (match == null) {
            return;
        }
        Properties profile = loadProfileCached(match.student.getEmail());
        openStudentProfileDialog(new StudentCardData(match.student, profile, match.matchingSkills), false);
    }

    void showStudentContact(StudentMatch match) {
        if (match == null) {
            return;
        }
        if (dashboard != null) {
            MessageRequestHelper.handleContactAction(
                    currentOrgEmail(),
                    currentOrgName(),
                    "ORGANIZATION",
                    match.student.getEmail(),
                    match.fullName,
                    "STUDENT",
                    email -> dashboard.openMessagesWith(email),
                    dashboard::refreshNotificationBadge
            );
        } else {
            showStudentDetails(match);
        }
    }

    private String currentOrgEmail() {
        return context != null && context.organization != null
                ? TextUtils.safe(context.organization.getEmail())
                : "";
    }

    private String currentOrgName() {
        return context != null && context.organization != null
                ? TextUtils.safeOrFallback(context.organization.getOrganizationName(), currentOrgEmail())
                : "Organization";
    }

    static class StudentMatch {
        final Student student;
        final String fullName;
        final String university;
        final String fieldOfStudy;
        final List<String> matchingSkills;
        final int matchScore;

        private StudentMatch(
                Student student,
                String fullName,
                String university,
                String fieldOfStudy,
                List<String> matchingSkills,
                int matchScore
        ) {
            this.student = student;
            this.fullName = fullName;
            this.university = university;
            this.fieldOfStudy = fieldOfStudy;
            this.matchingSkills = matchingSkills;
            this.matchScore = matchScore;
        }
    }

    // ========================================
    // HELPERS
    // ========================================

    private List<StudentCardData> loadAllStudentData() {
        Map<String, List<String>> matchesByEmail = new HashMap<>();
        for (StudentMatch match : getAllRecommendedStudents()) {
            matchesByEmail.put(
                    match.student.getEmail().toLowerCase(Locale.ROOT),
                    match.matchingSkills
            );
        }
        List<StudentCardData> list = new ArrayList<>();
        if (context.students == null) {
            return list;
        }
        for (Student student : context.students) {
            Properties profile = loadProfileCached(student.getEmail());
            List<String> matched = matchesByEmail.getOrDefault(
                    student.getEmail().toLowerCase(Locale.ROOT),
                    new ArrayList<>()
            );
            list.add(new StudentCardData(student, profile, matched));
        }
        return list;
    }

    private List<StudentCardData> filterAndSort(List<StudentCardData> source) {
        String needle = TextUtils.safe(searchQuery).toLowerCase(Locale.ROOT);
        boolean matchesOnly = SCOPE_RECOMMENDED_MATCHES.equalsIgnoreCase(selectedScope);
        List<StudentCardData> filtered = new ArrayList<>();

        for (StudentCardData data : source) {
            if (matchesOnly && data.matchingSkills.isEmpty()) {
                continue;
            }
            if (!isAll(selectedUniversity) && !data.university.equalsIgnoreCase(selectedUniversity)) {
                continue;
            }
            if (!isAll(selectedField) && !data.fieldOfStudy.equalsIgnoreCase(selectedField)) {
                continue;
            }
            if (!isAll(selectedYear) && !data.academicYear.equalsIgnoreCase(selectedYear)) {
                continue;
            }
            if (!isAll(selectedAvailability) && !data.availabilityStatus.equalsIgnoreCase(selectedAvailability)) {
                continue;
            }
            if (!isAll(selectedLocation)) {
                String locNeedle = selectedLocation.trim().toLowerCase(Locale.ROOT);
                boolean matchesLoc = data.preferredLocation.toLowerCase(Locale.ROOT).contains(locNeedle)
                        || data.address.toLowerCase(Locale.ROOT).contains(locNeedle);
                if (!matchesLoc) {
                    continue;
                }
            }
            if (!isAll(selectedWorkMode) && !data.preferredWorkMode.equalsIgnoreCase(selectedWorkMode)) {
                continue;
            }
            if (!isAll(selectedCompensation)
                    && !data.preferredCompensation.toLowerCase(Locale.ROOT)
                            .contains(selectedCompensation.trim().toLowerCase(Locale.ROOT))) {
                continue;
            }
            if (!isAll(selectedTimeCommitment)
                    && !data.preferredTimeCommitment.equalsIgnoreCase(selectedTimeCommitment)) {
                continue;
            }
            if (!isAll(selectedExperienceLevel)
                    && !data.experienceLevel.equalsIgnoreCase(selectedExperienceLevel)) {
                continue;
            }
            if (!isAll(selectedLanguage)
                    && !data.languages.toLowerCase(Locale.ROOT)
                            .contains(selectedLanguage.trim().toLowerCase(Locale.ROOT))) {
                continue;
            }
            if (!needle.isEmpty()) {
                String haystack = String.join(" ",
                        data.fullName,
                        data.email,
                        data.headline,
                        data.university,
                        data.fieldOfStudy,
                        data.skills,
                        data.languages,
                        data.experience,
                        data.experienceLevel,
                        data.preferredLocation,
                        data.address,
                        data.biography
                ).toLowerCase(Locale.ROOT);
                if (!haystack.contains(needle)) {
                    continue;
                }
            }
            filtered.add(data);
        }

        Comparator<StudentCardData> comparator = switch (TextUtils.safe(selectedSort)) {
            case "Name A-Z" -> Comparator.comparing(d -> d.fullName.toLowerCase(Locale.ROOT));
            case "Name Z-A" -> Comparator.comparing(
                    (StudentCardData d) -> d.fullName.toLowerCase(Locale.ROOT)
            ).reversed();
            case "University A-Z" -> Comparator.comparing(
                    (StudentCardData d) -> d.university.toLowerCase(Locale.ROOT)
            ).thenComparing(d -> d.fullName.toLowerCase(Locale.ROOT));
            case "Graduation Year" -> Comparator.comparing(
                    (StudentCardData d) -> TextUtils.safeOrFallback(d.graduationYear, "9999")
            ).thenComparing(d -> d.fullName.toLowerCase(Locale.ROOT));
            default -> Comparator.comparingInt((StudentCardData d) -> d.matchingSkills.size())
                    .reversed()
                    .thenComparing(d -> d.fullName.toLowerCase(Locale.ROOT));
        };
        filtered.sort(comparator);
        return filtered;
    }

    private Properties loadProfileCached(String email) {
        String key = TextUtils.safe(email).toLowerCase(Locale.ROOT);
        if (profileCache.containsKey(key)) {
            return profileCache.get(key);
        }
        Properties profile;
        try {
            profile = StudentProfileStorage.loadProfile(email);
        } catch (IOException exception) {
            profile = new Properties();
        }
        profileCache.put(key, profile);
        return profile;
    }

    private HBox metaRow(FontAwesomeSolid iconType, String text) {
        FontIcon icon = new FontIcon(iconType);
        icon.setIconSize(11);
        icon.getStyleClass().add("directory-meta-icon");
        Label label = new Label(text);
        label.setFont(AppFonts.metaText());
        label.getStyleClass().add("body-text");
        HBox row = new HBox(7, icon, label);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }


    private Set<String> collectDistinct(
            List<StudentCardData> items,
            Function<StudentCardData, String> extractor
    ) {
        Set<String> values = new LinkedHashSet<>();
        values.add(ALL);
        for (StudentCardData item : items) {
            String value = TextUtils.safe(extractor.apply(item));
            if (!value.isEmpty() && !value.equalsIgnoreCase("Not specified")) {
                values.add(value);
            }
        }
        return values;
    }

    private Set<String> collectDistinctLocations(List<StudentCardData> items) {
        Set<String> values = new LinkedHashSet<>();
        values.add(ALL);
        values.addAll(ProfileOptions.CITIES);
        for (StudentCardData item : items) {
            if (!item.preferredLocation.isEmpty()) {
                values.add(item.preferredLocation);
            }
            if (!item.address.isEmpty()) {
                values.add(item.address);
            }
        }
        return values;
    }

    private Set<String> collectDistinctLanguages(List<StudentCardData> items) {
        Set<String> values = new LinkedHashSet<>();
        values.add(ALL);
        for (StudentCardData item : items) {
            for (String lang : TextUtils.splitCommaValues(item.languages)) {
                if (!lang.isEmpty()) {
                    values.add(lang);
                }
            }
        }
        return values;
    }

    private int countActiveFilters() {
        int count = 0;
        if (!SCOPE_ALL_STUDENTS.equalsIgnoreCase(selectedScope)) count++;
        if (!isAll(selectedUniversity)) count++;
        if (!isAll(selectedField)) count++;
        if (!isAll(selectedYear)) count++;
        if (!isAll(selectedAvailability)) count++;
        if (!isAll(selectedLocation)) count++;
        if (!isAll(selectedWorkMode)) count++;
        if (!isAll(selectedCompensation)) count++;
        if (!isAll(selectedTimeCommitment)) count++;
        if (!isAll(selectedExperienceLevel)) count++;
        if (!isAll(selectedLanguage)) count++;
        return count;
    }

    private static boolean isAll(String value) {
        return value == null || value.isBlank() || ALL.equalsIgnoreCase(value.trim());
    }

    private static String formatResultCount(int count) {
        return count + (count == 1 ? " student found" : " students found");
    }
}
