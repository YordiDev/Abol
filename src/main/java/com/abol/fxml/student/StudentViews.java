package com.abol.fxml.student;

import com.abol.common.AlertUtils;
import com.abol.common.DashboardViews;

import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

/**
 * Student dashboard UI helper facade delegating shared primitives to DashboardViews and AlertUtils.
 */
final class StudentViews extends DashboardViews {

    private StudentViews() {
    }

    public static VBox emptyCard(String title, String description) {
        return DashboardViews.emptyCard(title, description);
    }

    public static VBox detailLine(String title, String value) {
        return DashboardViews.detailLine(title, value);
    }

    public static Label heading(String text) {
        return DashboardViews.heading(text);
    }

    public static Label sectionHeading(String text) {
        return DashboardViews.sectionHeading(text);
    }

    public static Label bodyText(String text) {
        return DashboardViews.bodyText(text);
    }

    public static Label heroHeading(String text) {
        return DashboardViews.heroHeading(text);
    }

    public static Label heroDescription(String text) {
        return DashboardViews.heroDescription(text);
    }

    public static Button primaryButton(String text) {
        return DashboardViews.primaryButton(text);
    }

    public static Button textButton(String text) {
        return DashboardViews.textButton(text);
    }

    public static void showMessage(Alert.AlertType type, String title, String message) {
        AlertUtils.showMessage(type, title, message);
    }
}
