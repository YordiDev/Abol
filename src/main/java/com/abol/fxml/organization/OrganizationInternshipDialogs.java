package com.abol.fxml.organization;

import com.abol.common.AlertUtils;
import com.abol.common.AppFonts;
import com.abol.common.ComboBoxUtils;
import com.abol.common.ProfileOptions;
import com.abol.common.TextUtils;
import com.abol.common.ValidationUtils;
import com.abol.model.Internship;
import com.abol.storage.InternshipStorage;

import java.io.IOException;
import java.time.LocalDate;
import java.util.logging.Level;
import java.util.logging.Logger;

import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Dialog;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;

import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;

import static com.abol.fxml.organization.OrganizationInternshipForm.addInternshipFormField;
import static com.abol.fxml.organization.OrganizationInternshipForm.createInternshipCombo;
import static com.abol.fxml.organization.OrganizationInternshipForm.createInternshipFormGrid;
import static com.abol.fxml.organization.OrganizationInternshipForm.createInternshipFormSection;
import static com.abol.fxml.organization.OrganizationInternshipForm.createInternshipTextArea;
import static com.abol.fxml.organization.OrganizationInternshipForm.createInternshipTextField;
import static com.abol.fxml.organization.OrganizationInternshipForm.getComboValue;
import static com.abol.fxml.organization.OrganizationInternshipForm.normalizeCommaSeparated;
import static com.abol.fxml.organization.OrganizationInternshipForm.showFormError;

final class OrganizationInternshipDialogs {

    private static final Logger LOGGER = Logger.getLogger(OrganizationInternshipDialogs.class.getName());

    private OrganizationInternshipDialogs() {
    }

    static void showEditInternship(
            OrganizationDashboardContext context,
            Internship internship,
            Runnable onSaved
    ) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Edit Internship");
        dialog.setHeaderText("Update Internship Information");
        AlertUtils.styleDialogPane(dialog.getDialogPane(), FontAwesomeSolid.EDIT);

        ButtonType saveButtonType = new ButtonType("Save Changes", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveButtonType, ButtonType.CANCEL);

        VBox basicSection = createInternshipFormSection("Basic Information");
        GridPane basicGrid = createInternshipFormGrid();

        TextField titleField = createInternshipTextField("Internship title");
        titleField.setText(internship.getTitle());

        ComboBox<String> categoryCombo = createInternshipCombo(
                "Select category",
                "Software Development",
                "IT and Networking",
                "Data Science",
                "Engineering",
                "Business and Management",
                "Marketing",
                "Finance and Accounting",
                "Design and Creative",
                "Healthcare",
                "Education"
        );
        categoryCombo.setEditable(true);
        categoryCombo.setValue(internship.getCategory());

        TextField positionsField = createInternshipTextField("Available positions");
        positionsField.setText(String.valueOf(internship.getAvailablePositions()));
        ValidationUtils.applyDigitsOnlyFilter(positionsField);

        TextArea descriptionField = createInternshipTextArea("Internship description");
        descriptionField.setText(internship.getDescription());

        addInternshipFormField(basicGrid, "Internship Title *", titleField, 0, 0);
        addInternshipFormField(basicGrid, "Category *", categoryCombo, 1, 0);
        addInternshipFormField(basicGrid, "Available Positions *", positionsField, 0, 1);
        addInternshipFormField(basicGrid, "Description *", descriptionField, 0, 2, 2);
        basicSection.getChildren().add(basicGrid);

        VBox requirementsSection = createInternshipFormSection("Requirements");
        GridPane requirementsGrid = createInternshipFormGrid();

        TextArea skillsField = createInternshipTextArea("Required skills separated by commas");
        skillsField.setText(internship.getRequiredSkills());

        TextArea preferredFieldsField = createInternshipTextArea("Preferred fields separated by commas");
        preferredFieldsField.setText(internship.getPreferredFields());

        TextArea qualificationsField = createInternshipTextArea("Additional qualifications");
        qualificationsField.setText(internship.getQualifications());

        addInternshipFormField(requirementsGrid, "Required Skills *", skillsField, 0, 0);
        addInternshipFormField(requirementsGrid, "Preferred Fields of Study *", preferredFieldsField, 1, 0);
        addInternshipFormField(requirementsGrid, "Additional Qualifications", qualificationsField, 0, 1, 2);
        requirementsSection.getChildren().add(requirementsGrid);

        VBox detailsSection = createInternshipFormSection("Internship Details");
        GridPane detailsGrid = createInternshipFormGrid();

        ComboBox<String> arrangementCombo = createInternshipCombo(
                "Select arrangement",
                "On-site",
                "Remote",
                "Hybrid"
        );
        arrangementCombo.setValue(internship.getWorkingArrangement());

        ComboBox<String> durationCombo = createInternshipCombo(
                "Select duration",
                "1 Month",
                "2 Months",
                "3 Months",
                "4 Months",
                "6 Months",
                "9 Months",
                "12 Months"
        );
        durationCombo.setEditable(true);
        durationCombo.setValue(internship.getDuration());

        ComboBox<String> locationCombo = createInternshipCombo(
                "Select location",
                "Addis Ababa",
                "Adama",
                "Hawassa",
                "Bahir Dar",
                "Mekelle",
                "Dire Dawa",
                "Jimma",
                "Remote"
        );
        locationCombo.setEditable(true);
        locationCombo.setValue(internship.getLocation());

        DatePicker deadlinePicker = new DatePicker();
        deadlinePicker.getStyleClass().add("date-picker");
        deadlinePicker.setMaxWidth(Double.MAX_VALUE);
        deadlinePicker.setEditable(true);
        if (deadlinePicker.getEditor() != null) {
            deadlinePicker.getEditor().setFont(AppFonts.inputText());
        }
        deadlinePicker.setValue(internship.getDeadline());

        ComboBox<String> compensationCombo = createInternshipCombo(
                "Select compensation",
                ProfileOptions.COMPENSATION_TYPES.toArray(new String[0])
        );
        if (!TextUtils.safe(internship.getCompensation()).isEmpty()) {
            compensationCombo.setValue(
                    ProfileOptions.normalizeOption(ProfileOptions.COMPENSATION_TYPES, internship.getCompensation())
            );
        }

        ComboBox<String> timeCommitmentCombo = createInternshipCombo(
                "Select time commitment",
                ProfileOptions.TIME_COMMITMENTS.toArray(new String[0])
        );
        if (!TextUtils.safe(internship.getTimeCommitment()).isEmpty()) {
            timeCommitmentCombo.setValue(
                    ProfileOptions.normalizeOption(ProfileOptions.TIME_COMMITMENTS, internship.getTimeCommitment())
            );
        }

        ComboBox<String> experienceLevelCombo = createInternshipCombo(
                "Select experience level",
                ProfileOptions.EXPERIENCE_LEVELS.toArray(new String[0])
        );
        if (!TextUtils.safe(internship.getExperienceLevel()).isEmpty()) {
            experienceLevelCombo.setValue(
                    ProfileOptions.normalizeOption(ProfileOptions.EXPERIENCE_LEVELS, internship.getExperienceLevel())
            );
        }

        TextField languagesField = createInternshipTextField("Example: English, Amharic");
        languagesField.setText(TextUtils.safe(internship.getLanguages()));

        TextArea instructionsField = createInternshipTextArea("Application instructions");
        instructionsField.setText(internship.getInstructions());

        addInternshipFormField(detailsGrid, "Working Arrangement *", arrangementCombo, 0, 0);
        addInternshipFormField(detailsGrid, "Duration *", durationCombo, 1, 0);
        addInternshipFormField(detailsGrid, "Location *", locationCombo, 0, 1);
        addInternshipFormField(detailsGrid, "Application Deadline *", deadlinePicker, 1, 1);
        addInternshipFormField(detailsGrid, "Compensation", compensationCombo, 0, 2);
        addInternshipFormField(detailsGrid, "Time Commitment", timeCommitmentCombo, 1, 2);
        addInternshipFormField(detailsGrid, "Experience Level", experienceLevelCombo, 0, 3);
        addInternshipFormField(detailsGrid, "Languages", languagesField, 1, 3);
        addInternshipFormField(detailsGrid, "Application Instructions", instructionsField, 0, 4, 2);
        detailsSection.getChildren().add(detailsGrid);

        VBox formContent = new VBox(16, basicSection, requirementsSection, detailsSection);
        formContent.setPadding(new Insets(10, 16, 12, 10));

        ScrollPane scrollPane = new ScrollPane(formContent);
        scrollPane.setFitToWidth(true);
        scrollPane.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scrollPane.setVbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scrollPane.setPrefViewportWidth(720);
        scrollPane.setPrefViewportHeight(AlertUtils.computeMaxViewportHeight(560));

        dialog.setResizable(true);
        dialog.getDialogPane().setContent(scrollPane);
        dialog.getDialogPane().setPrefWidth(780);
        dialog.getDialogPane().setPrefHeight(AlertUtils.computeMaxViewportHeight(640) + 120);

        Button saveButton = (Button) dialog.getDialogPane().lookupButton(saveButtonType);
        saveButton.addEventFilter(ActionEvent.ACTION, event -> {
            String title = titleField.getText().trim();
            if (title.isEmpty()) {
                showFormError("Please enter an internship title.");
                titleField.requestFocus();
                event.consume();
                return;
            }

            String category = getComboValue(categoryCombo);
            if (category.isEmpty()) {
                showFormError("Please enter an internship category.");
                event.consume();
                return;
            }

            int positions;
            try {
                positions = Integer.parseInt(positionsField.getText().trim());
                if (positions <= 0) {
                    throw new NumberFormatException();
                }
            } catch (NumberFormatException exception) {
                showFormError("Available positions must be a number greater than zero.");
                positionsField.requestFocus();
                event.consume();
                return;
            }

            String description = descriptionField.getText().trim();
            if (description.isEmpty()) {
                showFormError("Please enter an internship description.");
                descriptionField.requestFocus();
                event.consume();
                return;
            }

            String skills = normalizeCommaSeparated(skillsField.getText());
            if (skills == null) {
                showFormError("Enter required skills separated by commas.");
                skillsField.requestFocus();
                event.consume();
                return;
            }

            String preferredFields = normalizeCommaSeparated(preferredFieldsField.getText());
            if (preferredFields == null) {
                showFormError("Enter preferred fields separated by commas.");
                preferredFieldsField.requestFocus();
                event.consume();
                return;
            }

            String arrangement = getComboValue(arrangementCombo);
            if (arrangement.isEmpty()) {
                showFormError("Please select a working arrangement.");
                event.consume();
                return;
            }

            String duration = getComboValue(durationCombo);
            if (duration.isEmpty()) {
                showFormError("Please enter an internship duration.");
                event.consume();
                return;
            }

            String location = getComboValue(locationCombo);
            if (location.isEmpty()) {
                showFormError("Please enter an internship location.");
                event.consume();
                return;
            }

            LocalDate deadline = deadlinePicker.getValue();
            if (deadline == null || !deadline.isAfter(LocalDate.now())) {
                showFormError("Please select a future application deadline.");
                event.consume();
                return;
            }

            internship.setTitle(title);
            internship.setCategory(category);
            internship.setAvailablePositions(positions);
            internship.setDescription(description);
            internship.setRequiredSkills(skills);
            internship.setPreferredFields(preferredFields);
            internship.setQualifications(qualificationsField.getText().trim());
            internship.setWorkingArrangement(arrangement);
            internship.setDuration(duration);
            internship.setLocation(location);
            internship.setDeadline(deadline);
            internship.setCompensation(getComboValue(compensationCombo));
            internship.setTimeCommitment(getComboValue(timeCommitmentCombo));
            internship.setExperienceLevel(getComboValue(experienceLevelCombo));
            internship.setLanguages(ComboBoxUtils.formatCommaSeparated(languagesField.getText()));
            internship.setInstructions(instructionsField.getText().trim());

            try {
                InternshipStorage.saveInternship(internship);
                if (!context.loadData()) {
                    event.consume();
                }
            } catch (IOException exception) {
                LOGGER.log(Level.SEVERE, "Failed to update internship", exception);
                showFormError("Unable to update the internship. Please try again.");
                event.consume();
            }
        });

        dialog.showAndWait().ifPresent(response -> {
            if (response == saveButtonType && onSaved != null) {
                onSaved.run();
            }
        });
    }

    static void showViewInternship(Internship internship) {
        String deadlineText = internship.getDeadline() == null
                ? "Not specified"
                : TextUtils.formatDate(internship.getDeadline());
        String details =
                "Category: " + internship.getCategory()
                        + "\n\nStatus: " + internship.getStatus()
                        + "\n\nDescription:\n" + internship.getDescription()
                        + "\n\nRequired Skills:\n" + internship.getRequiredSkills()
                        + "\n\nPreferred Fields:\n" + internship.getPreferredFields()
                        + "\n\nQualifications:\n" + internship.getQualifications()
                        + "\n\nLocation: " + internship.getLocation()
                        + "\nDuration: " + internship.getDuration()
                        + "\nWorking Arrangement: " + internship.getWorkingArrangement()
                        + (TextUtils.safe(internship.getCompensation()).isEmpty() ? "" : "\nCompensation: " + internship.getCompensation())
                        + (TextUtils.safe(internship.getTimeCommitment()).isEmpty() ? "" : "\nTime Commitment: " + internship.getTimeCommitment())
                        + (TextUtils.safe(internship.getExperienceLevel()).isEmpty() ? "" : "\nExperience Level: " + internship.getExperienceLevel())
                        + (TextUtils.safe(internship.getLanguages()).isEmpty() ? "" : "\nLanguages: " + internship.getLanguages())
                        + "\nAvailable Positions: " + internship.getAvailablePositions()
                        + "\nApplication Deadline: " + deadlineText
                        + "\n\nApplication Instructions:\n" + internship.getInstructions();

        Alert alert = AlertUtils.createStyledAlert(
                Alert.AlertType.INFORMATION,
                "Internship Details",
                internship.getTitle(),
                details
        );
        alert.getDialogPane().setPrefWidth(550);
        alert.showAndWait();
    }
}
