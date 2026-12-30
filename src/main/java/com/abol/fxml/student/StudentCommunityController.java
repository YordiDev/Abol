package com.abol.fxml.student;

import com.abol.common.AlertUtils;
import com.abol.common.AppFonts;
import com.abol.common.DashboardViews;
import com.abol.common.FilterBarHelper;
import com.abol.common.MessageRequestHelper;
import com.abol.common.PaginationUtils;
import com.abol.common.PaginationUtils.PageResult;
import com.abol.common.ReviewsPanelHelper;
import com.abol.common.TextUtils;
import com.abol.model.Account;
import com.abol.model.Review;
import com.abol.model.Student;
import com.abol.storage.AccountStorage;
import com.abol.storage.ReviewStorage;
import com.abol.storage.StudentProfileStorage;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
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
 * Student Community page: find fellow student peers using search, filters, sorting,
 * and pagination, view contact/profile details, and send direct messages.
 */
public final class StudentCommunityController {

    private static final String ALL = "All";
    private static final int PAGE_SIZE = 6;

    private StudentDashboardContext context;
    private StudentDashboardController dashboard;

    private boolean filtersExpanded = false;
    private String searchQuery = "";
    private String selectedUniversity = ALL;
    private String selectedField = ALL;
    private String selectedYear = ALL;
    private String selectedAvailability = ALL;
    private String selectedSort = "Name A-Z";
    private int currentPage = 1;

    private final Map<String, Properties> profileCache = new HashMap<>();

    /**
     * Public no-arg constructor for Scene Builder and FXMLLoader.
     */
    public StudentCommunityController() {
    }

    StudentCommunityController(StudentDashboardContext context) {
        this(context, null);
    }

    StudentCommunityController(
            StudentDashboardContext context,
            StudentDashboardController dashboard
    ) {
        this.context = context;
        this.dashboard = dashboard;
    }

    private static final class PeerProfile {
        final String email;
        final String phoneNumber;
        final String fullName;
        final String headline;
        final String university;
        final String fieldOfStudy;
        final String academicYear;
        final String graduationYear;
        final String availabilityStatus;
        final String biography;
        final String experience;
        final String languages;
        final String skills;
        final String portfolioUrl;
        final String linkedInUrl;

        PeerProfile(Student student, Properties profile) {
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
            this.biography = TextUtils.safe(profile.getProperty("biography", ""));
            this.experience = TextUtils.safe(profile.getProperty("experience", ""));
            this.languages = TextUtils.safe(profile.getProperty("languages", ""));
            this.skills = TextUtils.safe(profile.getProperty("skills", ""));
            this.portfolioUrl = TextUtils.safe(profile.getProperty("portfolioUrl", ""));
            this.linkedInUrl = TextUtils.safe(profile.getProperty("linkedInUrl", ""));
        }
    }

    void show() {
        profileCache.clear();
        render();
    }

    private void render() {
        if (context == null || context.pageContent == null) {
            return;
        }
        context.clearPage();

        Label heading = DashboardViews.heading("Student Community");
        Label subtitle = DashboardViews.bodyText(
                "Find fellow students, view their contact and profile details, and message them directly."
        );
        VBox headerGroup = new VBox(4, heading, subtitle);

        List<PeerProfile> allPeers = loadPeers();
        Set<String> universities = collectDistinct(allPeers, p -> p.university);
        Set<String> fields = collectDistinct(allPeers, p -> p.fieldOfStudy);
        Set<String> years = collectDistinct(allPeers, p -> p.academicYear);
        Set<String> availabilities = collectDistinct(allPeers, p -> p.availabilityStatus);

        List<PeerProfile> filtered = filterAndSortPeers(allPeers);
        PageResult<PeerProfile> page = PaginationUtils.paginate(filtered, currentPage, PAGE_SIZE);
        currentPage = page.getCurrentPage();

        FilterBarHelper.SearchBox search = FilterBarHelper.createSearchBox(
                "Search peers by name, email, university, field, or skills...",
                searchQuery
        );
        Button filterBtn = FilterBarHelper.createFilterButton(countActiveFilters());
        ComboBox<String> sortCombo = FilterBarHelper.createSortCombo(
                selectedSort,
                "Name A-Z",
                "Name Z-A",
                "University A-Z",
                "Graduation Year"
        );

        HBox toolbar = FilterBarHelper.createToolbar(search.box, filterBtn, sortCombo);

        VBox filterPanel = buildFilterPanel(universities, fields, years, availabilities);
        FilterBarHelper.bindFilterToggle(
                filterBtn,
                filterPanel,
                filtersExpanded,
                expanded -> filtersExpanded = expanded
        );

        Label countLabel = FilterBarHelper.createCountLabel(formatResultCount(filtered.size()));

        VBox resultsBox = new VBox(14);

        Runnable refreshResultsOnly = () -> {
            List<PeerProfile> latest = filterAndSortPeers(allPeers);
            PageResult<PeerProfile> pageResult = PaginationUtils.paginate(latest, currentPage, PAGE_SIZE);
            currentPage = pageResult.getCurrentPage();
            countLabel.setText(formatResultCount(latest.size()));
            populatePeerGrid(resultsBox, pageResult, allPeers.isEmpty());
        };

        search.field.textProperty().addListener((obs, oldVal, newVal) -> {
            searchQuery = TextUtils.safe(newVal);
            currentPage = 1;
            refreshResultsOnly.run();
        });

        sortCombo.setOnAction(event -> {
            selectedSort = sortCombo.getValue();
            currentPage = 1;
            refreshResultsOnly.run();
        });

        populatePeerGrid(resultsBox, page, allPeers.isEmpty());

        context.pageContent.getChildren().addAll(
                headerGroup,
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
            Set<String> availabilities
    ) {
        ComboBox<String> uniCombo = FilterBarHelper.createFilterCombo(universities, selectedUniversity, ALL);
        ComboBox<String> fieldCombo = FilterBarHelper.createFilterCombo(fields, selectedField, ALL);
        ComboBox<String> yearCombo = FilterBarHelper.createFilterCombo(years, selectedYear, ALL);
        ComboBox<String> availCombo = FilterBarHelper.createFilterCombo(availabilities, selectedAvailability, ALL);

        GridPane grid = FilterBarHelper.buildFilterGrid(2);
        grid.add(FilterBarHelper.labeledFilter("University", uniCombo), 0, 0);
        grid.add(FilterBarHelper.labeledFilter("Field of Study", fieldCombo), 1, 0);
        grid.add(FilterBarHelper.labeledFilter("Academic Year", yearCombo), 0, 1);
        grid.add(FilterBarHelper.labeledFilter("Availability", availCombo), 1, 1);

        return FilterBarHelper.buildFilterPanel(
                grid,
                () -> {
                    searchQuery = "";
                    selectedUniversity = ALL;
                    selectedField = ALL;
                    selectedYear = ALL;
                    selectedAvailability = ALL;
                    selectedSort = "Name A-Z";
                    currentPage = 1;
                    render();
                },
                () -> {
                    selectedUniversity = TextUtils.safeOrFallback(uniCombo.getValue(), ALL);
                    selectedField = TextUtils.safeOrFallback(fieldCombo.getValue(), ALL);
                    selectedYear = TextUtils.safeOrFallback(yearCombo.getValue(), ALL);
                    selectedAvailability = TextUtils.safeOrFallback(availCombo.getValue(), ALL);
                    currentPage = 1;
                    render();
                }
        );
    }

    private void populatePeerGrid(
            VBox container,
            PageResult<PeerProfile> page,
            boolean noPeersAtAll
    ) {
        container.getChildren().clear();
        if (page.getItems().isEmpty()) {
            container.getChildren().add(
                    DashboardViews.emptyCard(
                            noPeersAtAll ? "No Other Students Yet" : "No Matching Peers",
                            noPeersAtAll
                                    ? "As more students join ABOL, you will be able to find and message them here."
                                    : "Try adjusting your search or clearing the active filters."
                    )
            );
        } else {
            GridPane grid = new GridPane();
            grid.setHgap(16);
            grid.setVgap(16);
            DashboardViews.addEqualColumns(grid, 2);

            List<PeerProfile> items = page.getItems();
            for (int i = 0; i < items.size(); i++) {
                grid.add(buildPeerCard(items.get(i)), i % 2, i / 2);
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

    private VBox buildPeerCard(PeerProfile peer) {
        Label avatar = new Label(TextUtils.extractInitials(peer.fullName, "ST"));
        avatar.setFont(AppFonts.poppinsSemiBold(14));
        avatar.getStyleClass().add("community-peer-avatar");

        Label nameLabel = new Label(peer.fullName);
        nameLabel.setFont(AppFonts.cardTitle());
        nameLabel.getStyleClass().addAll("community-peer-name", "clickable-profile-link");

        Label headlineLabel = new Label(
                TextUtils.safeOrFallback(peer.headline, peer.fieldOfStudy)
        );
        headlineLabel.setFont(AppFonts.metaText());
        headlineLabel.getStyleClass().add("body-text");

        VBox nameBox = new VBox(2, nameLabel, headlineLabel);
        HBox.setHgrow(nameBox, Priority.ALWAYS);

        HBox header = new HBox(12, avatar, nameBox);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setCursor(Cursor.HAND);
        header.setOnMouseClicked(event -> {
            event.consume();
            if (!event.isSynthesized()) {
                openPeerProfileDialog(peer);
            }
        });
        header.setOnTouchReleased(event -> {
            event.consume();
            openPeerProfileDialog(peer);
        });

        if (!peer.availabilityStatus.isEmpty()) {
            Label status = new Label(peer.availabilityStatus);
            status.setFont(AppFonts.badgeText());
            status.getStyleClass().add("community-availability-tag");
            header.getChildren().add(status);
        }

        HBox uniRow = buildMetaRow(FontAwesomeSolid.UNIVERSITY, peer.university);
        String fieldText = peer.academicYear.isEmpty()
                ? peer.fieldOfStudy
                : peer.fieldOfStudy + "  •  " + peer.academicYear;
        HBox fieldRow = buildMetaRow(FontAwesomeSolid.GRADUATION_CAP, fieldText);
        HBox emailRow = buildMetaRow(FontAwesomeSolid.AT, peer.email);

        FlowPane skillsPane = new FlowPane(6, 6);
        List<String> skills = TextUtils.splitCommaValues(peer.skills);
        int showCount = Math.min(skills.size(), 4);
        for (int i = 0; i < showCount; i++) {
            Label chip = new Label(skills.get(i));
            chip.setFont(AppFonts.poppinsRegular(11));
            chip.getStyleClass().add("community-skill-chip");
            skillsPane.getChildren().add(chip);
        }
        if (skills.size() > 4) {
            Label more = new Label("+" + (skills.size() - 4));
            more.setFont(AppFonts.poppinsSemiBold(11));
            more.getStyleClass().add("community-skill-chip-more");
            skillsPane.getChildren().add(more);
        }

        Button viewBtn = DashboardViews.createButton("Contact & Profile", "secondary-action-button", 12);
        viewBtn.setOnAction(event -> openPeerProfileDialog(peer));

        Button msgBtn = new Button();
        MessageRequestHelper.configureActionButton(msgBtn, currentStudentEmail(), peer.email, "Message");
        msgBtn.setDisable(dashboard == null || msgBtn.isDisabled());
        msgBtn.setOnAction(event -> {
            if (dashboard == null) {
                return;
            }
            MessageRequestHelper.handleContactAction(
                    currentStudentEmail(),
                    currentStudentName(),
                    "STUDENT",
                    peer.email,
                    peer.fullName,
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
        if (!skills.isEmpty()) {
            card.getChildren().add(skillsPane);
        }
        card.getChildren().addAll(DashboardViews.createSpacer(), footer);
        card.getStyleClass().addAll("content-card", "community-peer-card");
        card.setMaxWidth(Double.MAX_VALUE);
        return card;
    }

    private HBox buildMetaRow(FontAwesomeSolid iconType, String text) {
        FontIcon icon = new FontIcon(iconType);
        icon.setIconSize(11);
        icon.getStyleClass().add("community-meta-icon");
        Label label = new Label(text);
        label.setFont(AppFonts.poppinsRegular(12));
        label.getStyleClass().add("body-text");
        HBox row = new HBox(7, icon, label);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private void openPeerProfileDialog(PeerProfile peer) {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setResizable(true);
        dialog.setTitle("Student Profile & Contact");
        dialog.setHeaderText(peer.fullName);
        AlertUtils.styleDialogPane(dialog.getDialogPane(), FontAwesomeSolid.USER);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);

        VBox content = new VBox(12);
        content.setPadding(new Insets(4, 14, 8, 2));
        content.setPrefWidth(480);
        content.setMinHeight(Region.USE_PREF_SIZE);

        content.getChildren().add(DashboardViews.detailLine("Email", peer.email));
        if (!peer.phoneNumber.isEmpty()) {
            content.getChildren().add(DashboardViews.detailLine("Phone", peer.phoneNumber));
        }
        content.getChildren().add(DashboardViews.detailLine("University", peer.university));
        content.getChildren().add(DashboardViews.detailLine(
                "Field & Year",
                peer.academicYear.isEmpty() ? peer.fieldOfStudy : peer.fieldOfStudy + " (" + peer.academicYear + ")"
        ));
        if (!peer.graduationYear.isEmpty()) {
            content.getChildren().add(DashboardViews.detailLine("Graduation Year", peer.graduationYear));
        }
        if (!peer.biography.isEmpty()) {
            content.getChildren().add(DashboardViews.detailLine("About", peer.biography));
        }
        if (!peer.skills.isEmpty()) {
            content.getChildren().add(DashboardViews.detailLine("Skills", peer.skills));
        }
        if (!peer.experience.isEmpty()) {
            content.getChildren().add(DashboardViews.detailLine("Experience", peer.experience));
        }
        if (!peer.languages.isEmpty()) {
            content.getChildren().add(DashboardViews.detailLine("Languages", peer.languages));
        }
        if (!peer.portfolioUrl.isEmpty()) {
            content.getChildren().add(DashboardViews.detailLine("Portfolio / GitHub", peer.portfolioUrl));
        }
        if (!peer.linkedInUrl.isEmpty()) {
            content.getChildren().add(DashboardViews.detailLine("LinkedIn", peer.linkedInUrl));
        }

        if (dashboard != null) {
            Button messageBtn = new Button();
            MessageRequestHelper.configureActionButton(
                    messageBtn,
                    currentStudentEmail(),
                    peer.email,
                    "Message " + peer.fullName
            );
            messageBtn.setOnAction(event -> MessageRequestHelper.handleContactAction(
                    currentStudentEmail(),
                    currentStudentName(),
                    "STUDENT",
                    peer.email,
                    peer.fullName,
                    "STUDENT",
                    email -> {
                        dialog.close();
                        dashboard.openMessagesWith(email);
                    },
                    () -> {
                        dashboard.refreshNotificationBadge();
                        MessageRequestHelper.configureActionButton(
                                messageBtn,
                                currentStudentEmail(),
                                peer.email,
                                "Message " + peer.fullName
                        );
                        render();
                    }
            ));
            HBox actions = new HBox(messageBtn);
            actions.setAlignment(Pos.CENTER_RIGHT);
            content.getChildren().add(actions);
        }

        try {
            List<Review> aboutStudent = ReviewStorage.loadReviewsAboutStudent(peer.email);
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

    private String currentStudentEmail() {
        return context != null && context.currentStudent != null
                ? TextUtils.safe(context.currentStudent.getEmail())
                : "";
    }

    private String currentStudentName() {
        if (context == null || context.currentStudent == null) {
            return "Student";
        }
        String fallback = (TextUtils.safe(context.currentStudent.getFirstName())
                + " " + TextUtils.safe(context.currentStudent.getLastName())).trim();
        String profileName = context.profileData == null
                ? fallback
                : context.profileData.getProperty("fullName", fallback);
        return TextUtils.safeOrFallback(profileName, currentStudentEmail());
    }


    private List<PeerProfile> loadPeers() {
        String myEmail = context != null && context.currentStudent != null
                ? TextUtils.safe(context.currentStudent.getEmail())
                : "";
        List<PeerProfile> peers = new ArrayList<>();
        try {
            for (Account account : AccountStorage.getAllAccounts()) {
                if (account instanceof Student student
                        && !student.getEmail().equalsIgnoreCase(myEmail)) {
                    peers.add(new PeerProfile(student, loadProfileCached(student.getEmail())));
                }
            }
        } catch (IOException ignored) {
            // Return whatever was loaded.
        }
        return peers;
    }

    private List<PeerProfile> filterAndSortPeers(List<PeerProfile> source) {
        String needle = TextUtils.safe(searchQuery).toLowerCase(Locale.ROOT);
        List<PeerProfile> filtered = new ArrayList<>();
        for (PeerProfile peer : source) {
            if (!isAll(selectedUniversity) && !peer.university.equalsIgnoreCase(selectedUniversity)) {
                continue;
            }
            if (!isAll(selectedField) && !peer.fieldOfStudy.equalsIgnoreCase(selectedField)) {
                continue;
            }
            if (!isAll(selectedYear) && !peer.academicYear.equalsIgnoreCase(selectedYear)) {
                continue;
            }
            if (!isAll(selectedAvailability) && !peer.availabilityStatus.equalsIgnoreCase(selectedAvailability)) {
                continue;
            }
            if (!needle.isEmpty()) {
                String haystack = String.join(" ",
                        peer.fullName,
                        peer.email,
                        peer.headline,
                        peer.university,
                        peer.fieldOfStudy,
                        peer.skills,
                        peer.biography
                ).toLowerCase(Locale.ROOT);
                if (!haystack.contains(needle)) {
                    continue;
                }
            }
            filtered.add(peer);
        }

        Comparator<PeerProfile> comparator = switch (TextUtils.safe(selectedSort)) {
            case "Name Z-A" -> Comparator.comparing(
                    (PeerProfile p) -> p.fullName.toLowerCase(Locale.ROOT)
            ).reversed();
            case "University A-Z" -> Comparator.comparing(
                    (PeerProfile p) -> p.university.toLowerCase(Locale.ROOT)
            ).thenComparing(p -> p.fullName.toLowerCase(Locale.ROOT));
            case "Graduation Year" -> Comparator.comparing(
                    (PeerProfile p) -> TextUtils.safeOrFallback(p.graduationYear, "9999")
            ).thenComparing(p -> p.fullName.toLowerCase(Locale.ROOT));
            default -> Comparator.comparing(p -> p.fullName.toLowerCase(Locale.ROOT));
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

    private Set<String> collectDistinct(
            List<PeerProfile> peers,
            Function<PeerProfile, String> extractor
    ) {
        Set<String> values = new LinkedHashSet<>();
        values.add(ALL);
        for (PeerProfile peer : peers) {
            String value = TextUtils.safe(extractor.apply(peer));
            if (!value.isEmpty() && !value.equalsIgnoreCase("Not specified")) {
                values.add(value);
            }
        }
        return values;
    }

    private int countActiveFilters() {
        int count = 0;
        if (!isAll(selectedUniversity)) count++;
        if (!isAll(selectedField)) count++;
        if (!isAll(selectedYear)) count++;
        if (!isAll(selectedAvailability)) count++;
        return count;
    }

    private static boolean isAll(String value) {
        return value == null || value.isBlank() || ALL.equalsIgnoreCase(value.trim());
    }

    private static String formatResultCount(int count) {
        return count + (count == 1 ? " peer found" : " peers found");
    }
}
