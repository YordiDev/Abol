package com.abol.fxml.components;

import com.abol.common.AppFonts;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

/**
 * Controller for the shared simple-page.fxml component used by placeholder and info screens.
 */
public class SimplePageController {

    @FXML
    private Label titleLabel;

    @FXML
    private Label descriptionLabel;

    @FXML
    private VBox emptyCard;

    @FXML
    private Label emptyTitleLabel;

    @FXML
    private Label emptyDescriptionLabel;

    @FXML
    private void initialize() {
        if (titleLabel != null) {
            titleLabel.setFont(AppFonts.pageHeading());
        }
        if (descriptionLabel != null) {
            descriptionLabel.setFont(AppFonts.description());
        }
        if (emptyTitleLabel != null) {
            emptyTitleLabel.setFont(AppFonts.cardTitle());
        }
        if (emptyDescriptionLabel != null) {
            emptyDescriptionLabel.setFont(AppFonts.description());
        }
    }

    /**
     * Populates the heading, description, and optional empty-state card.
     */
    public void configure(
            String title,
            String description,
            String emptyTitle,
            String emptyDescription
    ) {
        if (titleLabel != null) {
            titleLabel.setText(title == null ? "" : title);
        }
        if (descriptionLabel != null) {
            descriptionLabel.setText(description == null ? "" : description);
        }

        boolean showEmptyCard = emptyTitle != null && !emptyTitle.isBlank();
        if (emptyCard != null) {
            emptyCard.setVisible(showEmptyCard);
            emptyCard.setManaged(showEmptyCard);
        }
        if (emptyTitleLabel != null) {
            emptyTitleLabel.setText(emptyTitle == null ? "" : emptyTitle);
        }
        if (emptyDescriptionLabel != null) {
            emptyDescriptionLabel.setText(emptyDescription == null ? "" : emptyDescription);
        }
    }
}
