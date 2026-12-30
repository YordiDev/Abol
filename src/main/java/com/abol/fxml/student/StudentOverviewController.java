package com.abol.fxml.student;

import com.abol.common.AppFonts;
import com.abol.common.PreferenceMatchStrategy;
import com.abol.common.RecommendationStrategy;
import com.abol.model.Internship;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;
import org.kordamp.ikonli.javafx.FontIcon;

import static com.abol.fxml.student.StudentViews.*;

// Dashboard landing page + Recommended For You full page.
public final class StudentOverviewController {

    private  StudentDashboardContext context;
    private  StudentDashboardController dashboard;
    private  StudentApplicationsController applications;
    private  RecommendedInternshipsPage recommendedPage;

    private Label savedStatNumberLabel;
    private VBox recommendationPreviewContainer;

    /**
     * Public no-arg constructor for Scene Builder and FXMLLoader.
     */
    public StudentOverviewController() {
    }

    StudentOverviewController(
            StudentDashboardContext context,
            StudentDashboardController dashboard,
            StudentApplicationsController applications
    ) {
        this.context = context;
        this.dashboard = dashboard;
        this.applications = applications;
        this.recommendedPage = new RecommendedInternshipsPage(context);
    }

    // ========================================
    // DASHBOARD PAGE
    // ========================================

    void show() {
        context.pageContent.getChildren().clear();
        context.scrollToTop();

        String firstName = context.currentStudent == null
                ? "Student"
                : context.currentStudent.getFirstName();

        String studentEmail = context.currentStudent == null
                ? ""
                : context.currentStudent.getEmail();

        VBox heroText = new VBox(
                8,
                heroHeading("Welcome Back, " + firstName + "!"),
                heroDescription(
                        "Discover internships that match your skills, education, and interests. "
                                + "Build experience and move closer to your career goals."
                )
        );
        heroText.setMaxWidth(Double.MAX_VALUE);

        Button exploreButton = primaryButton("Explore Internships");
        exploreButton.setOnAction(event -> dashboard.showBrowseInternships());

        HBox hero = new HBox(20, heroText, exploreButton);
        hero.setAlignment(Pos.CENTER_LEFT);
        hero.getStyleClass().add("hero-banner");
        HBox.setHgrow(heroText, Priority.ALWAYS);

        TableView<StudentApplicationRow> applicationsTable = applications.createApplicationsTable(5);
        int appCount = StudentApplicationsController.countApplications(studentEmail);
        int savedCount = StudentBrowseInternshipsController.countSavedInternships(studentEmail);

        VBox applicationsStat = createStatCard(
                "Applications",
                String.valueOf(appCount),
                FontAwesomeSolid.FILE_ALT,
                "stat-icon-blue",
                "Your submitted applications",
                false,
                () -> dashboard.showApplications()
        );

        VBox savedStat = createStatCard(
                "Saved Internships",
                String.valueOf(savedCount),
                FontAwesomeSolid.BOOKMARK,
                "stat-icon-purple",
                "Opportunities you bookmarked",
                true,
                () -> dashboard.showSavedInternships()
        );

        HBox statistics = new HBox(18, applicationsStat, savedStat);
        HBox.setHgrow(applicationsStat, Priority.ALWAYS);
        HBox.setHgrow(savedStat, Priority.ALWAYS);

        // Recommended For You section card
        Label recommendationTitle = sectionHeading("Recommended For You");
        Button viewRecommendations = textButton("View All");
        viewRecommendations.setOnAction(event -> dashboard.showBrowseInternships());

        Region recommendationSpacer = new Region();
        HBox.setHgrow(recommendationSpacer, Priority.ALWAYS);
        HBox recommendationHeader = new HBox(
                recommendationTitle,
                recommendationSpacer,
                viewRecommendations
        );
        recommendationHeader.setAlignment(Pos.CENTER_LEFT);

        recommendationPreviewContainer = new VBox(12);
        refreshRecommendationPreview();

        VBox recommendationSection = new VBox(16, recommendationHeader, recommendationPreviewContainer);
        recommendationSection.getStyleClass().add("content-card");

        // Recent Applications section card
        Label recentTitle = sectionHeading("Recent Applications");
        Button viewApplications = textButton("View All");
        viewApplications.setOnAction(event -> dashboard.showApplications());

        Region applicationSpacer = new Region();
        HBox.setHgrow(applicationSpacer, Priority.ALWAYS);
        HBox applicationHeader = new HBox(
                recentTitle,
                applicationSpacer,
                viewApplications
        );
        applicationHeader.setAlignment(Pos.CENTER_LEFT);

        VBox applicationsSection = new VBox(16, applicationHeader, applicationsTable);
        applicationsSection.getStyleClass().add("content-card");

        context.pageContent.getChildren().addAll(
                hero,
                statistics,
                recommendationSection,
                applicationsSection
        );
    }

    // Called by StudentDashboardController.showRecommendedInternships()
    void showRecommended() {
        recommendedPage.show();
    }

    private void refreshSavedStat() {
        if (savedStatNumberLabel == null || context.currentStudent == null) {
            return;
        }
        int liveCount = StudentBrowseInternshipsController.countSavedInternships(
                context.currentStudent.getEmail()
        );
        savedStatNumberLabel.setText(String.valueOf(liveCount));
    }

    private void refreshRecommendationPreview() {
        if (recommendationPreviewContainer == null) {
            return;
        }
        recommendationPreviewContainer.getChildren().clear();

        List<Internship> recommended = recommendedPage.loadInternships();
        if (recommended.isEmpty()) {
            recommendationPreviewContainer.getChildren().add(
                    emptyCard(
                            "No Recommendations Yet",
                            "Complete your student profile and recommended internships will appear here."
                    )
            );
            return;
        }

        Internship topMatch = recommended.get(0);
        Node previewCard = StudentBrowseInternshipsController.buildSharedCard(
                context,
                topMatch,
                this::show,
                () -> {
                    refreshSavedStat();
                    refreshRecommendationPreview();
                }
        );
        recommendationPreviewContainer.getChildren().add(previewCard);
    }

    // ========================================
    // STAT CARD
    // ========================================

    private VBox createStatCard(
            String title,
            String number,
            FontAwesomeSolid iconType,
            String iconContainerStyle,
            String description,
            boolean isSavedCard,
            Runnable onClick
    ) {
        FontIcon icon = new FontIcon(iconType);
        icon.setIconSize(19);
        icon.getStyleClass().add("stat-icon");

        StackPane iconContainer = new StackPane(icon);
        iconContainer.getStyleClass().addAll("stat-icon-container", iconContainerStyle);
        iconContainer.setMinSize(42, 42);
        iconContainer.setPrefSize(42, 42);
        iconContainer.setMaxSize(42, 42);

        Label arrow = new Label("↗");
        arrow.setFont(AppFonts.poppinsSemiBold(16));
        arrow.getStyleClass().add("stat-arrow");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox topRow = new HBox(iconContainer, spacer, arrow);
        topRow.setAlignment(Pos.CENTER_LEFT);

        Label numberLabel = new Label(number);
        numberLabel.setFont(AppFonts.kpiNumber());
        numberLabel.getStyleClass().add("stat-number");

        if (isSavedCard) {
            savedStatNumberLabel = numberLabel;
        }

        Label titleLabel = new Label(title);
        titleLabel.setFont(AppFonts.cardTitle());
        titleLabel.getStyleClass().addAll("common-label", "stat-title");

        Label descriptionLabel = bodyText(description);

        VBox card = new VBox(10, topRow, numberLabel, titleLabel, descriptionLabel);
        card.getStyleClass().add("stat-card");
        card.setMinHeight(150);
        card.setAlignment(Pos.CENTER_LEFT);
        card.setMaxWidth(Double.MAX_VALUE);
        if (onClick != null) {
            card.setCursor(Cursor.HAND);
            card.setOnMouseClicked(event -> {
                event.consume();
                if (!event.isSynthesized()) {
                    onClick.run();
                }
            });
            card.setOnTouchReleased(event -> {
                event.consume();
                onClick.run();
            });
        }
        return card;
    }

    // ========================================
    // WEEK 3: RECOMMENDED SUBCLASS
    // ========================================

    private static final class RecommendedInternshipsPage
            extends StudentBrowseInternshipsController.StudentInternshipPage {

        RecommendedInternshipsPage(StudentDashboardContext context) {
            super(context);
        }

        @Override
        protected String getPageTitle() {
            return "Recommended For You";
        }

        @Override
        protected String getPageSubtitle() {
            return "Internships matched to your skills, field of study, languages, and preferences.";
        }

        @Override
        protected String getEmptyTitle() {
            return "No Recommendations Yet";
        }

        @Override
        protected String getEmptyDescription() {
            return "Update your field of study, skills, or internship preferences in your profile to see matched internships.";
        }

        @Override
        protected List<Internship> loadInternships() {
            Set<String> keywords = collectStudentKeywords();
            boolean hasProfileData = context.profileData != null && !context.profileData.isEmpty();
            if (keywords.isEmpty() && !hasProfileData) {
                return new ArrayList<>();
            }

            Function<Internship, Integer> scoreFunction = internship -> scoreInternship(internship, keywords);
            Predicate<Internship> hasMatch = internship -> scoreFunction.apply(internship) > 0;

            return StudentBrowseInternshipsController.loadActiveInternships().stream()
                    .filter(hasMatch)
                    .sorted(Comparator.comparingInt((Internship i) -> scoreFunction.apply(i)).reversed())
                    .collect(Collectors.toList());
        }

        private Set<String> collectStudentKeywords() {
            return StudentBrowseInternshipsController.collectStudentKeywords(context);
        }

        private final RecommendationStrategy recommendationStrategy = new PreferenceMatchStrategy();

        private int scoreInternship(Internship internship, Set<String> studentKeywords) {
            return recommendationStrategy.score(
                    internship,
                    studentKeywords,
                    context.profileData,
                    StudentBrowseInternshipsController::loadOrgProfileCached
            );
        }
    }
}
