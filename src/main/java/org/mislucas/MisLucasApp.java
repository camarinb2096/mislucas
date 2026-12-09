package org.mislucas;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import org.mislucas.controller.ScreenNavigator;
import org.mislucas.controller.SetupController;
import org.mislucas.view.WeeklyDashboardView;
import org.mislucas.view.SetupView;
import org.mislucas.view.GameResultView;
import org.mislucas.view.WelcomeView;
import org.mislucas.model.game.Game;

/** Starts the Mis Lucas desktop application. */
public class MisLucasApp extends Application {
    private ScreenNavigator navigator;
    /** Creates the desktop application. */
    public MisLucasApp() {
    }

    @Override
    public void start(Stage stage) {
        stage.setTitle("Mis Lucas");
        Scene scene = new Scene(new StackPane(), 900, 600);
        scene.getStylesheets().add(MisLucasApp.class.getResource("/styles/setup.css").toExternalForm());
        navigator = new ScreenNavigator(scene);
        navigator.show(new WelcomeView(this::showSetup));
        stage.setScene(scene);
        stage.setMinWidth(640);
        stage.setMinHeight(480);
        stage.show();
    }

    private void showSetup() {
        SetupController controller = new SetupController(this::showGame);
        navigator.show(new StackPane(new SetupView(controller)));
    }

    private void showGame(Game game) {
        navigator.show(new WeeklyDashboardView(game, this::showResult, this::showSetup));
    }

    private void showResult(Game game) {
        navigator.show(new GameResultView(game, this::showSetup));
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
