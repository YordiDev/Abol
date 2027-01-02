package com.abol.fxml.auth;

import com.abol.common.AlertUtils;
import com.abol.common.AppFonts;
import com.abol.common.SceneNavigator;

import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;

import javafx.css.PseudoClass;
import javafx.fxml.FXML;
import javafx.scene.Parent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class SignupChoiceController {

    private static final Logger LOGGER = Logger.getLogger(SignupChoiceController.class.getName());
    private static final PseudoClass PRESSED = PseudoClass.getPseudoClass("pressed");

    private Stage stage;
    private Parent loginPage;
    private Parent signupChoicePage;

    @FXML
    private Button backButton;

    @FXML
    private VBox studentCard;

    @FXML
    private VBox organizationCard;

    @FXML
    private Label logoText;

    @FXML
    private Label heading;

    @FXML
    private Label description;

    @FXML
    private Label studentTitle;

    @FXML
    private Label studentDescription;

    @FXML
    private Label organizationTitle;

    @FXML
    private Label organizationDescription;

    @FXML
    private Label alreadyAccountText;

    @FXML
    private Label loginText;

    @FXML
    private void initialize() {
        AppFonts.loadFonts();
        applyFonts();
    }

    public void setApplication(Stage stage, Parent loginPage, Parent signupChoicePage) {
        this.stage = stage;
        this.loginPage = loginPage;
        this.signupChoicePage = signupChoicePage;
    }

    private void applyFonts() {
        logoText.setFont(AppFonts.authLogo());
        heading.setFont(AppFonts.authHeading());
        description.setFont(AppFonts.description());
        studentTitle.setFont(AppFonts.sectionHeading());
        studentDescription.setFont(AppFonts.description());
        organizationTitle.setFont(AppFonts.sectionHeading());
        organizationDescription.setFont(AppFonts.description());
        alreadyAccountText.setFont(AppFonts.description());
        loginText.setFont(AppFonts.linkText());
        backButton.setFont(AppFonts.linkText());
    }

    @FXML
    private void studentCardPressed() {
        studentCard.pseudoClassStateChanged(PRESSED, true);
    }

    @FXML
    private void studentCardReleased() {
        studentCard.pseudoClassStateChanged(PRESSED, false);
    }

    @FXML
    private void studentCardExited() {
        studentCard.pseudoClassStateChanged(PRESSED, false);
    }

    @FXML
    private void organizationCardPressed() {
        organizationCard.pseudoClassStateChanged(PRESSED, true);
    }

    @FXML
    private void organizationCardReleased() {
        organizationCard.pseudoClassStateChanged(PRESSED, false);
    }

    @FXML
    private void organizationCardExited() {
        organizationCard.pseudoClassStateChanged(PRESSED, false);
    }

    @FXML
    private void openStudentSignup() {
        try {
            SceneNavigator.LoadedView view = SceneNavigator.load(SceneNavigator.STUDENT_SIGNUP_FXML);
            StudentSignupController controller = view.getController();
            controller.setApplication(stage, loginPage, signupChoicePage);
            SceneNavigator.setRoot(stage, view.getRoot(), null);
        } catch (IOException | IllegalStateException exception) {
            LOGGER.log(Level.SEVERE, "Failed to open student signup page", exception);
            AlertUtils.showMessage(Alert.AlertType.ERROR, "Loading Error", "Unable to open the student signup page.");
        }
    }

    @FXML
    private void openOrganizationSignup() {
        try {
            SceneNavigator.LoadedView view = SceneNavigator.load(SceneNavigator.ORGANIZATION_SIGNUP_FXML);
            OrganizationSignupController controller = view.getController();
            controller.setApplication(stage, loginPage, signupChoicePage);
            SceneNavigator.setRoot(stage, view.getRoot(), null);
        } catch (IOException | IllegalStateException exception) {
            LOGGER.log(Level.SEVERE, "Failed to open organization signup page", exception);
            AlertUtils.showMessage(Alert.AlertType.ERROR, "Loading Error", "Unable to open the organization signup page.");
        }
    }

    @FXML
    private void openLogin() {
        SceneNavigator.setRoot(stage, loginPage, null);
    }
}
