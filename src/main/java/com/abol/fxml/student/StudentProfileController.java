package com.abol.fxml.student;

import com.abol.common.AlertUtils;
import com.abol.common.AppFonts;
import com.abol.common.ComboBoxUtils;
import com.abol.common.DashboardViews;
import com.abol.common.ProfileOptions;
import com.abol.common.ReviewsPanelHelper;
import com.abol.common.TextUtils;
import com.abol.common.ValidationUtils;
import com.abol.model.Review;
import com.abol.storage.AccountStorage;
import com.abol.storage.ReviewStorage;
import com.abol.storage.StudentProfileStorage;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Control;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;
import org.kordamp.ikonli.javafx.FontIcon;

public final class StudentProfileController {

    private static final Logger LOGGER = Logger.getLogger(StudentProfileController.class.getName());

    private StudentDashboardContext context;
    private StudentDashboardController dashboard;

    private boolean editing = false;

    private TextField fullNameField;
    private TextField headlineField;
    private TextField emailField;
    private TextArea biographyArea;

    private TextField skillsField;
    private TextField languagesField;

    private ComboBox<String> universityComboBox;
    private ComboBox<String> fieldOfStudyComboBox;
    private ComboBox<String> academicYearComboBox;
    private TextField graduationYearField;

    private TextArea experienceArea;

    private DatePicker dateOfBirthPicker;
    private TextField phoneNumberField;
    private TextField addressField;

    private ComboBox<String> availabilityStatusComboBox;
    private TextField hoursPerWeekField;

    private ComboBox<String> preferredLocationComboBox;
    private ComboBox<String> preferredWorkModeComboBox;
    private ComboBox<String> preferredCompensationComboBox;
    private ComboBox<String> preferredTimeCommitmentComboBox;
    private ComboBox<String> experienceLevelComboBox;

    private TextField portfolioUrlField;
    private TextField linkedInUrlField;

    private Label errorLabel;

    StudentProfileController(
            StudentDashboardContext context,
            StudentDashboardController dashboard
    ) {
        this.context = context;
        this.dashboard = dashboard;
    }

    void show() {
        editing = false;
        render();
    }

    private void render() {
        if (context == null || context.currentStudent == null || context.pageContent == null) {
            return;
        }
        context.clearPage();

        Properties profile = loadProfile();

        String fullName = TextUtils.safeOrFallback(
                profile.getProperty("fullName", context.currentStudent.getFirstName() + " " + context.currentStudent.getLastName()),
                "Student"
        );
        String headline = TextUtils.safe(profile.getProperty("headline", ""));
        String university = TextUtils.safeOrFallback(
                profile.getProperty("university", context.currentStudent.getUniversity()),
                ""
        );
        String fieldOfStudy = TextUtils.safeOrFallback(
                profile.getProperty("fieldOfStudy", context.currentStudent.getFieldOfStudy()),
                ""
        );

        Label heading = DashboardViews.heading("My Profile");
        Label subtitle = DashboardViews.bodyText(
                "View and manage the information organizations see about you across the ABOL platform."
        );

        Button editBtn = DashboardViews.primaryButton("Edit Profile");
        FontIcon editIcon = new FontIcon(FontAwesomeSolid.EDIT);
        editIcon.setIconSize(13);
        editBtn.setGraphic(editIcon);
        editBtn.setVisible(!editing);
        editBtn.setManaged(!editing);
        editBtn.setOnAction(event -> {
            editing = true;
            render();
        });

        Button cancelBtn = DashboardViews.createButton("Cancel", "secondary-action-button", 13);
        cancelBtn.setVisible(editing);
        cancelBtn.setManaged(editing);
        cancelBtn.setOnAction(event -> {
            editing = false;
            render();
        });

        Button saveBtn = DashboardViews.primaryButton("Save Changes");
        saveBtn.setVisible(editing);
        saveBtn.setManaged(editing);
        saveBtn.setOnAction(event -> saveProfile(profile));

        HBox actionButtons = new HBox(10, editBtn, cancelBtn, saveBtn);
        actionButtons.setAlignment(Pos.CENTER_RIGHT);

        HBox headerRow = new HBox(
                16,
                new VBox(4, heading, subtitle),
                DashboardViews.createSpacer(),
                actionButtons
        );
        headerRow.setAlignment(Pos.CENTER_LEFT);

        Label avatar = new Label(TextUtils.extractInitials(fullName, "ST"));
        avatar.setFont(AppFonts.poppinsBold(18));
        avatar.getStyleClass().add("profile-summary-avatar");

        Label bannerName = new Label(fullName);
        bannerName.setFont(AppFonts.modalHeading());
        bannerName.getStyleClass().add("directory-name");

        String bannerSub = headline.isEmpty() ? university : headline;
        Label bannerDesc = new Label(bannerSub.isEmpty() ? context.currentStudent.getEmail() : bannerSub);
        bannerDesc.setFont(AppFonts.description());
        bannerDesc.getStyleClass().add("body-text");
        bannerDesc.setWrapText(true);

        VBox bannerText = new VBox(3, bannerName, bannerDesc);
        HBox.setHgrow(bannerText, Priority.ALWAYS);

        HBox banner = new HBox(16, avatar, bannerText);
        banner.setAlignment(Pos.CENTER_LEFT);
        banner.getStyleClass().add("profile-summary-banner");

        errorLabel = new Label();
        errorLabel.setFont(AppFonts.metaStrong());
        errorLabel.getStyleClass().add("error-message");
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);
        errorLabel.setWrapText(true);

        fullNameField = createField(fullName, "Enter your full name", true);
        headlineField = createField(headline, "Enter your professional headline", true);
        emailField = createField(context.currentStudent.getEmail(), "Email", false);
        biographyArea = createArea(profile.getProperty("biography", ""), "Tell organizations about yourself...");

        skillsField = createField(profile.getProperty("skills", ""), "Example: Java, Python, JavaFX, Communication", true);
        languagesField = createField(profile.getProperty("languages", ""), "Example: English, Amharic, Afaan Oromo", true);

        universityComboBox = new ComboBox<>();
        ProfileOptions.configureSearchableCombo(
                universityComboBox,
                ProfileOptions.UNIVERSITIES,
                "Select or enter your university",
                university
        );
        universityComboBox.setMaxWidth(Double.MAX_VALUE);
        universityComboBox.setDisable(!editing);
        universityComboBox.getStyleClass().add("common-combo");

        fieldOfStudyComboBox = new ComboBox<>();
        ProfileOptions.configureSearchableCombo(
                fieldOfStudyComboBox,
                ProfileOptions.FIELDS_OF_STUDY,
                "Select or enter your field of study",
                fieldOfStudy
        );
        fieldOfStudyComboBox.setMaxWidth(Double.MAX_VALUE);
        fieldOfStudyComboBox.setDisable(!editing);
        fieldOfStudyComboBox.getStyleClass().add("common-combo");

        academicYearComboBox = new ComboBox<>();
        ProfileOptions.configureFixedCombo(
                academicYearComboBox,
                ProfileOptions.ACADEMIC_YEARS,
                "Select your academic year",
                profile.getProperty("academicYear", "")
        );
        academicYearComboBox.setMaxWidth(Double.MAX_VALUE);
        academicYearComboBox.setDisable(!editing);
        academicYearComboBox.getStyleClass().add("common-combo");

        graduationYearField = createField(profile.getProperty("graduationYear", ""), "Example: 2028", true);
        ValidationUtils.applyDigitsOnlyFilter(graduationYearField);

        experienceArea = createArea(profile.getProperty("experience", ""), "Describe your previous experience, projects, or achievements...");

        dateOfBirthPicker = new DatePicker();
        String savedDate = profile.getProperty("dateOfBirth", "");
        if (!savedDate.isBlank()) {
            try {
                dateOfBirthPicker.setValue(LocalDate.parse(savedDate));
            } catch (DateTimeParseException exception) {
                LOGGER.log(Level.FINE, "Invalid saved date of birth: " + savedDate, exception);
                dateOfBirthPicker.setValue(null);
            }
        }
        dateOfBirthPicker.setPromptText("Select date of birth");
        dateOfBirthPicker.setMaxWidth(Double.MAX_VALUE);
        dateOfBirthPicker.setDisable(!editing);
        dateOfBirthPicker.getStyleClass().add("profile-date-picker");
        if (dateOfBirthPicker.getEditor() != null) {
            dateOfBirthPicker.getEditor().setFont(AppFonts.inputText());
        }

        phoneNumberField = createField(profile.getProperty("phoneNumber", ""), "Enter your phone number", true);
        addressField = createField(profile.getProperty("address", ""), "Enter your address", true);

        availabilityStatusComboBox = new ComboBox<>();
        ProfileOptions.configureFixedCombo(
                availabilityStatusComboBox,
                ProfileOptions.AVAILABILITY_STATUSES,
                "Select your availability",
                profile.getProperty("availabilityStatus", "")
        );
        availabilityStatusComboBox.setMaxWidth(Double.MAX_VALUE);
        availabilityStatusComboBox.setDisable(!editing);
        availabilityStatusComboBox.getStyleClass().add("common-combo");

        hoursPerWeekField = createField(profile.getProperty("hoursPerWeek", ""), "Example: 20", true);
        ValidationUtils.applyDigitsOnlyFilter(hoursPerWeekField);

        preferredLocationComboBox = new ComboBox<>();
        ProfileOptions.configureSearchableCombo(
                preferredLocationComboBox,
                ProfileOptions.CITIES,
                "Select or enter preferred city",
                profile.getProperty("preferredLocation", "")
        );
        preferredLocationComboBox.setMaxWidth(Double.MAX_VALUE);
        preferredLocationComboBox.setDisable(!editing);
        preferredLocationComboBox.getStyleClass().add("common-combo");

        preferredWorkModeComboBox = new ComboBox<>();
        ProfileOptions.configureFixedCombo(
                preferredWorkModeComboBox,
                ProfileOptions.WORK_MODES,
                "Select preferred work mode",
                profile.getProperty("preferredWorkMode", "")
        );
        preferredWorkModeComboBox.setMaxWidth(Double.MAX_VALUE);
        preferredWorkModeComboBox.setDisable(!editing);
        preferredWorkModeComboBox.getStyleClass().add("common-combo");

        preferredCompensationComboBox = new ComboBox<>();
        ProfileOptions.configureFixedCombo(
                preferredCompensationComboBox,
                ProfileOptions.COMPENSATION_TYPES,
                "Select preferred compensation",
                profile.getProperty("preferredCompensation", "")
        );
        preferredCompensationComboBox.setMaxWidth(Double.MAX_VALUE);
        preferredCompensationComboBox.setDisable(!editing);
        preferredCompensationComboBox.getStyleClass().add("common-combo");

        preferredTimeCommitmentComboBox = new ComboBox<>();
        ProfileOptions.configureFixedCombo(
                preferredTimeCommitmentComboBox,
                ProfileOptions.TIME_COMMITMENTS,
                "Select time commitment",
                profile.getProperty("preferredTimeCommitment", "")
        );
        preferredTimeCommitmentComboBox.setMaxWidth(Double.MAX_VALUE);
        preferredTimeCommitmentComboBox.setDisable(!editing);
        preferredTimeCommitmentComboBox.getStyleClass().add("common-combo");

        experienceLevelComboBox = new ComboBox<>();
        ProfileOptions.configureFixedCombo(
                experienceLevelComboBox,
                ProfileOptions.EXPERIENCE_LEVELS,
                "Select your experience level",
                profile.getProperty("experienceLevel", "")
        );
        experienceLevelComboBox.setMaxWidth(Double.MAX_VALUE);
        experienceLevelComboBox.setDisable(!editing);
        experienceLevelComboBox.getStyleClass().add("common-combo");

        portfolioUrlField = createField(profile.getProperty("portfolioUrl", ""), "https://yourportfolio.com", true);
        linkedInUrlField = createField(profile.getProperty("linkedInUrl", ""), "https://linkedin.com/in/...", true);

        VBox profileDetailsSection = buildSection(
                "Profile Details",
                "Core identity and professional description visible to organizations.",
                twoColGrid(
                        labeled("Full Name *", fullNameField),
                        labeled("Professional Headline *", headlineField),
                        labeled("Email Address", emailField)
                ),
                labeled("Biography", biographyArea)
        );

        VBox skillsSection = buildSection(
                "Skills And Languages",
                "Highlight your technical capabilities and spoken languages.",
                twoColGrid(
                        labeled("Skills", skillsField),
                        labeled("Languages", languagesField)
                )
        );

        VBox educationSection = buildSection(
                "Education And Background",
                "Your academic institution, field of study, and graduation timeline.",
                twoColGrid(
                        labeled("University *", universityComboBox),
                        labeled("Field Of Study *", fieldOfStudyComboBox),
                        labeled("Academic Year *", academicYearComboBox),
                        labeled("Expected Graduation Year", graduationYearField)
                )
        );

        VBox experienceSection = buildSection(
                "Experience And Projects",
                "Showcase past internships, personal projects, and key achievements.",
                labeled("Experience, Projects And Achievements", experienceArea)
        );

        VBox personalSection = buildSection(
                "Private Information",
                "Contact details and personal background kept secure.",
                twoColGrid(
                        labeled("Date Of Birth", dateOfBirthPicker),
                        labeled("Phone Number", phoneNumberField),
                        labeled("Address", addressField)
                )
        );

        VBox availabilitySection = buildSection(
                "Availability",
                "Let organizations know when and how much you can contribute.",
                twoColGrid(
                        labeled("Availability Status", availabilityStatusComboBox),
                        labeled("Hours Per Week", hoursPerWeekField)
                )
        );

        VBox preferencesSection = buildSection(
                "Internship Preferences",
                "Help match you with internships that fit your location, schedule, and goals.",
                twoColGrid(
                        labeled("Preferred Location", preferredLocationComboBox),
                        labeled("Preferred Work Arrangement", preferredWorkModeComboBox),
                        labeled("Preferred Compensation", preferredCompensationComboBox),
                        labeled("Preferred Time Commitment", preferredTimeCommitmentComboBox),
                        labeled("Experience Level", experienceLevelComboBox)
                )
        );

        VBox portfolioSection = buildSection(
                "Portfolio And Social Links",
                "Provide external links to your portfolio, GitHub, or LinkedIn profile.",
                twoColGrid(
                        labeled("Portfolio URL", portfolioUrlField),
                        labeled("LinkedIn URL", linkedInUrlField)
                )
        );

        context.pageContent.getChildren().addAll(
                headerRow,
                banner,
                errorLabel,
                profileDetailsSection,
                skillsSection,
                educationSection,
                experienceSection,
                personalSection,
                availabilitySection,
                preferencesSection,
                portfolioSection
        );
        try {
            String studentEmail = context != null && context.currentStudent != null
                    ? TextUtils.safe(context.currentStudent.getEmail())
                    : "";
            if (!studentEmail.isEmpty()) {
                List<Review> reviews = ReviewStorage.loadReviewsAboutStudent(studentEmail);
                context.pageContent.getChildren().add(
                        ReviewsPanelHelper.createReviewSliderSection(
                                reviews,
                                true,
                                "Reviews & Ratings"
                        )
                );
            }
        } catch (IOException exception) {
            LOGGER.log(Level.WARNING, "Failed to load student reviews", exception);
        }
        context.scrollToTop();
    }

    private TextField createField(String value, String prompt, boolean editableInMode) {
        TextField field = new TextField(TextUtils.safe(value));
        field.setPromptText(prompt);
        field.setFont(AppFonts.inputText());
        field.setEditable(editing && editableInMode);
        field.getStyleClass().add("common-input");
        if (!editing || !editableInMode) {
            field.getStyleClass().add("profile-readonly-field");
        }
        return field;
    }

    private TextArea createArea(String value, String prompt) {
        TextArea area = new TextArea(TextUtils.safe(value));
        area.setPromptText(prompt);
        area.setWrapText(true);
        area.setPrefRowCount(4);
        area.setFont(AppFonts.inputText());
        area.setEditable(editing);
        area.getStyleClass().add("common-text-area");
        if (!editing) {
            area.getStyleClass().add("profile-readonly-field");
        }
        return area;
    }

    private VBox buildSection(String title, String description, Node... children) {
        VBox section = new VBox(14);
        section.getStyleClass().addAll("content-card", "profile-section-card");
        VBox headingBox = new VBox(
                2,
                DashboardViews.sectionHeading(title),
                DashboardViews.bodyText(description)
        );
        section.getChildren().add(headingBox);
        section.getChildren().addAll(children);
        return section;
    }

    private GridPane twoColGrid(VBox... items) {
        GridPane grid = new GridPane();
        grid.setHgap(16);
        grid.setVgap(12);
        DashboardViews.addEqualColumns(grid, 2);
        for (int i = 0; i < items.length; i++) {
            grid.add(items[i], i % 2, i / 2);
        }
        return grid;
    }

    private VBox labeled(String text, Control control) {
        Label label = new Label(text);
        label.setFont(AppFonts.fieldLabel());
        label.getStyleClass().add("common-label");
        control.setMaxWidth(Double.MAX_VALUE);
        return new VBox(5, label, control);
    }

    private void saveProfile(Properties existing) {
        String fullName = fullNameField.getText().trim();
        if (fullName.isEmpty()) {
            showError("Please enter your full name.");
            return;
        }
        if (!ValidationUtils.isValidName(fullName)) {
            showError("Please enter a valid full name.");
            return;
        }
        if (headlineField.getText().trim().isEmpty()) {
            showError("Please enter your professional headline.");
            return;
        }

        String university = ComboBoxUtils.getText(universityComboBox);
        if (university.isEmpty()) {
            showError("Please select or enter your university.");
            return;
        }
        if (university.length() < 2 || university.length() > 150) {
            showError("University name must be between 2 and 150 characters.");
            return;
        }

        String fieldOfStudy = ComboBoxUtils.getText(fieldOfStudyComboBox);
        if (fieldOfStudy.isEmpty()) {
            showError("Please select or enter your field of study.");
            return;
        }
        if (fieldOfStudy.length() < 2 || fieldOfStudy.length() > 100) {
            showError("Field of study must be between 2 and 100 characters.");
            return;
        }

        String academicYear = ComboBoxUtils.getText(academicYearComboBox);
        if (academicYear.isEmpty()) {
            showError("Please select your academic year.");
            return;
        }

        String yearError = ValidationUtils.validateOptionalYear(graduationYearField.getText(), "graduation year");
        if (yearError != null) {
            showError(yearError);
            return;
        }

        LocalDate dateOfBirth = dateOfBirthPicker.getValue();
        if (dateOfBirth != null && dateOfBirth.isAfter(LocalDate.now())) {
            showError("Date of birth cannot be in the future.");
            return;
        }

        String phoneError = ValidationUtils.validateOptionalPhone(phoneNumberField.getText());
        if (phoneError != null) {
            showError(phoneError);
            return;
        }

        String hoursError = ValidationUtils.validateHoursPerWeek(hoursPerWeekField.getText());
        if (hoursError != null) {
            showError(hoursError);
            return;
        }

        String portfolioError = ValidationUtils.validateOptionalWebsite(portfolioUrlField.getText(), "portfolio URL");
        if (portfolioError != null) {
            showError(portfolioError);
            return;
        }

        String linkedInError = ValidationUtils.validateOptionalWebsite(linkedInUrlField.getText(), "LinkedIn URL");
        if (linkedInError != null) {
            showError(linkedInError);
            return;
        }

        Map<String, String> updatedProfile = new LinkedHashMap<>();
        for (String key : existing.stringPropertyNames()) {
            updatedProfile.put(key, existing.getProperty(key));
        }

        updatedProfile.put("fullName", fullName);
        updatedProfile.put("headline", headlineField.getText().trim());
        updatedProfile.put("biography", biographyArea.getText().trim());
        updatedProfile.put("skills", ComboBoxUtils.formatCommaSeparated(skillsField.getText()));
        updatedProfile.put("languages", ComboBoxUtils.formatCommaSeparated(languagesField.getText()));
        updatedProfile.put("university", university);
        updatedProfile.put("fieldOfStudy", fieldOfStudy);
        updatedProfile.put("academicYear", academicYear);
        updatedProfile.put("graduationYear", graduationYearField.getText().trim());
        updatedProfile.put("experience", experienceArea.getText().trim());
        updatedProfile.put("dateOfBirth", dateOfBirth == null ? "" : dateOfBirth.toString());
        updatedProfile.put("phoneNumber", phoneNumberField.getText().trim());
        updatedProfile.put("address", addressField.getText().trim());
        updatedProfile.put("availabilityStatus", ComboBoxUtils.getText(availabilityStatusComboBox));
        updatedProfile.put("hoursPerWeek", hoursPerWeekField.getText().trim());
        updatedProfile.put("preferredLocation", ComboBoxUtils.getText(preferredLocationComboBox));
        updatedProfile.put("preferredWorkMode", ComboBoxUtils.getText(preferredWorkModeComboBox));
        updatedProfile.put("preferredCompensation", ComboBoxUtils.getText(preferredCompensationComboBox));
        updatedProfile.put("preferredTimeCommitment", ComboBoxUtils.getText(preferredTimeCommitmentComboBox));
        updatedProfile.put("experienceLevel", ComboBoxUtils.getText(experienceLevelComboBox));
        updatedProfile.put("portfolioUrl", portfolioUrlField.getText().trim());
        updatedProfile.put("linkedInUrl", linkedInUrlField.getText().trim());

        try {
            StudentProfileStorage.saveProfile(context.currentStudent.getEmail(), updatedProfile);
            String trimmedName = fullName.trim();
            int spaceIndex = trimmedName.indexOf(' ');
            String firstName = spaceIndex < 0 ? trimmedName : trimmedName.substring(0, spaceIndex).trim();
            String lastName = spaceIndex < 0 ? "" : trimmedName.substring(spaceIndex + 1).trim();
            AccountStorage.updateStudentAccount(
                    context.currentStudent.getEmail(),
                    firstName,
                    lastName,
                    university,
                    fieldOfStudy
            );
            context.currentStudent.setFirstName(firstName);
            context.currentStudent.setLastName(lastName);
            context.currentStudent.setUniversity(university);
            context.currentStudent.setFieldOfStudy(fieldOfStudy);
            context.loadStudentProfile();
            if (dashboard != null) {
                dashboard.updateHeader();
            }
            editing = false;
            render();
            AlertUtils.showMessage(
                    Alert.AlertType.INFORMATION,
                    "Profile Updated",
                    "Your student profile has been saved successfully."
            );
        } catch (IOException exception) {
            LOGGER.log(Level.SEVERE, "Failed to save student profile", exception);
            showError("Your profile could not be saved. Please try again.");
        }
    }

    private void showError(String message) {
        if (errorLabel != null) {
            errorLabel.setText(message);
            errorLabel.setVisible(true);
            errorLabel.setManaged(true);
        }
    }

    private Properties loadProfile() {
        try {
            return StudentProfileStorage.loadProfile(context.currentStudent.getEmail());
        } catch (IOException exception) {
            return new Properties();
        }
    }
}
