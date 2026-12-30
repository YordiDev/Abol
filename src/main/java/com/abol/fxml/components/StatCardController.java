package com.abol.fxml.components;

import com.abol.common.AppFonts;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

import org.kordamp.ikonli.javafx.FontIcon;

/**
 * Controller for the reusable KPI stat card component (stat-card.fxml).
 */
public class StatCardController {

    @FXML
    private VBox cardRoot;

    @FXML
    private FontIcon iconView;

    @FXML
    private Label numberLabel;

    @FXML
    private Label titleLabel;

    @FXML
    private Label descriptionLabel;

    @FXML
    private void initialize() {
        if (numberLabel != null) {
            numberLabel.setFont(AppFonts.kpiNumber());
        }
        if (titleLabel != null) {
            titleLabel.setFont(AppFonts.cardTitle());
        }
        if (descriptionLabel != null) {
            descriptionLabel.setFont(AppFonts.description());
        }
    }

    /**
     * Configures the stat card content and icon literal.
     */
    public void configure(String iconLiteral, String value, String title, String description) {
        if (iconView != null && iconLiteral != null && !iconLiteral.isBlank()) {
            iconView.setIconLiteral(iconLiteral);
        }
        if (numberLabel != null) {
            numberLabel.setText(value == null ? "0" : value);
        }
        if (titleLabel != null) {
            titleLabel.setText(title == null ? "" : title);
        }
        if (descriptionLabel != null) {
            descriptionLabel.setText(description == null ? "" : description);
        }
    }

    public void setValue(String value) {
        if (numberLabel != null) {
            numberLabel.setText(value == null ? "0" : value);
        }
    }

    public VBox getCardRoot() {
        return cardRoot;
    }
}
