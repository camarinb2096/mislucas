package org.mislucas;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import org.mislucas.controller.ScreenNavigator;

/** Starts the Mis Lucas desktop application. */
public class MisLucasApp extends Application {
    /** Creates the desktop application. */
    public MisLucasApp() {
    }

    @Override
    public void start(Stage stage) {
        Label message = new Label("La interfaz de Mis Lucas está en desarrollo.");
        StackPane root = new StackPane(message);
        stage.setTitle("Mis Lucas");
        Scene scene = new Scene(new StackPane(), 900, 600);
        ScreenNavigator navigator = new ScreenNavigator(scene);
        navigator.show(root);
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
