package com.abol.common;

import javafx.scene.Cursor;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;
import org.kordamp.ikonli.javafx.FontIcon;

/**
 * Shared UI factory methods used across all dashboards.
 * Visual styling is applied strictly through CSS classes and AppFonts.
 */
public class DashboardViews {

    protected DashboardViews() {
    }

    public static Label heading(String text) {
        Label label = new Label(text);
        label.getStyleClass().addAll("common-heading", "page-heading");
        label.setFont(AppFonts.pageHeading());
        label.setWrapText(true);
        return label;
    }

    public static Label sectionHeading(String text) {
        Label label = new Label(text);
        label.getStyleClass().addAll("common-heading", "section-heading");
        label.setFont(AppFonts.sectionHeading());
        return label;
    }

    public static Label bodyText(String text) {
        Label label = new Label(text);
        label.getStyleClass().addAll("common-text", "body-text");
        label.setFont(AppFonts.description());
        label.setWrapText(true);
        return label;
    }

    public static Label heroHeading(String text) {
        Label label = new Label(text);
        label.getStyleClass().addAll("common-heading", "hero-heading");
        label.setFont(AppFonts.pageHeading());
        label.setWrapText(true);
        return label;
    }

    public static Label heroDescription(String text) {
        Label label = new Label(text);
        label.getStyleClass().addAll("common-text", "hero-description");
        label.setFont(AppFonts.description());
        label.setWrapText(true);
        return label;
    }

    public static VBox emptyCard(String title, String description) {
        Label titleLabel = new Label(title);
        titleLabel.setFont(AppFonts.cardTitle());
        titleLabel.getStyleClass().addAll("common-heading", "empty-card-title");

        Label descriptionLabel = bodyText(description);
        VBox card = new VBox(8, titleLabel, descriptionLabel);
        card.getStyleClass().add("empty-card");
        return card;
    }

    public static VBox detailLine(String title, String value) {
        Label titleLabel = new Label(title);
        titleLabel.setFont(AppFonts.fieldLabel());
        titleLabel.getStyleClass().addAll("common-text", "detail-title");

        Label valueLabel = new Label(value);
        valueLabel.setFont(AppFonts.description());
        valueLabel.getStyleClass().addAll("common-label", "detail-value");
        valueLabel.setWrapText(true);

        return new VBox(4, titleLabel, valueLabel);
    }

    public static Button primaryButton(String text) {
        Button button = new Button(text);
        button.getStyleClass().add("primary-button");
        button.setFont(AppFonts.buttonText());
        button.setCursor(Cursor.HAND);
        return button;
    }

    public static Button textButton(String text) {
        Button button = new Button(text);
        button.getStyleClass().add("text-button");
        button.setFont(AppFonts.linkText());
        button.setCursor(Cursor.HAND);
        return button;
    }

    public static Button backLink(String text) {
        FontIcon icon = new FontIcon(FontAwesomeSolid.ARROW_LEFT);
        icon.setIconSize(12);
        icon.getStyleClass().add("back-link-icon");

        Button link = new Button(text);
        link.setGraphic(icon);
        link.setGraphicTextGap(7);
        link.getStyleClass().add("back-link");
        link.setFont(AppFonts.linkText());
        link.setCursor(Cursor.HAND);
        return link;
    }

    public static Label createLabel(String text, String styleClass, double fontSize, boolean bold) {
        Label label = new Label(text);
        label.getStyleClass().addAll("common-label", styleClass);
        label.setFont(bold ? AppFonts.poppinsSemiBold(fontSize) : AppFonts.poppinsRegular(fontSize));
        return label;
    }

    public static Label createLink(String text) {
        Label link = new Label(text);
        link.getStyleClass().add("common-link");
        link.setFont(AppFonts.badgeText());
        link.setCursor(Cursor.HAND);
        return link;
    }

    public static Button createButton(String text, String styleClass, double fontSize) {
        Button button = new Button(text);
        button.getStyleClass().add(styleClass);
        button.setFont(AppFonts.poppinsSemiBold(fontSize));
        button.setCursor(Cursor.HAND);
        return button;
    }

    public static Region createSpacer() {
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        return spacer;
    }

    public static void addEqualColumns(GridPane grid, int numberOfColumns) {
        for (int i = 0; i < numberOfColumns; i++) {
            ColumnConstraints column = new ColumnConstraints();
            column.setPercentWidth(100.0 / numberOfColumns);
            column.setHgrow(Priority.ALWAYS);
            column.setFillWidth(true);
            grid.getColumnConstraints().add(column);
        }
    }
}
