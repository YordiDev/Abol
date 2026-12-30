package com.abol.fxml.organization;

import com.abol.common.AlertUtils;
import com.abol.common.AppFonts;
import com.abol.common.ComboBoxUtils;
import com.abol.common.DashboardViews;
import com.abol.common.FilterBarHelper;
import com.abol.common.MessageRequestHelper;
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
 * Organization Reviews page: view student reviews, write reviews for interns worked with,
 * reply publicly, and manage reviews written by the organization.
 */
public final class OrganizationReviewsController {

    private static final String FILTER_ABOUT_US = "Reviews About Us";
    private static final String FILTER_WE_WROTE = "Reviews We Wrote";
    private static final String FILTER_ALL_REVIEWS = "All Reviews";
    private static final int PAGE_SIZE = 6;

    private OrganizationDashboardContext context;
    private OrganizationDashboardController dashboard;

    private boolean filtersExpanded = false;
    private String searchQuery = "";
    private String selectedScope = FILTER_ABOUT_US;
    private String selectedRating = "All Ratings";
    private String selectedReplyStatus = "All";
    private String selectedSort = "Newest First";
    private int currentPage = 1;

    /**
     * Public no-arg constructor for Scene Builder and FXMLLoader.
     */
    public OrganizationReviewsController() {
    }

    OrganizationReviewsController(OrganizationDashboardContext context) {
        this(context, null);
    }

    OrganizationReviewsController(
            OrganizationDashboardContext context,
            OrganizationDashboardController dashboard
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

        String orgEmail = currentOrganizationEmail();

        Label heading = DashboardViews.heading("Reviews");
        Label subtitle = DashboardViews.bodyText(
                "Track feedback from interns, review students you have worked with, and respond publicly."
        );
        VBox titleGroup = new VBox(4, heading, subtitle);

        Button writeButton = DashboardViews.primaryButton("Write a Review");
        FontIcon starIcon = new FontIcon(FontAwesomeSolid.STAR);
        starIcon.setIconSize(13);
        writeButton.setGraphic(starIcon);
        writeButton.setOnAction(event -> openReviewDialog(null));

        HBox headerRow = new HBox(16, titleGroup, DashboardViews.createSpacer(), writeButton);
        headerRow.setAlignment(Pos.CENTER_LEFT);

        FilterBarHelper.SearchBox search = FilterBarHelper.createSearchBox(
                "Search reviews by student, internship, title, or comment...",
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
                FILTER_ABOUT_US,
                FILTER_WE_WROTE,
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
        ComboBox<String> replyCombo = FilterBarHelper.createFilterCombo(
                selectedReplyStatus,
                "All",
                "Replied",
                "Needs Reply"
        );

        GridPane filterGrid = FilterBarHelper.buildFilterGrid(3);
        filterGrid.add(FilterBarHelper.labeledFilter("View", scopeCombo), 0, 0);
        filterGrid.add(FilterBarHelper.labeledFilter("Rating", ratingCombo), 1, 0);
        filterGrid.add(FilterBarHelper.labeledFilter("Reply Status", replyCombo), 2, 0);

        VBox summaryHolder = new VBox();
        Label countLabel = FilterBarHelper.createCountLabel("");
        VBox listBox = new VBox(12);

        Runnable[] refreshRef = new Runnable[1];
        Runnable refreshResults = () -> {
            List<Review> scopedReviews = loadScopedReviews(orgEmail);
            String summaryTitle = switch (selectedScope) {
                case FILTER_WE_WROTE -> "Intern Reviews Breakdown";
                case FILTER_ALL_REVIEWS -> "All Organization Reviews Breakdown";
                default -> "Organization Rating Breakdown";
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
                    case FILTER_WE_WROTE -> scopedReviews.isEmpty() ? "No Student Reviews Written Yet" : "No Matching Reviews";
                    case FILTER_ABOUT_US -> scopedReviews.isEmpty() ? "No Reviews Yet" : "No Matching Reviews";
                    default -> scopedReviews.isEmpty() ? "No Reviews Yet" : "No Matching Reviews";
                };
                String emptyDesc = switch (selectedScope) {
                    case FILTER_WE_WROTE -> scopedReviews.isEmpty()
                            ? "Once you accept an intern's application, click \"Write a Review\" to evaluate your experience working together."
                            : "Try adjusting your search or clearing your active filters.";
                    case FILTER_ABOUT_US -> scopedReviews.isEmpty()
                            ? "Student reviews for your organization will appear here once submitted."
                            : "Try adjusting your search or clearing your active filters.";
                    default -> scopedReviews.isEmpty()
                            ? "Reviews between your organization and students will appear here."
                            : "Try adjusting your search or clearing your active filters.";
                };
                listBox.getChildren().add(DashboardViews.emptyCard(emptyTitle, emptyDesc));
            } else {
                for (Review review : pageResult.getItems()) {
                    HBox actions = new HBox(10);
                    actions.setAlignment(Pos.CENTER_LEFT);

                    if (review.isFromStudent()) {
                        boolean hasReply = !TextUtils.safe(review.getOrganizationReply()).isEmpty();
                        Button replyButton = DashboardViews.textButton(hasReply ? "Edit Reply" : "Reply");
                        replyButton.setOnAction(event -> openReplyDialog(review));
                        actions.getChildren().add(replyButton);
                    } else if (review.getOrganizationEmail().equalsIgnoreCase(orgEmail)) {
                        Button editBtn = DashboardViews.textButton("Edit");
                        editBtn.setOnAction(event -> openReviewDialog(review));

                        Button deleteBtn = DashboardViews.createButton("Delete", "notification-delete-button", 12);
                        deleteBtn.setOnAction(event -> deleteReview(review));

                        actions.getChildren().addAll(editBtn, deleteBtn);
                    }

                    if (dashboard != null) {
                        Button messageBtn = new Button();
                        MessageRequestHelper.configureActionButton(
                                messageBtn,
                                orgEmail,
                                review.getStudentEmail(),
                                "Message Student"
                        );
                        messageBtn.setOnAction(event -> MessageRequestHelper.handleContactAction(
                                orgEmail,
                                currentOrganizationName(),
                                "ORGANIZATION",
                                review.getStudentEmail(),
                                review.getStudentName(),
                                "STUDENT",
                                email -> dashboard.openMessagesWith(email),
                                () -> {
                                    dashboard.refreshNotificationBadge();
                                    MessageRequestHelper.configureActionButton(
                                            messageBtn,
                                            orgEmail,
                                            review.getStudentEmail(),
                                            "Message Student"
                                    );
                                }
                        ));
                        actions.getChildren().add(messageBtn);
                    }

                    listBox.getChildren().add(
                            ReviewsPanelHelper.createReviewCard(
                                    review,
                                    false,
                                    actions,
                                    clicked -> ProfileDialogHelper.showStudentProfile(
                                            clicked.getStudentEmail(),
                                            orgEmail,
                                            currentOrganizationName(),
                                            "ORGANIZATION",
                                            dashboard == null ? null : dashboard::openMessagesWith,
                                            () -> {
                                                if (dashboard != null) {
                                                    dashboard.refreshNotificationBadge();
                                                }
                                                show();
                                            }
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
                    selectedScope = FILTER_ABOUT_US;
                    selectedRating = "All Ratings";
                    selectedReplyStatus = "All";
                    selectedSort = "Newest First";
                    currentPage = 1;

                    search.field.clear();
                    scopeCombo.setValue(FILTER_ABOUT_US);
                    ratingCombo.setValue("All Ratings");
                    replyCombo.setValue("All");
                    sortCombo.setValue("Newest First");

                    FilterBarHelper.updateFilterButton(filterBtn, 0);
                    refreshResults.run();
                },
                () -> {
                    selectedScope = TextUtils.safeOrFallback(scopeCombo.getValue(), FILTER_ABOUT_US);
                    selectedRating = TextUtils.safeOrFallback(ratingCombo.getValue(), "All Ratings");
                    selectedReplyStatus = TextUtils.safeOrFallback(replyCombo.getValue(), "All");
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
        String orgEmail = currentOrganizationEmail();
        List<ReviewStorage.WorkedPartner> workedStudents =
                ReviewStorage.loadWorkedStudentsForOrganization(orgEmail);

        if (!isEdit && workedStudents.isEmpty()) {
            AlertUtils.showInfo(
                    "Review Eligibility",
                    "No Worked Students Yet",
                    "You can only review students you have worked with. Once you accept a student's application, they will appear here."
            );
            return;
        }

        Dialog<Boolean> dialog = new Dialog<>();
        dialog.setResizable(true);
        dialog.setTitle(isEdit ? "Edit Student Review" : "Review a Student");
        dialog.setHeaderText(isEdit
                ? "Update your review for " + TextUtils.safeOrFallback(existing.getStudentName(), "Student")
                : "Share feedback about an intern you worked with");
        AlertUtils.styleDialogPane(dialog.getDialogPane(), FontAwesomeSolid.STAR);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        ComboBox<ReviewStorage.WorkedPartner> studentCombo = new ComboBox<>();
        studentCombo.getItems().addAll(workedStudents);
        studentCombo.getStyleClass().add("flat-input");
        studentCombo.setMaxWidth(Double.MAX_VALUE);
        studentCombo.setPromptText("Choose a student you worked with");
        ComboBoxUtils.applyComboFont(studentCombo, 13);

        ComboBox<InternshipOption> internshipCombo = new ComboBox<>();
        internshipCombo.getStyleClass().add("flat-input");
        internshipCombo.setMaxWidth(Double.MAX_VALUE);
        internshipCombo.setPromptText("General experience (optional)");
        ComboBoxUtils.applyComboFont(internshipCombo, 13);

        if (isEdit) {
            ReviewStorage.WorkedPartner matchedPartner = findPartner(workedStudents, existing.getStudentEmail());
            if (matchedPartner == null) {
                matchedPartner = new ReviewStorage.WorkedPartner(
                        existing.getStudentEmail(),
                        existing.getStudentName(),
                        new ArrayList<>()
                );
                studentCombo.getItems().add(matchedPartner);
            }
            studentCombo.setValue(matchedPartner);
            studentCombo.setDisable(true);
            loadInternshipsIntoCombo(
                    internshipCombo,
                    matchedPartner.getInternships(),
                    existing.getInternshipId(),
                    existing.getInternshipTitle()
            );
        } else {
            studentCombo.setOnAction(event -> {
                ReviewStorage.WorkedPartner chosen = studentCombo.getValue();
                if (chosen != null) {
                    loadInternshipsIntoCombo(internshipCombo, chosen.getInternships(), "", "");
                }
            });
            if (workedStudents.size() == 1) {
                ReviewStorage.WorkedPartner onlyStudent = workedStudents.get(0);
                studentCombo.setValue(onlyStudent);
                loadInternshipsIntoCombo(internshipCombo, onlyStudent.getInternships(), "", "");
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
        titleField.setPromptText("Short headline (e.g., Proactive learner and reliable teammate)");
        titleField.setFont(AppFonts.inputText());
        titleField.getStyleClass().add("flat-input");

        TextArea commentArea = new TextArea(isEdit ? TextUtils.safe(existing.getComment()) : "");
        commentArea.setPromptText("Share strengths, collaboration, and growth highlights...");
        commentArea.setWrapText(true);
        commentArea.setPrefRowCount(4);
        commentArea.setFont(AppFonts.inputText());
        commentArea.getStyleClass().add("flat-input");

        VBox content = new VBox(
                10,
                DashboardViews.createLabel("Student *", "common-label", 13, true),
                studentCombo,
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
            if (!isEdit && studentCombo.getValue() == null) {
                AlertUtils.showWarning("Missing Student", "Select a Student", "Please pick a student to review.");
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
                    ReviewStorage.WorkedPartner student = studentCombo.getValue();
                    Review review = new Review(
                            ReviewStorage.generateReviewId(),
                            internshipId,
                            internshipTitle,
                            orgEmail,
                            currentOrganizationName(),
                            student.getEmail(),
                            student.getName(),
                            selectedRatingValue[0],
                            TextUtils.safe(titleField.getText()),
                            TextUtils.safe(commentArea.getText()),
                            LocalDate.now(),
                            "",
                            Review.ROLE_ORGANIZATION
                    );
                    ReviewStorage.saveReview(review);
                    NotificationStorage.create(
                            student.getEmail(),
                            "REVIEW",
                            "New " + review.getRating() + "-Star Review from " + currentOrganizationName(),
                            currentOrganizationName() + " reviewed your internship work: \"" + review.getTitle() + "\"."
                    );
                }
                return true;
            } catch (IOException exception) {
                AlertUtils.showError("Review Error", "Save Failed", "Unable to save this review right now.");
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
                "Your review for " + TextUtils.safeOrFallback(review.getStudentName(), "this student") + " will be permanently deleted."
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

    private void openReplyDialog(Review review) {
        Dialog<Boolean> dialog = new Dialog<>();
        dialog.setResizable(true);
        dialog.setTitle("Reply to Review");
        dialog.setHeaderText("Respond to " + TextUtils.safeOrFallback(review.getStudentName(), "Student"));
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

                String orgName = currentOrganizationName();
                NotificationStorage.create(
                        review.getStudentEmail(),
                        "REVIEW",
                        orgName + " replied to your review",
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

    private List<Review> loadScopedReviews(String orgEmail) {
        try {
            return switch (selectedScope) {
                case FILTER_WE_WROTE -> ReviewStorage.loadReviewsWrittenByOrganization(orgEmail);
                case FILTER_ALL_REVIEWS -> ReviewStorage.loadReviewsByOrganization(orgEmail);
                default -> ReviewStorage.loadReviewsAboutOrganization(orgEmail);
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
            boolean hasReply = !TextUtils.safe(review.getOrganizationReply()).isEmpty();
            if ("Replied".equals(selectedReplyStatus) && !hasReply) {
                continue;
            }
            if ("Needs Reply".equals(selectedReplyStatus) && hasReply) {
                continue;
            }
            if (!needle.isEmpty()) {
                String haystack = String.join(" ",
                        TextUtils.safe(review.getStudentName()),
                        TextUtils.safe(review.getStudentEmail()),
                        TextUtils.safe(review.getInternshipTitle()),
                        TextUtils.safe(review.getTitle()),
                        TextUtils.safe(review.getComment())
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
        if (!FILTER_ABOUT_US.equals(selectedScope)) count++;
        if (selectedRating != null && !"All Ratings".equals(selectedRating)) count++;
        if (selectedReplyStatus != null && !"All".equals(selectedReplyStatus)) count++;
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

    private String currentOrganizationEmail() {
        return context != null && context.organization != null
                ? TextUtils.safe(context.organization.getEmail())
                : "";
    }

    private String currentOrganizationName() {
        return context != null && context.organization != null
                ? TextUtils.safeOrFallback(context.organization.getOrganizationName(), currentOrganizationEmail())
                : "Organization";
    }
}
