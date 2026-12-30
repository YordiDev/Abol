package com.abol.common;

import com.abol.fxml.auth.LoginController;

import java.io.IOException;
import java.net.URL;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

/**
 * helps load fxml files and navigate between application screens.
 */
public final class SceneNavigator {

    // stores the paths of all fxml screens
    public static final String LOGIN_FXML = "/fxml/auth/login.fxml";
    public static final String SIGNUP_CHOICE_FXML = "/fxml/auth/signup-choice.fxml";
    public static final String STUDENT_SIGNUP_FXML = "/fxml/auth/student-signup.fxml";
    public static final String ORGANIZATION_SIGNUP_FXML = "/fxml/auth/organization-signup.fxml";
    public static final String STUDENT_PROFILE_SETUP_FXML = "/fxml/auth/student-profile-setup.fxml";
    public static final String ORGANIZATION_PROFILE_SETUP_FXML = "/fxml/auth/organization-profile-setup.fxml";
    public static final String STUDENT_DASHBOARD_FXML = "/fxml/student/student-dashboard.fxml";
    public static final String ORGANIZATION_DASHBOARD_FXML = "/fxml/organization/organization-dashboard.fxml";
    public static final String ADMIN_DASHBOARD_FXML = "/fxml/admin/admin-dashboard.fxml";

    // stores the paths of common css files
    public static final String COMMON_CSS = "/css/common.css";
    public static final String DASHBOARD_COMMON_CSS = "/css/dashboard-common.css";


    // prevents the creation of scene navigator objects
    private SceneNavigator() {
    }


    // creates an fxml loader for the requested screen
    public static FXMLLoader createLoader(String fxmlPath) {

        URL resource = SceneNavigator.class.getResource(fxmlPath);

        // checks if the requested fxml file exists
        if (resource == null) {
            throw new IllegalStateException("FXML file not found: " + fxmlPath);
        }

        return new FXMLLoader(resource);
    }


    // loads an fxml screen and gets its root and controller
    public static LoadedView load(String fxmlPath) throws IOException {

        FXMLLoader loader = createLoader(fxmlPath);

        Parent root = loader.load();

        return new LoadedView(root, loader);
    }


    // changes the currently displayed screen
    public static void setRoot(Stage stage, Parent root, String title) {

        // creates a new scene if the stage does not have one
        if (stage.getScene() == null) {
            stage.setScene(new Scene(root));
        } else {
            stage.getScene().setRoot(root);
        }

        // updates the window title
        if (title != null && !title.isBlank()) {
            stage.setTitle(title);
        }

        stage.show();
    }


    // adds css files to a scene without adding duplicates
    public static void addStylesheets(Scene scene, String... cssPaths) {

        for (String cssPath : cssPaths) {

            URL cssUrl = SceneNavigator.class.getResource(cssPath);

            if (cssUrl != null) {
                String externalForm = cssUrl.toExternalForm();

                if (!scene.getStylesheets().contains(externalForm)) {
                    scene.getStylesheets().add(externalForm);
                }
            }
        }
    }


    // loads and displays the login screen
    public static void navigateToLogin(Stage stage) {

        try {

            LoadedView view = load(LOGIN_FXML);

            LoginController controller = view.getController();

            // connects the login controller to the application
            controller.setApplication(stage, view.getRoot());

            setRoot(stage, view.getRoot(), "ABOL - Login");

        } catch (IOException exception) {

            // displays an error if the login screen cannot be loaded
            AlertUtils.showError(
                    "Navigation Error",
                    "Unable To Load Login",
                    "Unable to load the login page. Please try again."
            );
        }
    }


    // stores the loaded screen and its fxml loader
    public static final class LoadedView {

        private final Parent root;
        private final FXMLLoader loader;

        private LoadedView(Parent root, FXMLLoader loader) {
            this.root = root;
            this.loader = loader;
        }

        // returns the root layout of the screen
        public Parent getRoot() {
            return root;
        }

        // returns the controller of the screen
        public <T> T getController() {
            return loader.getController();
        }
    }
}
