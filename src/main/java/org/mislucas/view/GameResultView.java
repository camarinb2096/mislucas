package org.mislucas.view;

import java.util.Objects;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import org.mislucas.controller.ResultPresenter;
import org.mislucas.model.game.Game;

/** Shows the completed game's outcome and a way to start another game. */
public final class GameResultView extends ScrollPane {
    /**
     * Creates the result screen using the completed game.
     *
     * @param game the completed game
     * @param onRestart returns the player to game setup
     */
    public GameResultView(Game game, Runnable onRestart) {
        Objects.requireNonNull(game, "game");
        Objects.requireNonNull(onRestart, "onRestart");
        ResultPresenter result = new ResultPresenter(game.result(), game.goal(), game.scenario(), game.totalReturns());
        VBox content = new VBox(14);
        content.setPadding(new Insets(24));
        content.getStyleClass().add("dashboard");
        Label heading = new Label(result.outcome());
        heading.getStyleClass().add("title");
        heading.setWrapText(true);
        Label description = new Label("Resultado de tu partida");
        description.getStyleClass().add("section-title");
        GridPane details = new GridPane();
        details.setHgap(24);
        details.setVgap(10);
        row(details, 0, "Meta", result.goal());
        row(details, 1, "Estado de la meta", result.goalStatus());
        row(details, 2, "Para gastar", result.spending());
        row(details, 3, "Mi meta", result.goalBalance());
        row(details, 4, "Colchón", result.cushion());
        row(details, 5, "Deuda pendiente", result.debt());
        row(details, 6, "Saldo neto", result.netBalance());
        row(details, 7, "Estrellas", result.stars());
        row(details, 8, "Porcentaje de ahorro", result.savings());
        row(details, 9, "Rendimientos recibidos", result.returns());
        VBox alerts = new VBox(8);
        if (game.result().remainingDebtPesos() < 0) {
            Label debtWarning = warning("Advertencia: deuda restante " + result.debt()
                    + ". La deuda se muestra por separado de tus frascos.");
            alerts.getChildren().add(debtWarning);
        }
        if (game.result().netBalancePesos() < 0) {
            alerts.getChildren().add(warning("Saldo neto negativo: " + result.netBalance()
                    + ". La deuda restante supera el dinero disponible."));
        }
        Button restart = new Button("Nueva partida");
        restart.getStyleClass().add("start-button");
        restart.setOnAction(event -> onRestart.run());
        content.getChildren().addAll(heading, description, alerts, details, restart);
        setFitToWidth(true);
        setContent(content);
    }

    private static Label warning(String text) {
        Label label = new Label(text);
        label.setWrapText(true);
        label.getStyleClass().add("financial-alert");
        return label;
    }

    private static void row(GridPane details, int index, String name, String value) {
        Label label = new Label(name);
        Label amount = new Label(value);
        amount.setWrapText(true);
        details.add(label, 0, index);
        details.add(amount, 1, index);
    }
}
