package com.abol.fxml.student;

import com.abol.common.AlertUtils;
import com.abol.common.AppFonts;
import com.abol.common.ComboBoxUtils;
import com.abol.common.DashboardViews;
import com.abol.common.FilterBarHelper;
import com.abol.common.PaginationUtils;
import com.abol.common.ProfileDialogHelper;
import com.abol.common.ReviewsPanelHelper;
import com.abol.common.TextUtils;
import com.abol.model.Internship;
import com.abol.model.Review;
import com.abol.storage.NotificationStorage;
import com.abol.storage.ReviewStorage;

import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import javafx.event.ActionEvent;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;
import org.kordamp.ikonli.javafx.FontIcon;

/**
 * Student Reviews page: review organizations the student has worked with,
 * view and reply to reviews from organizations, and browse community reviews.
 */
public final class StudentReviewsController {

    private static final String FILTER_MY_REVIEWS = "Reviews I Wrote";
    private static final String FILTER_ABOUT_ME = "Reviews About Me";
    private static final String FILTER_ALL_REVIEWS = "All Reviews";
    private static final int PAGE_SIZE = 6;

    private StudentDashboardContext context;
    private StudentDashboardController dashboard;

    private boolean filtersExpanded = false;
    private String searchQuery = "";
    private String selectedScope = FILTER_MY_REVIEWS;
    private String selectedRating = "All Ratings";
    private String selectedSort = "Newest First";
    private int currentPage = 1;

    /**
     * Public no-arg constructor for Scene Builder and FXMLLoader.
     */
    public StudentReviewsController() {
    }

    StudentReviewsController(StudentDashboardContext context) {
        this(context, null);
    }

    StudentReviewsController(
            StudentDashboardContext context,
            StudentDashboardController dashboard
    ) {
        this.context = context;
        this.dashboard = dashboard;
    }

    private static final class InternshipOption {
        final String id;
        final String title;

        InternshipOption(String id, String title) {
            this.id = id;
            this.title = title;
        }

        @Override
        public String toString() {
            return title;
        }
    }

    void show() {
        context.clearPage();
        currentPage = 1;

        String studentEmail = currentStudentEmail();

        Label heading = DashboardViews.heading("Reviews");
        Label subtitle = DashboardViews.bodyText(
                "Review organizations you have worked with, respond to feedback about your work, and explore community reviews."
        );
        VBox titleGroup = new VBox(4, heading, subtitle);

        Button writeButton = DashboardViews.primaryButton("Write a Review");
        FontIcon penIcon = new FontIcon(FontAwesomeSolid.STAR);
        penIcon.setIconSize(13);
        writeButton.setGraphic(penIcon);
        writeButton.setOnAction(event -> openReviewDialog(null));

        HBox headerRow = new HBox(16, titleGroup, DashboardViews.createSpacer(), writeButton);
        headerRow.setAlignment(Pos.CENTER_LEFT);

        FilterBarHelper.SearchBox search = FilterBarHelper.createSearchBox(
                "Search reviews by organization, student, internship, title, or comment...",
                searchQuery
        );
        Button filterBtn = FilterBarHelper.createFilterButton(countActiveFilters());
        ComboBox<String> sortCombo = FilterBarHelper.createSortCombo(
                selectedSort,
                "Newest First",
                "Oldest First",
                "Highest Rating",
                "Lowest Rating"
        );
        HBox toolbar = FilterBarHelper.createToolbar(search.box, filterBtn, sortCombo);

        ComboBox<String> scopeCombo = FilterBarHelper.createFilterCombo(
                selectedScope,
                FILTER_MY_REVIEWS,
                FILTER_ABOUT_ME,
                FILTER_ALL_REVIEWS
        );
        ComboBox<String> ratingCombo = FilterBarHelper.createFilterCombo(
                selectedRating,
                "All Ratings",
                "5 Stars",
                "4 Stars",
                "3 Stars",
                "2 Stars",
                "1 Star"
        );

        GridPane filterGrid = FilterBarHelper.buildFilterGrid(2);
        filterGrid.add(FilterBarHelper.labeledFilter("View", scopeCombo), 0, 0);
        filterGrid.add(FilterBarHelper.labeledFilter("Rating", ratingCombo), 1, 0);

        VBox summaryHolder = new VBox();
        Label countLabel = FilterBarHelper.createCountLabel("");
        VBox listBox = new VBox(12);

        Runnable[] refreshRef = new Runnable[1];
        Runnable refreshResults = () -> {
            List<Review> scopedReviews = loadScopedReviews(studentEmail);
            String summaryTitle = switch (selectedScope) {
                case FILTER_ABOUT_ME -> "Reviews About You Breakdown";
                case FILTER_ALL_REVIEWS -> "Community Rating Breakdown";
                default -> "Your Written Reviews Breakdown";
            };
            summaryHolder.getChildren().setAll(ReviewsPanelHelper.createSummaryCard(scopedReviews, summaryTitle));

            List<Review> filtered = filterAndSortReviews(scopedReviews);
            countLabel.setText(formatResultCount(filtered.size()));
            listBox.getChildren().clear();

            PaginationUtils.PageResult<Review> pageResult =
                    PaginationUtils.paginate(filtered, currentPage, PAGE_SIZE);
            currentPage = pageResult.getCurrentPage();

            if (filtered.isEmpty()) {
                String emptyTitle = switch (selectedScope) {
                    case FILTER_ABOUT_ME -> scopedReviews.isEmpty() ? "No Reviews About You Yet" : "No Matching Reviews";
                    case FILTER_MY_REVIEWS -> scopedReviews.isEmpty() ? "No Reviews Written Yet" : "No Matching Reviews";
                    default -> "No Matching Reviews";
                };
                String emptyDesc = switch (selectedScope) {
                    case FILTER_ABOUT_ME -> scopedReviews.isEmpty()
                            ? "Reviews written by organizations you have worked with will appear here."
                            : "Try adjusting your search or clearing your active filters.";
                    case FILTER_MY_REVIEWS -> scopedReviews.isEmpty()
                            ? "Once an organization accepts your application, you can share a review of your experience."
                            : "Try adjusting your search or clearing your active filters.";
                    default -> "Try adjusting your search or clearing your active filters.";
                };
                listBox.getChildren().add(DashboardViews.emptyCard(emptyTitle, emptyDesc));
            } else {
                for (Review review : pageResult.getItems()) {
                    HBox actions = new HBox(10);
                    actions.setAlignment(Pos.CENTER_LEFT);

                    if (review.getStudentEmail().equalsIgnoreCase(studentEmail)) {
                        if (review.isFromStudent()) {
                            Button editBtn = DashboardViews.textButton("Edit");
                            editBtn.setOnAction(event -> openReviewDialog(review));

                            Button deleteBtn = DashboardViews.createButton("Delete", "notification-delete-button", 12);
                            deleteBtn.setOnAction(event -> deleteReview(review));

                            actions.getChildren().addAll(editBtn, deleteBtn);
                        } else {
                            boolean hasReply = !TextUtils.safe(review.getOrganizationReply()).isEmpty();
                            Button replyBtn = DashboardViews.textButton(hasReply ? "Edit Reply" : "Reply");
                            replyBtn.setOnAction(event -> openReplyDialog(review));
                            actions.getChildren().add(replyBtn);
                        }
                    }

                    listBox.getChildren().add(
                            ReviewsPanelHelper.createReviewCard(
                                    review,
                                    true,
                                    actions,
                                    clicked -> ProfileDialogHelper.showOrganizationProfile(
                                            clicked.getOrganizationEmail(),
                                            studentEmail,
                                            currentStudentName(),
                                            "STUDENT",
                                            dashboard == null ? null : dashboard::openMessagesWith,
                                            dashboard == null ? null : dashboard::refreshNotificationBadge
                                    ),
                                    clicked -> ProfileDialogHelper.showStudentProfile(
                                            clicked.getStudentEmail(),
                                            studentEmail,
                                            currentStudentName(),
                                            "STUDENT",
                                            dashboard == null ? null : dashboard::openMessagesWith,
                                            dashboard == null ? null : dashboard::refreshNotificationBadge
                                    )
                            )
                    );
                }
            }

            listBox.getChildren().add(
                    FilterBarHelper.createPaginationBar(
                            pageResult.getCurrentPage(),
                            pageResult.getTotalPages(),
                            newPage -> {
                                currentPage = newPage;
                                refreshRef[0].run();
                                context.scrollToTop();
                            }
                    )
            );
        };
        refreshRef[0] = refreshResults;

        VBox filterPanel = FilterBarHelper.buildFilterPanel(
                filterGrid,
                () -> {
                    searchQuery = "";
                    selectedScope = FILTER_MY_REVIEWS;
                    selectedRating = "All Ratings";
                    selectedSort = "Newest First";
                    currentPage = 1;

                    search.field.clear();
                    scopeCombo.setValue(FILTER_MY_REVIEWS);
                    ratingCombo.setValue("All Ratings");
                    sortCombo.setValue("Newest First");

                    FilterBarHelper.updateFilterButton(filterBtn, 0);
                    refreshResults.run();
                },
                () -> {
                    selectedScope = TextUtils.safeOrFallback(scopeCombo.getValue(), FILTER_MY_REVIEWS);
                    selectedRating = TextUtils.safeOrFallback(ratingCombo.getValue(), "All Ratings");
                    currentPage = 1;
                    FilterBarHelper.updateFilterButton(filterBtn, countActiveFilters());
                    refreshResults.run();
                }
        );

        FilterBarHelper.bindFilterToggle(
                filterBtn,
                filterPanel,
                filtersExpanded,
                expanded -> filtersExpanded = expanded
        );

        search.field.textProperty().addListener((obs, oldVal, newVal) -> {
            searchQuery = TextUtils.safe(newVal);
            currentPage = 1;
            refreshResults.run();
        });

        sortCombo.setOnAction(event -> {
            selectedSort = TextUtils.safeOrFallback(sortCombo.getValue(), "Newest First");
            currentPage = 1;
            refreshResults.run();
        });

        refreshResults.run();

        context.pageContent.getChildren().addAll(
                headerRow,
                summaryHolder,
                toolbar,
                filterPanel,
                countLabel,
                listBox
        );
        context.scrollToTop();
    }

    private void openReviewDialog(Review existing) {
        boolean isEdit = existing != null;
        String studentEmail = currentStudentEmail();
        List<ReviewStorage.WorkedPartner> workedOrganizations =
                ReviewStorage.loadWorkedOrganizationsForStudent(studentEmail);

        if (!isEdit && workedOrganizations.isEmpty()) {
            AlertUtils.showInfo(
                    "Review Eligibility",
                    "No Worked Organizations Yet",
                    "You can only review organizations you have worked with. Once an organization accepts your internship application, it will appear here."
            );
            return;
        }

        Dialog<Boolean> dialog = new Dialog<>();
        dialog.setResizable(true);
        dialog.setTitle(isEdit ? "Edit Review" : "Write a Review");
        dialog.setHeaderText(isEdit
                ? "Update your review for " + TextUtils.safeOrFallback(existing.getOrganizationName(), "Organization")
                : "Rate an organization you worked with");
        AlertUtils.styleDialogPane(dialog.getDialogPane(), FontAwesomeSolid.STAR);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        ComboBox<ReviewStorage.WorkedPartner> orgCombo = new ComboBox<>();
        orgCombo.getItems().addAll(workedOrganizations);
        orgCombo.getStyleClass().add("flat-input");
        orgCombo.setMaxWidth(Double.MAX_VALUE);
        orgCombo.setPromptText("Choose an organization you worked with");
        ComboBoxUtils.applyComboFont(orgCombo, 13);

        ComboBox<InternshipOption> internshipCombo = new ComboBox<>();
        internshipCombo.getStyleClass().add("flat-input");
        internshipCombo.setMaxWidth(Double.MAX_VALUE);
        internshipCombo.setPromptText("General experience (optional)");
        ComboBoxUtils.applyComboFont(internshipCombo, 13);

        if (isEdit) {
            ReviewStorage.WorkedPartner matchedPartner = findPartner(workedOrganizations, existing.getOrganizationEmail());
            if (matchedPartner == null) {
                matchedPartner = new ReviewStorage.WorkedPartner(
                        existing.getOrganizationEmail(),
                        existing.getOrganizationName(),
                        new ArrayList<>()
                );
                orgCombo.getItems().add(matchedPartner);
            }
            orgCombo.setValue(matchedPartner);
            orgCombo.setDisable(true);
            loadInternshipsIntoCombo(
                    internshipCombo,
                    matchedPartner.getInternships(),
                    existing.getInternshipId(),
                    existing.getInternshipTitle()
            );
        } else {
            orgCombo.setOnAction(event -> {
                ReviewStorage.WorkedPartner chosen = orgCombo.getValue();
                if (chosen != null) {
                    loadInternshipsIntoCombo(internshipCombo, chosen.getInternships(), "", "");
                }
            });
            if (workedOrganizations.size() == 1) {
                ReviewStorage.WorkedPartner onlyOrg = workedOrganizations.get(0);
                orgCombo.setValue(onlyOrg);
                loadInternshipsIntoCombo(internshipCombo, onlyOrg.getInternships(), "", "");
            } else {
                loadInternshipsIntoCombo(internshipCombo, new ArrayList<>(), "", "");
            }
        }

        int[] selectedRatingValue = {isEdit ? existing.getRating() : 5};
        HBox starPicker = ReviewsPanelHelper.createStarPicker(
                selectedRatingValue[0],
                value -> selectedRatingValue[0] = value
        );

        TextField titleField = new TextField(isEdit ? TextUtils.safe(existing.getTitle()) : "");
        titleField.setPromptText("Short headline (e.g., Supportive mentors and great projects)");
        titleField.setFont(AppFonts.inputText());
        titleField.getStyleClass().add("flat-input");

        TextArea commentArea = new TextArea(isEdit ? TextUtils.safe(existing.getComment()) : "");
        commentArea.setPromptText("Share what went well and what could be improved...");
        commentArea.setWrapText(true);
        commentArea.setPrefRowCount(4);
        commentArea.setFont(AppFonts.inputText());
        commentArea.getStyleClass().add("flat-input");

        VBox content = new VBox(
                10,
                DashboardViews.createLabel("Organization *", "common-label", 13, true),
                orgCombo,
                DashboardViews.createLabel("Internship (Optional)", "common-label", 13, true),
                internshipCombo,
                DashboardViews.createLabel("Rating *", "common-label", 13, true),
                starPicker,
                DashboardViews.createLabel("Review Title *", "common-label", 13, true),
                titleField,
                DashboardViews.createLabel("Your Review *", "common-label", 13, true),
                commentArea
        );
        content.setPrefWidth(460);
        content.setMinHeight(Region.USE_PREF_SIZE);
        dialog.getDialogPane().setContent(content);

        Button saveButton = (Button) dialog.getDialogPane().lookupButton(ButtonType.OK);
        saveButton.setText(isEdit ? "Save Changes" : "Submit Review");
        saveButton.addEventFilter(ActionEvent.ACTION, event -> {
            if (!isEdit && orgCombo.getValue() == null) {
                AlertUtils.showWarning("Missing Organization", "Select an Organization", "Please pick an organization to review.");
                event.consume();
                return;
            }
            if (TextUtils.safe(titleField.getText()).isEmpty()) {
                AlertUtils.showWarning("Missing Title", "Add a Headline", "Please enter a short title for your review.");
                event.consume();
                return;
            }
            if (TextUtils.safe(commentArea.getText()).length() < 10) {
                AlertUtils.showWarning("Review Too Short", "Share More Detail", "Please write at least 10 characters in your review.");
                event.consume();
            }
        });

        dialog.setResultConverter(button -> {
            if (button != ButtonType.OK) {
                return false;
            }
            try {
                InternshipOption internship = internshipCombo.getValue();
                String internshipId = internship == null ? "" : internship.id;
                String internshipTitle = internship == null || internship.id.isEmpty() ? "" : internship.title;

                if (isEdit) {
                    existing.setRating(selectedRatingValue[0]);
                    existing.setTitle(TextUtils.safe(titleField.getText()));
                    existing.setComment(TextUtils.safe(commentArea.getText()));
                    ReviewStorage.saveReview(existing);
                } else {
                    ReviewStorage.WorkedPartner org = orgCombo.getValue();
                    Review review = new Review(
                            ReviewStorage.generateReviewId(),
                            internshipId,
                            internshipTitle,
                            org.getEmail(),
                            org.getName(),
                            studentEmail,
                            currentStudentName(),
                            selectedRatingValue[0],
                            TextUtils.safe(titleField.getText()),
                            TextUtils.safe(commentArea.getText()),
                            LocalDate.now(),
                            "",
                            Review.ROLE_STUDENT
                    );
                    ReviewStorage.saveReview(review);
                    NotificationStorage.create(
                            org.getEmail(),
                            "REVIEW",
                            "New " + review.getRating() + "-Star Review",
                            currentStudentName() + " reviewed " + org.getName() + ": \"" + review.getTitle() + "\"."
                    );
                }
                return true;
            } catch (IOException exception) {
                AlertUtils.showError("Review Error", "Save Failed", "Unable to save your review right now.");
                return false;
            }
        });

        Boolean saved = dialog.showAndWait().orElse(false);
        if (saved) {
            if (dashboard != null) {
                dashboard.refreshNotificationBadge();
            }
            show();
        }
    }

    private void openReplyDialog(Review review) {
        Dialog<Boolean> dialog = new Dialog<>();
        dialog.setResizable(true);
        dialog.setTitle("Reply to Review");
        dialog.setHeaderText("Respond to " + TextUtils.safeOrFallback(review.getOrganizationName(), "Organization"));
        AlertUtils.styleDialogPane(dialog.getDialogPane(), FontAwesomeSolid.REPLY);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        TextArea replyArea = new TextArea(TextUtils.safe(review.getOrganizationReply()));
        replyArea.setPromptText("Write a thoughtful public reply...");
        replyArea.setWrapText(true);
        replyArea.setPrefRowCount(4);
        replyArea.setFont(AppFonts.inputText());
        replyArea.getStyleClass().add("flat-input");

        Label reviewTitleLabel = DashboardViews.createLabel(
                "\"" + TextUtils.safeOrFallback(review.getTitle(), "Review") + "\"",
                "common-label",
                13,
                true
        );
        reviewTitleLabel.setWrapText(true);
        reviewTitleLabel.setMinHeight(Region.USE_PREF_SIZE);

        VBox content = new VBox(
                10,
                reviewTitleLabel,
                DashboardViews.createLabel("Your Reply *", "common-label", 13, true),
                replyArea
        );
        content.setPrefWidth(440);
        content.setMinHeight(Region.USE_PREF_SIZE);
        dialog.getDialogPane().setContent(content);

        Button submitButton = (Button) dialog.getDialogPane().lookupButton(ButtonType.OK);
        submitButton.setText("Post Reply");
        submitButton.addEventFilter(ActionEvent.ACTION, event -> {
            if (TextUtils.safe(replyArea.getText()).isEmpty()) {
                AlertUtils.showWarning("Empty Reply", "Write a Response", "Please enter a reply before posting.");
                event.consume();
            }
        });

        dialog.setResultConverter(button -> {
            if (button != ButtonType.OK) {
                return false;
            }
            try {
                String replyText = TextUtils.safe(replyArea.getText());
                review.setOrganizationReply(replyText);
                ReviewStorage.saveReview(review);

                String studentName = currentStudentName();
                NotificationStorage.create(
                        review.getOrganizationEmail(),
                        "REVIEW",
                        studentName + " replied to your review",
                        replyText.length() > 90 ? replyText.substring(0, 90) + "..." : replyText
                );
                return true;
            } catch (IOException exception) {
                AlertUtils.showError("Review Error", "Reply Failed", "Unable to save your reply right now.");
                return false;
            }
        });

        Boolean saved = dialog.showAndWait().orElse(false);
        if (saved) {
            if (dashboard != null) {
                dashboard.refreshNotificationBadge();
            }
            show();
        }
    }

    private void deleteReview(Review review) {
        boolean confirmed = AlertUtils.confirm(
                "Delete Review",
                "Remove This Review?",
                "Your review for " + TextUtils.safeOrFallback(review.getOrganizationName(), "this organization") + " will be permanently deleted."
        );
        if (!confirmed) {
            return;
        }
        try {
            ReviewStorage.deleteReview(review.getReviewId());
            show();
        } catch (IOException exception) {
            AlertUtils.showError("Review Error", "Delete Failed", "Unable to delete this review right now.");
        }
    }

    private List<Review> loadScopedReviews(String studentEmail) {
        try {
            return switch (selectedScope) {
                case FILTER_ABOUT_ME -> ReviewStorage.loadReviewsAboutStudent(studentEmail);
                case FILTER_ALL_REVIEWS -> ReviewStorage.loadReviews();
                default -> ReviewStorage.loadReviewsWrittenByStudent(studentEmail);
            };
        } catch (IOException exception) {
            return new ArrayList<>();
        }
    }

    private List<Review> filterAndSortReviews(List<Review> reviews) {
        String needle = TextUtils.safe(searchQuery).toLowerCase(Locale.ROOT);
        int targetStars = (selectedRating == null || "All Ratings".equals(selectedRating))
                ? 0
                : Character.getNumericValue(selectedRating.charAt(0));

        List<Review> result = new ArrayList<>();
        for (Review review : reviews) {
            if (targetStars > 0 && review.getRating() != targetStars) {
                continue;
            }
            if (!needle.isEmpty()) {
                String haystack = String.join(" ",
                        TextUtils.safe(review.getOrganizationName()),
                        TextUtils.safe(review.getOrganizationEmail()),
                        TextUtils.safe(review.getInternshipTitle()),
                        TextUtils.safe(review.getTitle()),
                        TextUtils.safe(review.getComment()),
                        TextUtils.safe(review.getStudentName())
                ).toLowerCase(Locale.ROOT);
                if (!haystack.contains(needle)) {
                    continue;
                }
            }
            result.add(review);
        }

        Comparator<Review> comparator = switch (TextUtils.safe(selectedSort)) {
            case "Oldest First" -> Comparator.comparing(
                    Review::getCreatedDate,
                    Comparator.nullsLast(Comparator.naturalOrder())
            );
            case "Highest Rating" -> Comparator.comparingInt(Review::getRating).reversed()
                    .thenComparing(Review::getCreatedDate, Comparator.nullsLast(Comparator.reverseOrder()));
            case "Lowest Rating" -> Comparator.comparingInt(Review::getRating)
                    .thenComparing(Review::getCreatedDate, Comparator.nullsLast(Comparator.reverseOrder()));
            default -> Comparator.comparing(
                    Review::getCreatedDate,
                    Comparator.nullsLast(Comparator.reverseOrder())
            );
        };
        result.sort(comparator);
        return result;
    }

    private int countActiveFilters() {
        int count = 0;
        if (!FILTER_MY_REVIEWS.equals(selectedScope)) {
            count++;
        }
        if (selectedRating != null && !"All Ratings".equals(selectedRating)) {
            count++;
        }
        return count;
    }

    private static String formatResultCount(int count) {
        return count + (count == 1 ? " review found" : " reviews found");
    }

    private static ReviewStorage.WorkedPartner findPartner(
            List<ReviewStorage.WorkedPartner> partners,
            String email
    ) {
        if (email == null) {
            return null;
        }
        for (ReviewStorage.WorkedPartner partner : partners) {
            if (partner.getEmail().equalsIgnoreCase(email.trim())) {
                return partner;
            }
        }
        return null;
    }

    private void loadInternshipsIntoCombo(
            ComboBox<InternshipOption> combo,
            List<Internship> internships,
            String selectedId,
            String selectedTitleFallback
    ) {
        combo.getItems().clear();
        InternshipOption general = new InternshipOption("", "General experience");
        combo.getItems().add(general);
        InternshipOption toSelect = general;
        if (internships != null) {
            for (Internship internship : internships) {
                InternshipOption option = new InternshipOption(
                        internship.getInternshipId(),
                        TextUtils.safeOrFallback(internship.getTitle(), "Internship")
                );
                combo.getItems().add(option);
                if (selectedId != null && selectedId.equals(internship.getInternshipId())) {
                    toSelect = option;
                }
            }
        }
        if (toSelect == general && selectedId != null && !selectedId.isBlank()) {
            InternshipOption fallbackOption = new InternshipOption(
                    selectedId,
                    TextUtils.safeOrFallback(selectedTitleFallback, "Internship")
            );
            combo.getItems().add(fallbackOption);
            toSelect = fallbackOption;
        }
        combo.setValue(toSelect);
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
        return TextUtils.safeOrFallback(
                context.profileData.getProperty("fullName", fallback),
                currentStudentEmail()
        );
    }
}
