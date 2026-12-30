package com.abol.common;

import com.abol.model.Review;
import com.abol.storage.ReviewStorage;

import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;
import org.kordamp.ikonli.javafx.FontIcon;

/**
 * Shared UI helpers for rendering star ratings, summary breakdown cards, and review cards.
 */
public final class ReviewsPanelHelper {

    private ReviewsPanelHelper() {
    }

    /**
     * Builds a read-only row of 5 star icons reflecting the given rating (1..5).
     */
    public static HBox createStarRow(int rating, int iconSize) {
        HBox row = new HBox(3);
        row.setAlignment(Pos.CENTER_LEFT);
        for (int i = 1; i <= 5; i++) {
            FontIcon star = new FontIcon(FontAwesomeSolid.STAR);
            star.setIconSize(iconSize);
            star.getStyleClass().add(i <= rating ? "star-filled" : "star-empty");
            row.getChildren().add(star);
        }
        return row;
    }

    /**
     * Builds an interactive 1..5 star selector and notifies onRatingChanged whenever clicked.
     */
    public static HBox createStarPicker(int initialRating, IntConsumer onRatingChanged) {
        int[] selected = {Math.max(1, Math.min(5, initialRating))};
        Button[] buttons = new Button[5];
        HBox container = new HBox(6);
        container.setAlignment(Pos.CENTER_LEFT);

        Runnable paint = () -> {
            for (int i = 0; i < 5; i++) {
                FontIcon icon = new FontIcon(FontAwesomeSolid.STAR);
                icon.setIconSize(20);
                icon.getStyleClass().add(i < selected[0] ? "star-filled" : "star-empty");
                buttons[i].setGraphic(icon);
            }
        };

        for (int i = 0; i < 5; i++) {
            final int value = i + 1;
            Button button = new Button();
            button.getStyleClass().add("star-picker-button");
            button.setCursor(Cursor.HAND);
            button.setOnAction(event -> {
                selected[0] = value;
                paint.run();
                if (onRatingChanged != null) {
                    onRatingChanged.accept(value);
                }
            });
            buttons[i] = button;
            container.getChildren().add(button);
        }

        paint.run();
        return container;
    }

    /**
     * Builds a rating overview card containing the average score, total count, and 5-to-1 breakdown bars.
     */
    public static HBox createSummaryCard(List<Review> reviews, String subtitle) {
        double average = ReviewStorage.calculateAverageRating(reviews);
        int total = reviews == null ? 0 : reviews.size();

        Label avgLabel = new Label(String.format(Locale.ENGLISH, "%.1f", average));
        avgLabel.setFont(AppFonts.poppinsBold(34));
        avgLabel.getStyleClass().add("review-average-score");

        HBox stars = createStarRow((int) Math.round(average), 14);

        Label countLabel = new Label(total + (total == 1 ? " review" : " reviews"));
        countLabel.setFont(AppFonts.poppinsRegular(12));
        countLabel.getStyleClass().add("body-text");

        VBox scoreCol = new VBox(4, avgLabel, stars, countLabel);
        scoreCol.setAlignment(Pos.CENTER_LEFT);
        scoreCol.getStyleClass().add("review-score-column");

        VBox barsCol = new VBox(6);
        HBox.setHgrow(barsCol, Priority.ALWAYS);

        if (subtitle != null && !subtitle.isBlank()) {
            Label sub = new Label(subtitle);
            sub.setFont(AppFonts.cardTitle());
            sub.getStyleClass().add("common-heading");
            barsCol.getChildren().add(sub);
        }

        for (int star = 5; star >= 1; star--) {
            int count = countByStar(reviews, star);
            double ratio = total == 0 ? 0.0 : (double) count / total;

            Label label = new Label(star + "★");
            label.setFont(AppFonts.poppinsSemiBold(12));
            label.getStyleClass().add("rating-bar-label");

            ProgressBar bar = new ProgressBar(ratio);
            bar.setMaxWidth(Double.MAX_VALUE);
            bar.getStyleClass().add("rating-bar");
            HBox.setHgrow(bar, Priority.ALWAYS);

            Label numLabel = new Label(String.valueOf(count));
            numLabel.setFont(AppFonts.poppinsRegular(12));
            numLabel.getStyleClass().add("rating-bar-count");

            HBox row = new HBox(10, label, bar, numLabel);
            row.setAlignment(Pos.CENTER_LEFT);
            barsCol.getChildren().add(row);
        }

        HBox card = new HBox(28, scoreCol, barsCol);
        card.setAlignment(Pos.CENTER_LEFT);
        card.getStyleClass().addAll("content-card", "review-summary-card");
        return card;
    }

    /**
     * Builds a styled review card displaying metadata, star rating, comment, optional reply, and action slot.
     */
    public static VBox createReviewCard(
            Review review,
            boolean showOrganizationName,
            HBox actionsRow
    ) {
        return createReviewCard(review, showOrganizationName, actionsRow, null, null);
    }

    /**
     * Builds a styled review card with a click handler on the primary profile avatar and name.
     */
    public static VBox createReviewCard(
            Review review,
            boolean showOrganizationName,
            HBox actionsRow,
            Consumer<Review> onProfileClicked
    ) {
        return createReviewCard(review, showOrganizationName, actionsRow, onProfileClicked, null);
    }

    /**
     * Builds a styled review card with click handlers for primary profile and optional secondary reviewer link.
     */
    public static VBox createReviewCard(
            Review review,
            boolean showOrganizationName,
            HBox actionsRow,
            Consumer<Review> onProfileClicked,
            Consumer<Review> onSecondaryProfileClicked
    ) {
        boolean fromOrganization = review.isFromOrganization();
        String orgDisplay = TextUtils.safeOrFallback(review.getOrganizationName(), review.getOrganizationEmail());
        String studentDisplay = TextUtils.safeOrFallback(review.getStudentName(), review.getStudentEmail());
        String primaryName = showOrganizationName ? orgDisplay : studentDisplay;

        Label avatar = new Label(TextUtils.extractInitials(primaryName, "AB"));
        avatar.setFont(AppFonts.poppinsSemiBold(12));
        avatar.getStyleClass().add("review-avatar");

        Label nameLabel = new Label(primaryName);
        nameLabel.setFont(AppFonts.cardTitle());
        nameLabel.getStyleClass().add("review-author");

        if (onProfileClicked != null) {
            avatar.setCursor(Cursor.HAND);
            avatar.setOnMouseClicked(event -> onProfileClicked.accept(review));
            nameLabel.setCursor(Cursor.HAND);
            nameLabel.getStyleClass().add("clickable-profile-link");
            nameLabel.setOnMouseClicked(event -> onProfileClicked.accept(review));
        }

        VBox authorBox = new VBox(2, nameLabel);
        String internshipSuffix = TextUtils.safe(review.getInternshipTitle()).isEmpty()
                ? ""
                : "  •  " + review.getInternshipTitle();

        if (showOrganizationName && onSecondaryProfileClicked != null) {
            String prefixText = fromOrganization ? "Organization review for " : "By ";
            Label prefixLabel = new Label(prefixText);
            prefixLabel.setFont(AppFonts.poppinsRegular(12));
            prefixLabel.getStyleClass().add("body-text");

            Label studentLink = new Label(TextUtils.safeOrFallback(review.getStudentName(), "Student"));
            studentLink.setFont(AppFonts.poppinsRegular(12));
            studentLink.getStyleClass().addAll("body-text", "clickable-profile-link");
            studentLink.setCursor(Cursor.HAND);
            studentLink.setOnMouseClicked(event -> onSecondaryProfileClicked.accept(review));

            HBox metaRow = new HBox(0, prefixLabel, studentLink);
            metaRow.setAlignment(Pos.CENTER_LEFT);
            if (!internshipSuffix.isEmpty()) {
                Label internshipMeta = new Label(internshipSuffix);
                internshipMeta.setFont(AppFonts.poppinsRegular(12));
                internshipMeta.getStyleClass().add("body-text");
                metaRow.getChildren().add(internshipMeta);
            }
            authorBox.getChildren().add(metaRow);
        } else {
            String secondaryMeta;
            if (showOrganizationName) {
                secondaryMeta = (fromOrganization ? "Organization review for " : "By ")
                        + TextUtils.safeOrFallback(review.getStudentName(), "Student")
                        + internshipSuffix;
            } else {
                String directionTag = fromOrganization ? "Your review for student" : "Student review";
                secondaryMeta = directionTag + "  •  "
                        + TextUtils.safeOrFallback(review.getInternshipTitle(), "General Experience");
            }

            Label metaLabel = new Label(secondaryMeta);
            metaLabel.setFont(AppFonts.poppinsRegular(12));
            metaLabel.getStyleClass().add("body-text");
            authorBox.getChildren().add(metaLabel);
        }

        HBox.setHgrow(authorBox, Priority.ALWAYS);

        Label dateLabel = new Label(TextUtils.formatDate(review.getCreatedDate()));
        dateLabel.setFont(AppFonts.poppinsRegular(11));
        dateLabel.getStyleClass().add("review-date");

        HBox header = new HBox(12, avatar, authorBox, dateLabel);
        header.setAlignment(Pos.CENTER_LEFT);

        HBox ratingRow = new HBox(10, createStarRow(review.getRating(), 13));
        ratingRow.setAlignment(Pos.CENTER_LEFT);
        if (!TextUtils.safe(review.getTitle()).isEmpty()) {
            Label titleLabel = new Label(review.getTitle());
            titleLabel.setFont(AppFonts.cardTitle());
            titleLabel.getStyleClass().add("review-title");
            titleLabel.setWrapText(true);
            ratingRow.getChildren().add(titleLabel);
        }

        Label commentLabel = new Label(TextUtils.safe(review.getComment()));
        commentLabel.setFont(AppFonts.description());
        commentLabel.getStyleClass().add("review-comment");
        commentLabel.setWrapText(true);

        VBox card = new VBox(10, header, ratingRow, commentLabel);
        card.getStyleClass().addAll("content-card", "review-card");

        if (!TextUtils.safe(review.getOrganizationReply()).isEmpty()) {
            String replyAuthor = fromOrganization
                    ? TextUtils.safeOrFallback(review.getStudentName(), "Student")
                    : TextUtils.safeOrFallback(review.getOrganizationName(), "Organization");
            Label replyHeader = new Label("Reply from " + replyAuthor);
            replyHeader.setFont(AppFonts.poppinsSemiBold(12));
            replyHeader.getStyleClass().add("review-reply-header");

            Label replyBody = new Label(review.getOrganizationReply());
            replyBody.setFont(AppFonts.poppinsRegular(12));
            replyBody.getStyleClass().add("review-reply-text");
            replyBody.setWrapText(true);

            VBox replyBox = new VBox(4, replyHeader, replyBody);
            replyBox.getStyleClass().add("review-reply-box");
            card.getChildren().add(replyBox);
        }

        if (actionsRow != null && !actionsRow.getChildren().isEmpty()) {
            card.getChildren().add(actionsRow);
        }

        return card;
    }

    /**
     * Builds a review slider with average rating summary, 5-star row, review count,
     * and animated/interactive carousel navigation (< and >) for cycling through reviews.
     */
    public static VBox createReviewSliderSection(
            List<Review> reviews,
            boolean showOrganizationName,
            String sectionTitle
    ) {
        VBox section = new VBox(12);
        section.getStyleClass().add("review-slider-section");

        List<Review> safeReviews = reviews == null ? Collections.emptyList() : reviews;
        int total = safeReviews.size();
        double average = ReviewStorage.calculateAverageRating(safeReviews);

        HBox headerRow = new HBox(12);
        headerRow.setAlignment(Pos.CENTER_LEFT);

        Label titleLabel = new Label(sectionTitle);
        titleLabel.setFont(AppFonts.sectionHeading());
        titleLabel.getStyleClass().add("section-heading");
        HBox.setHgrow(titleLabel, Priority.ALWAYS);

        headerRow.getChildren().add(titleLabel);

        HBox ratingBadge = new HBox(6);
        ratingBadge.setAlignment(Pos.CENTER_RIGHT);
        ratingBadge.getStyleClass().add("review-average-badge");

        if (total > 0) {
            Label scoreLabel = new Label(String.format(Locale.ENGLISH, "%.1f", average));
            scoreLabel.setFont(AppFonts.poppinsBold(14));
            scoreLabel.getStyleClass().add("review-average-score");

            HBox stars = createStarRow((int) Math.round(average), 13);

            Label countLabel = new Label(String.format(Locale.ENGLISH, "(%d %s)", total, total == 1 ? "review" : "reviews"));
            countLabel.setFont(AppFonts.poppinsRegular(12));
            countLabel.getStyleClass().add("body-text");

            ratingBadge.getChildren().addAll(scoreLabel, stars, countLabel);
        } else {
            HBox stars = createStarRow(0, 13);
            Label noRatingLabel = new Label("No reviews yet");
            noRatingLabel.setFont(AppFonts.poppinsRegular(12));
            noRatingLabel.getStyleClass().add("body-text");
            ratingBadge.getChildren().addAll(stars, noRatingLabel);
        }
        headerRow.getChildren().add(ratingBadge);
        section.getChildren().add(headerRow);

        if (total == 0) {
            section.getChildren().add(DashboardViews.emptyCard(
                    "No Reviews Yet",
                    "This account has not received any reviews yet."
            ));
            return section;
        }

        VBox sliderContainer = new VBox(10);
        sliderContainer.getStyleClass().add("review-slider-container");

        HBox navBar = new HBox(10);
        navBar.setAlignment(Pos.CENTER_RIGHT);

        Label counterLabel = new Label(String.format(Locale.ENGLISH, "Review 1 of %d", total));
        counterLabel.setFont(AppFonts.poppinsSemiBold(12));
        counterLabel.getStyleClass().add("body-text");
        HBox.setHgrow(counterLabel, Priority.ALWAYS);

        Button prevBtn = new Button();
        FontIcon prevIcon = new FontIcon(FontAwesomeSolid.CHEVRON_LEFT);
        prevIcon.setIconSize(12);
        prevBtn.setGraphic(prevIcon);
        prevBtn.getStyleClass().add("directory-pagination-btn");
        prevBtn.setCursor(Cursor.HAND);

        Button nextBtn = new Button();
        FontIcon nextIcon = new FontIcon(FontAwesomeSolid.CHEVRON_RIGHT);
        nextIcon.setIconSize(12);
        nextBtn.setGraphic(nextIcon);
        nextBtn.getStyleClass().add("directory-pagination-btn");
        nextBtn.setCursor(Cursor.HAND);

        if (total <= 1) {
            prevBtn.setDisable(true);
            nextBtn.setDisable(true);
        }

        navBar.getChildren().addAll(counterLabel, prevBtn, nextBtn);

        StackPane cardHolder = new StackPane();
        int[] currentIndex = {0};

        Runnable renderCurrent = () -> {
            cardHolder.getChildren().clear();
            Review currentReview = safeReviews.get(currentIndex[0]);
            VBox card = createReviewCard(currentReview, showOrganizationName, null);
            cardHolder.getChildren().add(card);
            counterLabel.setText(String.format(Locale.ENGLISH, "Review %d of %d", currentIndex[0] + 1, total));
        };

        prevBtn.setOnAction(event -> {
            currentIndex[0] = (currentIndex[0] - 1 + total) % total;
            renderCurrent.run();
        });

        nextBtn.setOnAction(event -> {
            currentIndex[0] = (currentIndex[0] + 1) % total;
            renderCurrent.run();
        });

        renderCurrent.run();

        sliderContainer.getChildren().addAll(navBar, cardHolder);
        section.getChildren().add(sliderContainer);

        return section;
    }

    private static int countByStar(List<Review> reviews, int star) {
        if (reviews == null) {
            return 0;
        }
        int count = 0;
        for (Review review : reviews) {
            if (review.getRating() == star) {
                count++;
            }
        }
        return count;
    }
}
