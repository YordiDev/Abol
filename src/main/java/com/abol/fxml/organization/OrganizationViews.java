package com.abol.fxml.organization;

import com.abol.common.DashboardViews;
import com.abol.common.TextUtils;

import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

/**
 * Organization dashboard UI helper facade delegating shared primitives to DashboardViews and TextUtils.
 */
final class OrganizationViews extends DashboardViews {

    private static final String DEFAULT_INITIALS = "OR";

    private OrganizationViews() {
    }

    public static String getInitials(String name) {
        return TextUtils.extractInitials(name, DEFAULT_INITIALS);
    }

    public static void addEqualColumns(GridPane grid, int numberOfColumns) {
        DashboardViews.addEqualColumns(grid, numberOfColumns);
    }

    public static VBox createSectionCard() {
        VBox section = new VBox(16);
        section.getStyleClass().addAll("content-card", "organization-section-card");
        section.setMinWidth(0);
        section.setMaxWidth(Double.MAX_VALUE);
        return section;
    }

    public static Label createLabel(String text, String styleClass, double fontSize, boolean bold) {
        return DashboardViews.createLabel(text, styleClass, fontSize, bold);
    }

    public static Label createLink(String text) {
        return DashboardViews.createLink(text);
    }

    public static Button createButton(String text, String styleClass, double fontSize) {
        return DashboardViews.createButton(text, styleClass, fontSize);
    }

    public static Region createSpacer() {
        return DashboardViews.createSpacer();
    }
}
