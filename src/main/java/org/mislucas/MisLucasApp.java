package org.mislucas;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import org.mislucas.controller.ScreenNavigator;
import org.mislucas.controller.SetupController;
import org.mislucas.view.WeeklyDashboardView;
import org.mislucas.view.SetupView;

/** Starts the Mis Lucas desktop application. */
public class MisLucasApp extends Application {
    /** Creates the desktop application. */
    public MisLucasApp() {
    }

    @Override
    public void start(Stage stage) {
        stage.setTitle("Mis Lucas");
        Scene scene = new Scene(new StackPane(), 900, 600);
        scene.getStylesheets().add(MisLucasApp.class.getResource("/styles/setup.css").toExternalForm());
        ScreenNavigator navigator = new ScreenNavigator(scene);
        SetupController controller = new SetupController(game -> navigator.show(new WeeklyDashboardView(game)));
        navigator.show(new StackPane(new SetupView(controller)));
        stage.setScene(scene);
        stage.setMinWidth(640);
        stage.setMinHeight(480);
        stage.show();
    }

    /**
     * Launches the JavaFX application.
     *
     * @param args command-line arguments passed to JavaFX
     */
    public static void main(String[] args) {
        launch(args);
    }
}
