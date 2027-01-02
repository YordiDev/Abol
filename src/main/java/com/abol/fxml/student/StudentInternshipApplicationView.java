package com.abol.fxml.student;

import com.abol.common.AppFonts;
import com.abol.common.DashboardViews;
import com.abol.common.ProfileDialogHelper;
import com.abol.model.Application;
import com.abol.model.ApplicationStatus;
import com.abol.model.Internship;
import com.abol.storage.ApplicationStorage;
import com.abol.storage.NotificationStorage;

import java.io.IOException;
import java.time.LocalDate;
import java.util.Properties;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;

import static com.abol.common.AlertUtils.showMessage;
import static com.abol.common.DashboardViews.createButton;
import static com.abol.common.DashboardViews.primaryButton;
import static com.abol.fxml.student.StudentBrowseInternshipsController.ApplicationValidationException;
import static com.abol.fxml.student.StudentBrowseInternshipsController.createIcon;
import static com.abol.fxml.student.StudentBrowseInternshipsController.createInfoItem;
import static com.abol.fxml.student.StudentBrowseInternshipsController.formatDate;
import static com.abol.fxml.student.StudentBrowseInternshipsController.hasAlreadyApplied;
import static com.abol.fxml.student.StudentBrowseInternshipsController.isSaved;
import static com.abol.fxml.student.StudentBrowseInternshipsController.loadOrgProfileCached;
import static com.abol.fxml.student.StudentBrowseInternshipsController.safe;
import static com.abol.fxml.student.StudentBrowseInternshipsController.safeOrFallback;
import static com.abol.fxml.student.StudentBrowseInternshipsController.toggleSaved;

final class StudentInternshipApplicationView {

    private static final Logger LOGGER = Logger.getLogger(StudentInternshipApplicationView.class.getName());
    private static final int MOTIVATION_MIN_CHARS = 50;
    private static final int MOTIVATION_MAX_CHARS = 1000;
    private static final int NOTES_MAX_CHARS = 300;

    private StudentInternshipApplicationView() {
    }

    static void showDetailsFor(
            StudentDashboardContext context,
            Internship internship,
            Runnable onBack,
            Runnable onSaveChanged
    ) {
        context.pageContent.getChildren().clear();
        context.scrollToTop();

        String studentEmail = context.currentStudent == null
                ? ""
                : context.currentStudent.getEmail();

        Button backBtn = DashboardViews.backLink("Back");
        backBtn.setOnAction(event -> {
            if (onBack != null) {
                onBack.run();
            }
        });

        Label title = new Label(safeOrFallback(internship.getTitle(), "Untitled Internship"));
        title.setFont(AppFonts.pageHeading());
        title.getStyleClass().add("browse-text-primary");
        title.setWrapText(true);

        Label company = new Label(safeOrFallback(internship.getOrganizationName(), "Organization"));
        company.setFont(AppFonts.description());
        company.getStyleClass().addAll("browse-text-muted", "clickable-profile-link");
        company.setCursor(Cursor.HAND);
        company.setOnMouseClicked(event -> {
            event.consume();
            if (!event.isSynthesized()) {
                openOrganizationProfile(context, internship);
            }
        });
        company.setOnTouchReleased(event -> {
            event.consume();
            openOrganizationProfile(context, internship);
        });

        GridPane infoGrid = new GridPane();
        infoGrid.setHgap(18);
        infoGrid.setVgap(12);
        infoGrid.setPadding(new Insets(14));
        infoGrid.getStyleClass().add("browse-info-box");
        for (int i = 0; i < 5; i++) {
            ColumnConstraints col = new ColumnConstraints();
            col.setPercentWidth(20);
            infoGrid.getColumnConstraints().add(col);
        }
        infoGrid.add(createInfoItem(FontAwesomeSolid.CALENDAR_ALT, "Deadline", formatDate(internship.getDeadline())), 0, 0);
        infoGrid.add(createInfoItem(FontAwesomeSolid.USERS, "Positions", String.valueOf(internship.getAvailablePositions())), 1, 0);
        infoGrid.add(createInfoItem(FontAwesomeSolid.CLOCK, "Duration", safeOrFallback(internship.getDuration(), "N/A")), 2, 0);
        infoGrid.add(createInfoItem(FontAwesomeSolid.MAP_MARKED_ALT, "Location", safeOrFallback(internship.getLocation(), "N/A")), 3, 0);
        infoGrid.add(createInfoItem(FontAwesomeSolid.BRIEFCASE, "Preferred Field", safeOrFallback(internship.getCategory(), "General")), 4, 0);

        VBox contentCard = new VBox(18);
        contentCard.setPadding(new Insets(24));
        contentCard.getStyleClass().add("browse-details-card");

        contentCard.getChildren().addAll(new VBox(4, title, company), infoGrid);

        Consumer<VBox> addSection = section -> contentCard.getChildren().add(section);
        addSection.accept(createDetailSection("Description", safeOrFallback(internship.getDescription(), "Not specified.")));
        addSection.accept(createDetailSection("Qualifications", safeOrFallback(internship.getQualifications(), "Not specified.")));
        addSection.accept(createDetailSection("Required Skills", safeOrFallback(internship.getRequiredSkills(), "Not specified.")));
        addSection.accept(createDetailSection("Preferred Fields", safeOrFallback(internship.getPreferredFields(), safeOrFallback(internship.getCategory(), "Not specified."))));

        StringBuilder terms = new StringBuilder();
        if (!safe(internship.getCompensation()).isEmpty()) {
            terms.append("Compensation: ").append(internship.getCompensation()).append("\n");
        }
        if (!safe(internship.getTimeCommitment()).isEmpty()) {
            terms.append("Time Commitment: ").append(internship.getTimeCommitment()).append("\n");
        }
        if (!safe(internship.getExperienceLevel()).isEmpty()) {
            terms.append("Experience Level: ").append(internship.getExperienceLevel()).append("\n");
        }
        if (!safe(internship.getLanguages()).isEmpty()) {
            terms.append("Languages: ").append(internship.getLanguages());
        }
        if (terms.length() > 0) {
            addSection.accept(createDetailSection("Role Details", terms.toString().trim()));
        }

        Properties orgProfile = loadOrgProfileCached(internship.getOrganizationEmail());
        if (orgProfile != null && !orgProfile.isEmpty()) {
            String orgIndustry = safe(orgProfile.getProperty("industry", ""));
            String orgComp = safe(orgProfile.getProperty("compensation", ""));
            String orgWebsite = safe(orgProfile.getProperty("website", ""));
            String orgBenefits = safe(orgProfile.getProperty("benefits", ""));

            StringBuilder about = new StringBuilder();
            if (!orgIndustry.isEmpty()) about.append("Industry: ").append(orgIndustry).append("\n");
            if (!orgComp.isEmpty()) about.append("Compensation: ").append(orgComp).append("\n");
            if (!orgWebsite.isEmpty()) about.append("Website: ").append(orgWebsite).append("\n");
            if (!orgBenefits.isEmpty()) about.append("Benefits: ").append(orgBenefits);

            if (about.length() > 0) {
                addSection.accept(createDetailSection("About The Organization", about.toString().trim()));
            }
        }

        boolean savedNow = isSaved(studentEmail, internship.getInternshipId());
        Button saveBtn = new Button(savedNow ? "Saved" : "Save Internship");
        saveBtn.setGraphic(createIcon(FontAwesomeSolid.BOOKMARK, 13, "internship-save-icon"));
        saveBtn.setGraphicTextGap(8);
        saveBtn.setFont(AppFonts.buttonText());
        saveBtn.setCursor(Cursor.HAND);
        updateDetailsSaveButton(saveBtn, savedNow);
        saveBtn.setOnAction(event -> {
            boolean updated = toggleSaved(studentEmail, internship.getInternshipId(), onSaveChanged);
            updateDetailsSaveButton(saveBtn, updated);
        });

        boolean alreadyApplied = hasAlreadyApplied(studentEmail, internship.getInternshipId());
        Button applyBtn = primaryButton(alreadyApplied ? "Applied" : "Apply Now");
        if (alreadyApplied) {
            applyBtn.setDisable(true);
            applyBtn.setOpacity(0.65);
        } else {
            applyBtn.setOnAction(event ->
                    showApplyForm(context, internship, () -> showDetailsFor(context, internship, onBack, onSaveChanged))
            );
        }

        Button orgProfileBtn = createButton("Organization Profile", "secondary-action-button", 12);
        orgProfileBtn.setCursor(Cursor.HAND);
        orgProfileBtn.setOnAction(event -> openOrganizationProfile(context, internship));

        Region actionSpacer = new Region();
        HBox.setHgrow(actionSpacer, Priority.ALWAYS);
        HBox actionBar = new HBox(12, saveBtn, orgProfileBtn, actionSpacer, applyBtn);
        actionBar.setAlignment(Pos.CENTER_LEFT);
        actionBar.setPadding(new Insets(10, 0, 0, 0));

        contentCard.getChildren().addAll(new Separator(), actionBar);

        context.pageContent.getChildren().addAll(backBtn, contentCard);
    }

    static void openOrganizationProfile(StudentDashboardContext context, Internship internship) {
        if (context == null || internship == null) {
            return;
        }
        String studentEmail = context.currentStudent == null
                ? ""
                : safe(context.currentStudent.getEmail());
        ProfileDialogHelper.showOrganizationProfile(
                internship.getOrganizationEmail(),
                studentEmail,
                context.currentStudentName(),
                "STUDENT",
                context.openMessagesHandler,
                context.notificationRefresher
        );
    }

    private static void updateDetailsSaveButton(Button button, boolean saved) {
        button.setText(saved ? "Saved" : "Save Internship");
        button.getStyleClass().removeAll("internship-save-button", "internship-save-button-saved");
        button.getStyleClass().add(saved ? "internship-save-button-saved" : "internship-save-button");
    }

    private static VBox createDetailSection(String headingText, String contentText) {
        Label headingLabel = new Label(headingText);
        headingLabel.setFont(AppFonts.cardTitle());
        headingLabel.getStyleClass().add("browse-text-primary");

        Label bodyLabel = new Label(contentText);
        bodyLabel.setFont(AppFonts.description());
        bodyLabel.getStyleClass().add("browse-text-secondary");
        bodyLabel.setWrapText(true);

        return new VBox(6, headingLabel, bodyLabel);
    }

    private static void showApplyForm(
            StudentDashboardContext context,
            Internship internship,
            Runnable onBackToDetails
    ) {
        context.pageContent.getChildren().clear();
        context.scrollToTop();

        Button backBtn = DashboardViews.backLink("Back to Details");
        backBtn.setOnAction(event -> {
            if (onBackToDetails != null) {
                onBackToDetails.run();
            }
        });

        VBox formWrapper = new VBox(16);
        formWrapper.setMaxWidth(760);

        Label formTitle = new Label("Apply for " + safeOrFallback(internship.getTitle(), "Internship"));
        formTitle.setFont(AppFonts.pageHeading());
        formTitle.getStyleClass().add("browse-text-primary");
        formTitle.setWrapText(true);

        Label formSub = new Label(
                safeOrFallback(internship.getOrganizationName(), "Organization")
                        + "  •  " + safeOrFallback(internship.getLocation(), "Location N/A")
        );
        formSub.setFont(AppFonts.description());
        formSub.getStyleClass().add("browse-text-secondary");

        Label reqHint = new Label("* Indicates required question");
        reqHint.setFont(AppFonts.metaText());
        reqHint.getStyleClass().add("browse-required-text");

        VBox headerCard = new VBox(8, formTitle, formSub, new Separator(), reqHint);
        headerCard.setPadding(new Insets(20, 24, 20, 24));
        headerCard.getStyleClass().add("browse-form-header-card");

        String fullName = context.profileData.getProperty(
                "fullName",
                context.currentStudent == null
                        ? ""
                        : (safe(context.currentStudent.getFirstName()) + " " + safe(context.currentStudent.getLastName())).trim()
        );
        String email = context.currentStudent == null ? "" : safe(context.currentStudent.getEmail());

        TextField nameField = createFlatTextField(fullName, "Full Name");
        nameField.setEditable(false);

        TextField emailField = createFlatTextField(email, "Email Address");
        emailField.setEditable(false);

        VBox applicantCard = createFormCard(
                "Applicant Details",
                false,
                new VBox(10,
                        labeledInput("Full Name", nameField),
                        labeledInput("Email Address", emailField)
                )
        );

        String defaultPhone = context.profileData.getProperty("phoneNumber", "");
        TextField phoneField = createFlatTextField(defaultPhone, "e.g., +251 911 234 567");
        VBox phoneCard = createFormCard("Phone Number", true, phoneField);

        DatePicker startDatePicker = new DatePicker();
        startDatePicker.setPromptText("Select your earliest start date");
        startDatePicker.setMaxWidth(Double.MAX_VALUE);
        startDatePicker.getStyleClass().add("flat-input");
        if (startDatePicker.getEditor() != null) {
            startDatePicker.getEditor().setFont(AppFonts.inputText());
        }
        VBox startDateCard = createFormCard("Earliest Start Date", true, startDatePicker);

        String defaultPortfolio = context.profileData.getProperty("portfolioUrl", "");
        TextField portfolioField = createFlatTextField(defaultPortfolio, "https://github.com/yourusername");
        VBox portfolioCard = createFormCard("Portfolio / GitHub Link (Optional)", false, portfolioField);

        TextArea motivationArea = createFlatTextArea("Write why you are a great fit for this internship (min 50 characters)...");
        StackPane motivationBox = wrapTextAreaWithCountdown(motivationArea, MOTIVATION_MAX_CHARS);
        VBox motivationCard = createFormCard("Motivation Letter", true, motivationBox);

        TextArea notesArea = createFlatTextArea("Any additional details you'd like to share...");
        StackPane notesBox = wrapTextAreaWithCountdown(notesArea, NOTES_MAX_CHARS);
        VBox notesCard = createFormCard("Additional Notes (Optional)", false, notesBox);

        Button submitBtn = primaryButton("Submit Application");
        submitBtn.setOnAction(event -> {
            try {
                String studentEmail = context.currentStudent == null
                        ? ""
                        : safe(context.currentStudent.getEmail());

                if (studentEmail.isEmpty()) {
                    throw new ApplicationValidationException("Student session expired. Please log in again.");
                }

                if (hasAlreadyApplied(studentEmail, internship.getInternshipId())) {
                    throw new ApplicationValidationException("You have already applied to this internship.");
                }

                validateApplicationForm(
                        phoneField.getText(),
                        startDatePicker.getValue(),
                        portfolioField.getText(),
                        motivationArea.getText()
                );

                StringBuilder coverLetter = new StringBuilder();
                coverLetter.append("Phone: ").append(safe(phoneField.getText())).append("\n");
                coverLetter.append("Earliest Start Date: ").append(startDatePicker.getValue()).append("\n");
                String portfolio = safe(portfolioField.getText());
                if (!portfolio.isEmpty()) {
                    coverLetter.append("Portfolio / GitHub: ").append(portfolio).append("\n");
                }
                coverLetter.append("\nMotivation Letter:\n").append(safe(motivationArea.getText()));

                String notes = safe(notesArea.getText());
                if (!notes.isEmpty()) {
                    coverLetter.append("\n\nAdditional Notes:\n").append(notes);
                }

                Application application = new Application(
                        ApplicationStorage.generateApplicationId(),
                        internship.getInternshipId(),
                        studentEmail,
                        coverLetter.toString(),
                        "",
                        LocalDate.now(),
                        ApplicationStatus.NEW,
                        ""
                );

                ApplicationStorage.saveApplication(application);

                String studentDisplay = safeOrFallback(fullName, studentEmail);
                NotificationStorage.create(
                        internship.getOrganizationEmail(),
                        "APPLICATION",
                        "New Application Received",
                        studentDisplay + " applied for \"" + safeOrFallback(internship.getTitle(), "Internship") + "\"."
                );

                showMessage(
                        Alert.AlertType.INFORMATION,
                        "Application Submitted",
                        "Your application for \"" + safeOrFallback(internship.getTitle(), "Internship")
                                + "\" has been submitted successfully."
                );

                if (onBackToDetails != null) {
                    onBackToDetails.run();
                }

            } catch (ApplicationValidationException exception) {
                showMessage(
                        Alert.AlertType.WARNING,
                        "Validation Error",
                        exception.getMessage()
                );
            } catch (IOException exception) {
                LOGGER.log(Level.SEVERE, "Failed to submit internship application", exception);
                showMessage(
                        Alert.AlertType.ERROR,
                        "Submission Error",
                        "Could not save your application. Please try again."
                );
            }
        });

        HBox footer = new HBox(submitBtn);
        footer.setAlignment(Pos.CENTER_RIGHT);
        footer.setPadding(new Insets(4, 0, 20, 0));

        formWrapper.getChildren().addAll(
                headerCard,
                applicantCard,
                phoneCard,
                startDateCard,
                portfolioCard,
                motivationCard,
                notesCard,
                footer
        );

        HBox centeredContainer = new HBox(formWrapper);
        centeredContainer.setAlignment(Pos.TOP_CENTER);
        HBox.setHgrow(formWrapper, Priority.ALWAYS);

        context.pageContent.getChildren().addAll(backBtn, centeredContainer);
    }

    private static void validateApplicationForm(
            String phone,
            LocalDate startDate,
            String portfolioUrl,
            String motivation
    ) {
        if (phone == null || phone.trim().isEmpty()) {
            throw new ApplicationValidationException("Please enter your phone number.");
        }
        if (startDate == null) {
            throw new ApplicationValidationException("Please select your earliest start date.");
        }
        if (startDate.isBefore(LocalDate.now())) {
            throw new ApplicationValidationException("Earliest start date cannot be in the past.");
        }
        if (portfolioUrl != null && !portfolioUrl.trim().isEmpty()) {
            String trimmedUrl = portfolioUrl.trim().toLowerCase();
            if (!trimmedUrl.startsWith("http://") && !trimmedUrl.startsWith("https://")) {
                throw new ApplicationValidationException("Portfolio/GitHub link must start with http:// or https://");
            }
        }
        String trimmedMotivation = motivation == null ? "" : motivation.trim();
        if (trimmedMotivation.length() < MOTIVATION_MIN_CHARS) {
            throw new ApplicationValidationException(
                    "Motivation letter must be at least " + MOTIVATION_MIN_CHARS + " characters."
            );
        }
    }

    private static VBox createFormCard(String title, boolean required, Node input) {
        Label titleLabel = new Label(title);
        titleLabel.setFont(AppFonts.cardTitle());
        titleLabel.getStyleClass().add("browse-text-primary");

        HBox titleRow = new HBox(4, titleLabel);
        titleRow.setAlignment(Pos.CENTER_LEFT);
        if (required) {
            Label star = new Label("*");
            star.setFont(AppFonts.cardTitle());
            star.getStyleClass().add("browse-required-text");
            titleRow.getChildren().add(star);
        }

        VBox card = new VBox(10, titleRow, input);
        card.setPadding(new Insets(20));
        card.getStyleClass().add("content-card");
        return card;
    }

    private static VBox labeledInput(String labelText, Node node) {
        Label label = new Label(labelText);
        label.setFont(AppFonts.fieldLabel());
        label.getStyleClass().add("browse-text-muted");
        return new VBox(4, label, node);
    }

    private static TextField createFlatTextField(String initialValue, String prompt) {
        TextField field = new TextField(initialValue == null ? "" : initialValue);
        field.setPromptText(prompt);
        field.setFont(AppFonts.inputText());
        field.getStyleClass().add("flat-input");
        return field;
    }

    private static TextArea createFlatTextArea(String prompt) {
        TextArea area = new TextArea();
        area.setPromptText(prompt);
        area.setWrapText(true);
        area.setPrefRowCount(4);
        area.setFont(AppFonts.inputText());
        area.getStyleClass().addAll("flat-input", "flat-text-area");
        return area;
    }

    private static StackPane wrapTextAreaWithCountdown(TextArea area, int maxChars) {
        Label counter = new Label(maxChars + " left");
        counter.setFont(AppFonts.chipText());
        counter.getStyleClass().add("browse-counter");
        counter.setMouseTransparent(true);

        area.textProperty().addListener((obs, oldVal, newVal) -> {
            String text = newVal == null ? "" : newVal;
            if (text.length() > maxChars) {
                area.setText(text.substring(0, maxChars));
                return;
            }
            int remaining = maxChars - text.length();
            counter.setText(remaining + " left");
            counter.getStyleClass().removeAll("browse-counter", "browse-counter-warning");
            counter.getStyleClass().add(remaining <= 20 ? "browse-counter-warning" : "browse-counter");
        });

        StackPane stack = new StackPane(area, counter);
        StackPane.setAlignment(counter, Pos.BOTTOM_RIGHT);
        StackPane.setMargin(counter, new Insets(0, 12, 8, 0));
        return stack;
    }
}
