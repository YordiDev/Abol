package com.abol.fxml.organization;

import com.abol.common.AlertUtils;
import com.abol.common.AppFonts;
import com.abol.common.ComboBoxUtils;

import java.util.ArrayList;
import java.util.List;

import javafx.scene.Node;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import static com.abol.common.DashboardViews.addEqualColumns;
import static com.abol.common.DashboardViews.createLabel;
import static com.abol.fxml.organization.OrganizationViews.createSectionCard;

final class OrganizationInternshipForm {

    private OrganizationInternshipForm() {
    }

    static String normalizeCommaSeparated(String value) {

        if (value == null || value.isBlank()) {
            return null;
        }

        String[] parts = value.split(",", -1);

        List<String> cleanedValues = new ArrayList<>();

        for (String part : parts) {

            String cleaned = part.trim();

            if (cleaned.isEmpty()) {
                return null;
            }

            cleanedValues.add(cleaned);
        }

        return String.join(", ", cleanedValues);
    }

    static String getComboValue(ComboBox<String> comboBox) {
        return ComboBoxUtils.getText(comboBox);
    }

    static void showFormError(String message) {
        AlertUtils.showWarning(
                "Invalid Internship Information",
                "Please Check Your Information",
                message
        );
    }

    static VBox createInternshipFormSection(String title) {

        VBox section = createSectionCard();

        Label heading = createLabel(
                title,
                "section-heading",
                18,
                true
        );

        section.getChildren().add(heading);

        return section;
    }

    static GridPane createInternshipFormGrid() {

        GridPane grid = new GridPane();

        grid.getStyleClass().add(
                "internship-form-grid"
        );

        grid.setHgap(18);
        grid.setVgap(16);

        addEqualColumns(grid, 2);

        return grid;
    }

    static TextField createInternshipTextField(String prompt) {

        TextField field = new TextField();

        field.setPromptText(prompt);

        field.getStyleClass().add("common-input");
        field.setMaxWidth(Double.MAX_VALUE);

        field.setFont(AppFonts.inputText());

        return field;
    }

    static TextArea createInternshipTextArea(String prompt) {

        TextArea area = new TextArea();

        area.setPromptText(prompt);

        area.getStyleClass().add("common-text-area");

        area.setWrapText(true);
        area.setPrefRowCount(3);
        area.setMinHeight(85);
        area.setMaxWidth(Double.MAX_VALUE);

        area.setFont(AppFonts.inputText());

        return area;
    }

    static ComboBox<String> createInternshipCombo(
            String prompt,
            String... options
    ) {

        ComboBox<String> comboBox = new ComboBox<>();
        comboBox.getItems().addAll(options);
        comboBox.setPromptText(prompt);
        comboBox.getStyleClass().add("common-combo");
        comboBox.setMaxWidth(Double.MAX_VALUE);
        ComboBoxUtils.applyStandardStyle(comboBox, 13);
        return comboBox;
    }

    static void addInternshipFormField(
            GridPane grid,
            String title,
            Node control,
            int column,
            int row
    ) {

        addInternshipFormField(
                grid,
                title,
                control,
                column,
                row,
                1
        );
    }

    static void addInternshipFormField(
            GridPane grid,
            String title,
            Node control,
            int column,
            int row,
            int columnSpan
    ) {

        Label label = createLabel(
                title,
                "common-label",
                13,
                true
        );

        VBox fieldContainer = new VBox(
                8,
                label,
                control
        );

        fieldContainer.getStyleClass().add(
                "internship-form-field"
        );

        fieldContainer.setMaxWidth(Double.MAX_VALUE);

        GridPane.setHgrow(
                fieldContainer,
                Priority.ALWAYS
        );

        grid.add(
                fieldContainer,
                column,
                row,
                columnSpan,
                1
        );
    }
}
