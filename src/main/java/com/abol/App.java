
package com.abol;

import com.abol.common.AppFonts;
import com.abol.common.SceneNavigator;
import com.abol.fxml.auth.LoginController;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.stage.Stage;

/**
 * starts the abol internship application.
 */
public class App extends Application {

    // stores the initial window dimensions
    private static final double INITIAL_WIDTH = 1200;
    private static final double INITIAL_HEIGHT = 700;

    // stores the paths of the login css and application logo
    private static final String LOGIN_CSS = "/css/auth/login.css";
    private static final String LOGO_PATH = "/images/logo.png";


    // starts and displays the application window
    @Override
    public void start(Stage stage) throws Exception {

        // loads the custom fonts used in the application
        AppFonts.loadFonts();

        // loads the login screen and its controller
        SceneNavigator.LoadedView loginView = SceneNavigator.load(SceneNavigator.LOGIN_FXML);
        LoginController controller = loginView.getController();

        // connects the login controller to the application window
        controller.setApplication(stage, loginView.getRoot());

        // creates the scene using the login screen and initial dimensions
        Scene scene = new Scene(loginView.getRoot(), INITIAL_WIDTH, INITIAL_HEIGHT);

        // adds the common and login css stylesheets
        SceneNavigator.addStylesheets(scene, SceneNavigator.COMMON_CSS, LOGIN_CSS);

        // sets the window title and application icon
        stage.setTitle("ABOL - Login");
        stage.getIcons().add(new Image(getClass().getResourceAsStream(LOGO_PATH)));

        // displays the login screen
        stage.setScene(scene);
        stage.show();
    }


    // launches the java fx application
    public static void main(String[] args) {
        launch(args);
    }
}
