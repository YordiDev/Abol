package com.abol.fxml.organization;

import com.abol.common.AlertUtils;
import com.abol.common.AppFonts;
import com.abol.common.ComboBoxUtils;
import com.abol.common.DashboardViews;
import com.abol.common.ProfileOptions;
import com.abol.common.ReviewsPanelHelper;
import com.abol.common.TextUtils;
import com.abol.common.ValidationUtils;
import com.abol.model.Internship;
import com.abol.model.Review;
import com.abol.storage.AccountStorage;
import com.abol.storage.InternshipStorage;
import com.abol.storage.OrganizationProfileStorage;
import com.abol.storage.ReviewStorage;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Control;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;
import org.kordamp.ikonli.javafx.FontIcon;

public final class OrganizationProfileController {

    private static final Logger LOGGER = Logger.getLogger(OrganizationProfileController.class.getName());

    private OrganizationDashboardContext context;
    private OrganizationDashboardController dashboard;

    private boolean editing = false;

    private TextField orgNameField;
    private TextField headlineField;
    private TextField emailField;
    private ComboBox<String> industryCombo;
    private ComboBox<String> sizeCombo;
    private TextArea descriptionArea;

    private TextField contactFirstField;
    private TextField contactLastField;
    private TextField phoneField;
    private TextField addressField;
    private TextField websiteField;
    private TextField linkedInField;
    private TextField otherOnlineField;

    private TextField areasField;
    private TextField preferredFieldsField;
    private TextField requiredSkillsField;
    private TextField academicLevelsField;
    private ComboBox<String> workModeCombo;
    private ComboBox<String> compensationCombo;
    private ComboBox<String> durationCombo;
    private TextField workingHoursField;
    private TextField positionsField;
    private TextField benefitsField;
    private TextField languagesField;

    private Label errorLabel;

    OrganizationProfileController(
            OrganizationDashboardContext context,
            OrganizationDashboardController dashboard
    ) {
        this.context = context;
        this.dashboard = dashboard;
    }

    void show() {
        editing = false;
        render();
    }

    private void render() {
        if (context == null || context.organization == null || context.pageContent == null) {
            return;
        }
        context.clearPage();

        Properties profile = loadProfile();

        String orgName = TextUtils.safeOrFallback(
                profile.getProperty("organizationName", context.organization.getOrganizationName()),
                "Organization"
        );
        String headline = TextUtils.safe(profile.getProperty("headline", ""));
        String industry = TextUtils.safe(profile.getProperty("industry", ""));

        Label heading = DashboardViews.heading("Organization Profile");
        Label subtitle = DashboardViews.bodyText(
                "Manage how your organization appears to students across the ABOL platform."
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

        Label avatar = new Label(TextUtils.extractInitials(orgName, "OR"));
        avatar.setFont(AppFonts.poppinsBold(18));
        avatar.getStyleClass().add("profile-summary-avatar");

        Label bannerName = new Label(orgName);
        bannerName.setFont(AppFonts.modalHeading());
        bannerName.getStyleClass().add("directory-name");

        String bannerSub = headline.isEmpty() ? industry : headline;
        Label bannerDesc = new Label(bannerSub.isEmpty() ? context.organization.getEmail() : bannerSub);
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

        orgNameField = createField(orgName, "Enter your organization name", true);
        headlineField = createField(headline, "Short tagline or mission", true);
        emailField = createField(context.organization.getEmail(), "Email", false);

        industryCombo = new ComboBox<>();
        ProfileOptions.configureSearchableCombo(
                industryCombo,
                ProfileOptions.INDUSTRIES,
                "Select or enter your industry",
                industry
        );
        industryCombo.setMaxWidth(Double.MAX_VALUE);
        industryCombo.setDisable(!editing);
        industryCombo.getStyleClass().add("common-combo");

        sizeCombo = createFixedCombo(
                ProfileOptions.ORGANIZATION_SIZES,
                "Select organization size",
                profile.getProperty("organizationSize", "")
        );
        descriptionArea = createArea(
                profile.getProperty("description", ""),
                "Describe your organization, culture, and internship programs..."
        );

        contactFirstField = createField(
                profile.getProperty("firstName", context.organization.getFirstName()),
                "First name",
                true
        );
        contactLastField = createField(
                profile.getProperty("lastName", context.organization.getLastName()),
                "Last name",
                true
        );
        phoneField = createField(
                profile.getProperty("phone", context.organization.getPhone()),
                "Phone number",
                true
        );
        addressField = createField(profile.getProperty("address", ""), "City, area, or office address", true);
        websiteField = createField(
                profile.getProperty("website", context.organization.getWebsite()),
                "https://example.com",
                true
        );
        linkedInField = createField(profile.getProperty("linkedIn", ""), "https://linkedin.com/company/...", true);
        otherOnlineField = createField(profile.getProperty("otherOnline", ""), "Another social media or online link", true);

        areasField = createField(profile.getProperty("internshipAreas", ""), "e.g., Web Development, Data", true);
        preferredFieldsField = createField(profile.getProperty("preferredFields", ""), "e.g., Computer Science", true);
        requiredSkillsField = createField(profile.getProperty("requiredSkills", ""), "e.g., Java, Python, Git", true);
        academicLevelsField = createField(profile.getProperty("academicLevels", ""), "e.g., 2nd Year, 3rd Year", true);

        workModeCombo = createFixedCombo(
                ProfileOptions.WORK_MODES,
                "Select work mode",
                profile.getProperty("workMode", "")
        );
        compensationCombo = createFixedCombo(
                ProfileOptions.COMPENSATION_TYPES,
                "Select compensation type",
                profile.getProperty("compensation", "")
        );
        durationCombo = createFixedCombo(
                ProfileOptions.INTERNSHIP_DURATIONS,
                "Select internship duration",
                profile.getProperty("duration", "")
        );

        workingHoursField = createField(profile.getProperty("workingHours", ""), "e.g., 25 Hours Per Week", true);
        positionsField = createField(profile.getProperty("positions", ""), "e.g., 3", true);
        ValidationUtils.applyDigitsOnlyFilter(positionsField);
        benefitsField = createField(profile.getProperty("benefits", ""), "e.g., Mentorship, Certificate", true);
        languagesField = createField(profile.getProperty("languages", ""), "e.g., Amharic, English", true);

        VBox aboutSection = buildSection(
                "About Organization",
                "Core identity and description shown on your internship listings.",
                twoColGrid(
                        labeled("Organization Name *", orgNameField),
                        labeled("Industry *", industryCombo),
                        labeled("Headline *", headlineField),
                        labeled("Organization Size", sizeCombo),
                        labeled("Account Email", emailField)
                ),
                labeled("Description *", descriptionArea)
        );

        VBox contactSection = buildSection(
                "Contact & Online Presence",
                "How applicants and administrators can reach your team.",
                twoColGrid(
                        labeled("Representative First Name *", contactFirstField),
                        labeled("Representative Last Name *", contactLastField),
                        labeled("Phone Number", phoneField),
                        labeled("Office Address", addressField),
                        labeled("Website", websiteField),
                        labeled("LinkedIn URL", linkedInField),
                        labeled("Other Online Link", otherOnlineField)
                )
        );

        VBox internshipSection = buildSection(
                "Internship Program Preferences",
                "Default preferences used when matching students to your organization.",
                twoColGrid(
                        labeled("Internship Areas", areasField),
                        labeled("Preferred Fields of Study", preferredFieldsField),
                        labeled("Common Required Skills", requiredSkillsField),
                        labeled("Academic Levels", academicLevelsField),
                        labeled("Work Mode", workModeCombo),
                        labeled("Compensation", compensationCombo),
                        labeled("Typical Duration", durationCombo),
                        labeled("Working Hours", workingHoursField),
                        labeled("Typical Positions", positionsField),
                        labeled("Benefits", benefitsField),
                        labeled("Languages", languagesField)
                )
        );

        context.pageContent.getChildren().addAll(
                headerRow,
                banner,
                errorLabel,
                aboutSection,
                contactSection,
                internshipSection
        );
        try {
            String orgEmail = context != null && context.organization != null
                    ? TextUtils.safe(context.organization.getEmail())
                    : "";
            if (!orgEmail.isEmpty()) {
                List<Review> reviews = ReviewStorage.loadReviewsAboutOrganization(orgEmail);
                context.pageContent.getChildren().add(
                        ReviewsPanelHelper.createReviewSliderSection(
                                reviews,
                                false,
                                "Reviews & Ratings"
                        )
                );
            }
        } catch (IOException exception) {
            LOGGER.log(Level.WARNING, "Failed to load organization reviews", exception);
        }
        context.scrollToTop();
    }

    private void saveProfile(Properties existing) {
        String orgName = TextUtils.safe(orgNameField.getText());
        if (orgName.isEmpty()) {
            showError("Please enter your organization name.");
            return;
        }
        if (orgName.length() < 2 || orgName.length() > 100) {
            showError("Organization name must be between 2 and 100 characters.");
            return;
        }

        String industry = ComboBoxUtils.getText(industryCombo);
        if (industry.isEmpty()) {
            showError("Please select or enter your organization's industry.");
            return;
        }

        String headline = TextUtils.safe(headlineField.getText());
        if (headline.isEmpty()) {
            showError("Please enter an organization headline.");
            return;
        }

        String description = TextUtils.safe(descriptionArea.getText());
        if (description.isEmpty()) {
            showError("Please provide an organization description.");
            return;
        }

        String firstName = TextUtils.safe(contactFirstField.getText());
        if (firstName.isEmpty()) {
            showError("Please enter the contact person's first name.");
            return;
        }
        if (!ValidationUtils.isValidName(firstName)) {
            showError("Please enter a valid first name.");
            return;
        }

        String lastName = TextUtils.safe(contactLastField.getText());
        if (lastName.isEmpty()) {
            showError("Please enter the contact person's last name.");
            return;
        }
        if (!ValidationUtils.isValidName(lastName)) {
            showError("Please enter a valid last name.");
            return;
        }

        String phoneError = ValidationUtils.validateOptionalPhone(phoneField.getText());
        if (phoneError != null) {
            showError(phoneError);
            return;
        }

        String websiteError = ValidationUtils.validateOptionalWebsite(websiteField.getText(), "website");
        if (websiteError != null) {
            showError(websiteError);
            return;
        }

        String linkedInError = ValidationUtils.validateOptionalWebsite(linkedInField.getText(), "LinkedIn URL");
        if (linkedInError != null) {
            showError(linkedInError);
            return;
        }

        String otherOnlineError = ValidationUtils.validateOptionalWebsite(otherOnlineField.getText(), "online link");
        if (otherOnlineError != null) {
            showError(otherOnlineError);
            return;
        }

        String positionsError = ValidationUtils.validatePositions(positionsField.getText());
        if (positionsError != null) {
            showError(positionsError);
            return;
        }

        Map<String, String> data = new LinkedHashMap<>();
        for (String key : existing.stringPropertyNames()) {
            data.put(key, existing.getProperty(key));
        }

        data.put("organizationName", orgName);
        data.put("headline", headline);
        data.put("email", context.organization.getEmail());
        data.put("industry", industry);
        data.put("organizationSize", ComboBoxUtils.getText(sizeCombo));
        data.put("description", description);
        data.put("firstName", firstName);
        data.put("lastName", lastName);
        data.put("phone", TextUtils.safe(phoneField.getText()));
        data.put("address", TextUtils.safe(addressField.getText()));
        data.put("website", TextUtils.safe(websiteField.getText()));
        data.put("linkedIn", TextUtils.safe(linkedInField.getText()));
        data.put("otherOnline", TextUtils.safe(otherOnlineField.getText()));
        data.put("internshipAreas", ComboBoxUtils.formatCommaSeparated(areasField.getText()));
        data.put("preferredFields", ComboBoxUtils.formatCommaSeparated(preferredFieldsField.getText()));
        data.put("requiredSkills", ComboBoxUtils.formatCommaSeparated(requiredSkillsField.getText()));
        data.put("academicLevels", ComboBoxUtils.formatCommaSeparated(academicLevelsField.getText()));
        data.put("workMode", ComboBoxUtils.getText(workModeCombo));
        data.put("compensation", ComboBoxUtils.getText(compensationCombo));
        data.put("duration", ComboBoxUtils.getText(durationCombo));
        data.put("workingHours", TextUtils.safe(workingHoursField.getText()));
        data.put("positions", TextUtils.safe(positionsField.getText()));
        data.put("benefits", ComboBoxUtils.formatCommaSeparated(benefitsField.getText()));
        data.put("languages", ComboBoxUtils.formatCommaSeparated(languagesField.getText()));

        String phone = TextUtils.safe(phoneField.getText());
        String website = TextUtils.safe(websiteField.getText());

        try {
            OrganizationProfileStorage.saveProfile(context.organization.getEmail(), data);
            AccountStorage.updateOrganizationAccount(
                    context.organization.getEmail(),
                    orgName,
                    firstName,
                    lastName,
                    phone,
                    website
            );
            InternshipStorage.updateOrganizationName(context.organization.getEmail(), orgName);

            context.organization.setOrganizationName(orgName);
            context.organization.setFirstName(firstName);
            context.organization.setLastName(lastName);
            context.organization.setPhone(phone);
            context.organization.setWebsite(website);

            if (context.internships != null) {
                for (Internship internship : context.internships) {
                    if (internship != null
                            && context.organization.getEmail().equalsIgnoreCase(internship.getOrganizationEmail())) {
                        internship.setOrganizationName(orgName);
                    }
                }
            }

            editing = false;
            if (dashboard != null) {
                dashboard.updateHeader();
            }
            render();
            AlertUtils.showInfo("Profile Saved", "Changes Saved", "Your organization profile has been updated.");
        } catch (IOException exception) {
            LOGGER.log(Level.SEVERE, "Failed to save organization profile", exception);
            showError("Unable to save your organization profile. Please try again.");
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
            return OrganizationProfileStorage.loadProfile(context.organization.getEmail());
        } catch (IOException exception) {
            return new Properties();
        }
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

    private ComboBox<String> createFixedCombo(List<String> options, String prompt, String value) {
        ComboBox<String> combo = new ComboBox<>();
        ProfileOptions.configureFixedCombo(combo, options, prompt, value);
        combo.setMaxWidth(Double.MAX_VALUE);
        combo.setDisable(!editing);
        combo.getStyleClass().add("common-combo");
        return combo;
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
}
