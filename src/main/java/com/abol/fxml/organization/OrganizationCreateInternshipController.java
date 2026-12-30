package com.abol.fxml.organization;

import com.abol.common.AlertUtils;
import com.abol.common.AppFonts;
import com.abol.common.ComboBoxUtils;
import com.abol.common.ProfileOptions;
import com.abol.common.ValidationUtils;
import com.abol.model.Internship;
import com.abol.storage.InternshipStorage;

import java.io.IOException;
import java.time.LocalDate;

import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import static com.abol.fxml.organization.OrganizationViews.*;
import static com.abol.fxml.organization.OrganizationInternshipForm.*;

// Create Internship page and publishing.
public final class OrganizationCreateInternshipController {

    private  OrganizationDashboardContext context;
    private  OrganizationDashboardController dashboard;

    /**
     * Public no-arg constructor for Scene Builder and FXMLLoader.
     */
    public OrganizationCreateInternshipController() {
    }

    OrganizationCreateInternshipController(
            OrganizationDashboardContext context,
            OrganizationDashboardController dashboard
    ) {
        this.context = context;
        this.dashboard = dashboard;
    }


    // ========================================
    // CREATE INTERNSHIP PAGE
    // ========================================

    void show() {

        context.pageContent.getChildren().clear();

        Label heading = createLabel(
                "Create Internship",
                "page-heading",
                26,
                true
        );

        Label description = createLabel(
                "Post a new opportunity for students.",
                "body-text",
                13,
                false
        );

        VBox headingSection = new VBox(6);

        headingSection.getChildren().addAll(
                heading,
                description
        );

        // Basic Information

        VBox basicSection = createInternshipFormSection(
                "Basic Information"
        );

        GridPane basicGrid = createInternshipFormGrid();

        TextField titleField = createInternshipTextField(
                "Enter internship title"
        );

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

        TextField positionsField = createInternshipTextField(
                "Enter number of positions"
        );

        ValidationUtils.applyDigitsOnlyFilter(positionsField);

        TextArea descriptionField = createInternshipTextArea(
                "Describe the internship opportunity..."
        );

        addInternshipFormField(
                basicGrid,
                "Internship Title *",
                titleField,
                0,
                0
        );

        addInternshipFormField(
                basicGrid,
                "Category *",
                categoryCombo,
                1,
                0
        );

        addInternshipFormField(
                basicGrid,
                "Available Positions *",
                positionsField,
                0,
                1
        );

        addInternshipFormField(
                basicGrid,
                "Description *",
                descriptionField,
                0,
                2,
                2
        );

        basicSection.getChildren().add(basicGrid);

        // Requirements

        VBox requirementsSection = createInternshipFormSection(
                "Requirements"
        );

        GridPane requirementsGrid = createInternshipFormGrid();

        TextArea skillsField = createInternshipTextArea(
                "Example: Java, Python, SQL"
        );

        TextArea preferredFieldsField = createInternshipTextArea(
                "Example: Software Engineering, Computer Science"
        );

        TextArea qualificationsField = createInternshipTextArea(
                "Enter any additional qualifications..."
        );

        addInternshipFormField(
                requirementsGrid,
                "Required Skills *",
                skillsField,
                0,
                0
        );

        addInternshipFormField(
                requirementsGrid,
                "Preferred Fields of Study *",
                preferredFieldsField,
                1,
                0
        );

        addInternshipFormField(
                requirementsGrid,
                "Additional Qualifications",
                qualificationsField,
                0,
                1,
                2
        );

        requirementsSection.getChildren().add(requirementsGrid);

        // Internship Details

        VBox detailsSection = createInternshipFormSection(
                "Internship Details"
        );

        GridPane detailsGrid = createInternshipFormGrid();

        ComboBox<String> arrangementCombo = createInternshipCombo(
                "Select working arrangement",
                "On-site",
                "Remote",
                "Hybrid"
        );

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

        DatePicker deadlinePicker = new DatePicker();

        deadlinePicker.getStyleClass().add("date-picker");
        deadlinePicker.setMaxWidth(Double.MAX_VALUE);
        deadlinePicker.setEditable(true);
        if (deadlinePicker.getEditor() != null) {
            deadlinePicker.getEditor().setFont(AppFonts.inputText());
        }

        ComboBox<String> compensationCombo = createInternshipCombo(
                "Select compensation",
                ProfileOptions.COMPENSATION_TYPES.toArray(new String[0])
        );

        ComboBox<String> timeCommitmentCombo = createInternshipCombo(
                "Select time commitment",
                ProfileOptions.TIME_COMMITMENTS.toArray(new String[0])
        );

        ComboBox<String> experienceLevelCombo = createInternshipCombo(
                "Select experience level",
                ProfileOptions.EXPERIENCE_LEVELS.toArray(new String[0])
        );

        TextField languagesField = createInternshipTextField(
                "Example: English, Amharic"
        );

        TextArea instructionsField = createInternshipTextArea(
                "Enter application instructions..."
        );

        addInternshipFormField(
                detailsGrid,
                "Working Arrangement *",
                arrangementCombo,
                0,
                0
        );

        addInternshipFormField(
                detailsGrid,
                "Duration *",
                durationCombo,
                1,
                0
        );

        addInternshipFormField(
                detailsGrid,
                "Location *",
                locationCombo,
                0,
                1
        );

        addInternshipFormField(
                detailsGrid,
                "Application Deadline *",
                deadlinePicker,
                1,
                1
        );

        addInternshipFormField(
                detailsGrid,
                "Compensation *",
                compensationCombo,
                0,
                2
        );

        addInternshipFormField(
                detailsGrid,
                "Time Commitment *",
                timeCommitmentCombo,
                1,
                2
        );

        addInternshipFormField(
                detailsGrid,
                "Experience Level *",
                experienceLevelCombo,
                0,
                3
        );

        addInternshipFormField(
                detailsGrid,
                "Languages",
                languagesField,
                1,
                3
        );

        addInternshipFormField(
                detailsGrid,
                "Application Instructions",
                instructionsField,
                0,
                4,
                2
        );

        detailsSection.getChildren().add(detailsGrid);

        // Publish Button

        Button publishButton = createButton(
                "Publish Internship",
                "primary-button",
                13
        );

        publishButton.setOnAction(event -> {

            publishInternship(
                    titleField,
                    categoryCombo,
                    positionsField,
                    descriptionField,
                    skillsField,
                    preferredFieldsField,
                    qualificationsField,
                    arrangementCombo,
                    durationCombo,
                    locationCombo,
                    deadlinePicker,
                    compensationCombo,
                    timeCommitmentCombo,
                    experienceLevelCombo,
                    languagesField,
                    instructionsField
            );
        });

        HBox buttonContainer = new HBox(publishButton);

        buttonContainer.setAlignment(Pos.CENTER_RIGHT);

        context.pageContent.getChildren().addAll(
                headingSection,
                basicSection,
                requirementsSection,
                detailsSection,
                buttonContainer
        );

        context.scrollToTop();
    }


    // ========================================
    // PUBLISH INTERNSHIP
    // ========================================

    private void publishInternship(
            TextField titleField,
            ComboBox<String> categoryCombo,
            TextField positionsField,
            TextArea descriptionField,
            TextArea skillsField,
            TextArea preferredFieldsField,
            TextArea qualificationsField,
            ComboBox<String> arrangementCombo,
            ComboBox<String> durationCombo,
            ComboBox<String> locationCombo,
            DatePicker deadlinePicker,
            ComboBox<String> compensationCombo,
            ComboBox<String> timeCommitmentCombo,
            ComboBox<String> experienceLevelCombo,
            TextField languagesField,
            TextArea instructionsField
    ) {

        String title = titleField.getText().trim();

        if (title.isEmpty()) {
            showFormError("Please enter an internship title.");
            titleField.requestFocus();
            return;
        }

        String category = getComboValue(categoryCombo);

        if (category.isEmpty()) {
            showFormError("Please enter an internship category.");
            categoryCombo.requestFocus();
            return;
        }

        String positionsText = positionsField.getText().trim();

        if (positionsText.isEmpty()) {
            showFormError(
                    "Please enter the number of available positions."
            );
            positionsField.requestFocus();
            return;
        }

        int availablePositions;

        try {

            availablePositions = Integer.parseInt(positionsText);

            if (availablePositions <= 0) {
                showFormError(
                        "Available positions must be greater than zero."
                );
                positionsField.requestFocus();
                return;
            }

        } catch (NumberFormatException exception) {

            showFormError("Please enter a valid number of positions.");
            positionsField.requestFocus();
            return;
        }

        String description = descriptionField.getText().trim();

        if (description.isEmpty()) {
            showFormError("Please enter an internship description.");
            descriptionField.requestFocus();
            return;
        }

        String requiredSkills = normalizeCommaSeparated(
                skillsField.getText()
        );

        if (requiredSkills == null) {
            showFormError(
                    "Enter at least one required skill, separated "
                    + "by commas. Do not leave empty items."
            );
            skillsField.requestFocus();
            return;
        }

        String preferredFields = normalizeCommaSeparated(
                preferredFieldsField.getText()
        );

        if (preferredFields == null) {
            showFormError(
                    "Enter at least one preferred field of study, "
                    + "separated by commas. Do not leave empty items."
            );
            preferredFieldsField.requestFocus();
            return;
        }

        String arrangement = getComboValue(arrangementCombo);

        if (arrangement.isEmpty()) {
            showFormError("Please select a working arrangement.");
            arrangementCombo.requestFocus();
            return;
        }

        String duration = getComboValue(durationCombo);

        if (duration.isEmpty()) {
            showFormError("Please enter the internship duration.");
            durationCombo.requestFocus();
            return;
        }

        String location = getComboValue(locationCombo);

        if (location.isEmpty()) {
            showFormError("Please enter the internship location.");
            locationCombo.requestFocus();
            return;
        }

        LocalDate deadline = deadlinePicker.getValue();

        if (deadline == null) {
            showFormError("Please select an application deadline.");
            return;
        }

        if (!deadline.isAfter(LocalDate.now())) {
            showFormError(
                    "The application deadline must be a future date."
            );
            return;
        }

        String compensation = getComboValue(compensationCombo);

        if (compensation.isEmpty()) {
            showFormError("Please select a compensation type.");
            compensationCombo.requestFocus();
            return;
        }

        String timeCommitment = getComboValue(timeCommitmentCombo);

        if (timeCommitment.isEmpty()) {
            showFormError("Please select a time commitment.");
            timeCommitmentCombo.requestFocus();
            return;
        }

        String experienceLevel = getComboValue(experienceLevelCombo);

        if (experienceLevel.isEmpty()) {
            showFormError("Please select an experience level.");
            experienceLevelCombo.requestFocus();
            return;
        }

        String languages = ComboBoxUtils.formatCommaSeparated(languagesField.getText());

        String qualifications =
                qualificationsField.getText().trim();

        String instructions =
                instructionsField.getText().trim();

        try {

            Internship internship = new Internship(
                    InternshipStorage.generateInternshipId(),
                    title,
                    context.organization.getEmail(),
                    context.organization.getOrganizationName(),
                    description,
                    requiredSkills,
                    preferredFields,
                    qualifications,
                    category,
                    location,
                    duration,
                    arrangement,
                    deadline,
                    availablePositions,
                    instructions,
                    LocalDate.now(),
                    "ACTIVE",
                    compensation,
                    timeCommitment,
                    experienceLevel,
                    languages
            );

            InternshipStorage.saveInternship(internship);

            if (!context.loadData()) {
                return;
            }

            dashboard.showManageInternships();

            AlertUtils.showInfo(
                    "Internship Published",
                    "Internship Published Successfully",
                    "Your internship is now active and available "
                            + "for students to discover."
            );

        } catch (IOException exception) {

            exception.printStackTrace();

            showFormError(
                    "Unable to publish the internship. "
                    + "Please try again."
            );
        }
    }
}

