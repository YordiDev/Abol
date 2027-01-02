package com.abol.common;

import com.abol.fxml.auth.LoginController;

import java.io.IOException;
import java.net.URL;

import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

public final class SceneNavigator {

    public static final String LOGIN_FXML = "/fxml/auth/login.fxml";
    public static final String SIGNUP_CHOICE_FXML = "/fxml/auth/signup-choice.fxml";
    public static final String STUDENT_SIGNUP_FXML = "/fxml/auth/student-signup.fxml";
    public static final String ORGANIZATION_SIGNUP_FXML = "/fxml/auth/organization-signup.fxml";
    public static final String STUDENT_PROFILE_SETUP_FXML = "/fxml/auth/student-profile-setup.fxml";
    public static final String ORGANIZATION_PROFILE_SETUP_FXML = "/fxml/auth/organization-profile-setup.fxml";
    public static final String STUDENT_DASHBOARD_FXML = "/fxml/student/student-dashboard.fxml";
    public static final String ORGANIZATION_DASHBOARD_FXML = "/fxml/organization/organization-dashboard.fxml";
    public static final String ADMIN_DASHBOARD_FXML = "/fxml/admin/admin-dashboard.fxml";

    public static final String COMMON_CSS = "/css/common.css";

    private SceneNavigator() {
    }

    public static FXMLLoader createLoader(String fxmlPath) {

        URL resource = SceneNavigator.class.getResource(fxmlPath);

        if (resource == null) {
            throw new IllegalStateException("FXML file not found: " + fxmlPath);
        }

        return new FXMLLoader(resource);
    }

    public static LoadedView load(String fxmlPath) throws IOException {

        FXMLLoader loader = createLoader(fxmlPath);

        Parent root = loader.load();

        return new LoadedView(root, loader);
    }

    public static void setRoot(Stage stage, Parent root, String title) {

        if (stage.getScene() == null) {
            stage.setScene(new Scene(root));
        } else {
            stage.getScene().setRoot(root);
        }

        if (title != null && !title.isBlank()) {
            stage.setTitle(title);
        }

        stage.show();
    }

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

    public static void navigateToLogin(Stage stage) {

        try {

            LoadedView view = load(LOGIN_FXML);

            LoginController controller = view.getController();

            controller.setApplication(stage, view.getRoot());

            setRoot(stage, view.getRoot(), "ABOL - Login");

        } catch (IOException exception) {

            AlertUtils.showError(
                    "Navigation Error",
                    "Unable To Load Login",
                    "Unable to load the login page. Please try again."
            );
        }
    }

    public static final class LoadedView {

        private final Parent root;
        private final FXMLLoader loader;

        private LoadedView(Parent root, FXMLLoader loader) {
            this.root = root;
            this.loader = loader;
        }

        public Parent getRoot() {
            return root;
        }

        public <T> T getController() {
            return loader.getController();
        }
    }
}
