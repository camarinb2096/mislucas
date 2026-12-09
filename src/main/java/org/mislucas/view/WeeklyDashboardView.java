package org.mislucas.view;

import java.text.NumberFormat;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Consumer;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Alert;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.layout.BorderPane;
import org.mislucas.controller.AllocationController;
import org.mislucas.controller.WeeklyActionsController;
import org.mislucas.model.events.Card;
import org.mislucas.model.events.CardKind;
import org.mislucas.model.events.CardType;
import org.mislucas.model.game.Game;
import org.mislucas.model.game.JarType;
import org.mislucas.model.rules.CreditPlan;

/** Displays the active game's weekly balances and income allocation. */
public final class WeeklyDashboardView extends BorderPane {
    private final Game game;
    private final AllocationController allocation;
    private final WeeklyActionsController actions;
    private final Consumer<Game> onFinished;
    private final Runnable onRestart;
    private final VBox content = new VBox(7);
    private final Label error = new Label();
    private final Label title = new Label();

    /**
     * Creates the dashboard for the existing game.
     *
     * @param game the active game from setup
     * @param onFinished receives the completed game after the weekly summary
     * @param onRestart returns to setup after discarding the current game
     */
    public WeeklyDashboardView(Game game, Consumer<Game> onFinished, Runnable onRestart) {
        this.game = Objects.requireNonNull(game, "game");
        this.onFinished = Objects.requireNonNull(onFinished, "onFinished");
        this.onRestart = Objects.requireNonNull(onRestart, "onRestart");
        allocation = new AllocationController(game);
        actions = new WeeklyActionsController(game);
        content.setPadding(new Insets(0, 16, 16, 16));
        content.getStyleClass().add("dashboard");
        getStyleClass().add("dashboard");
        title.getStyleClass().add("dashboard-title");
        Button restart = new Button("Reiniciar partida");
        restart.setOnAction(event -> confirmRestart());
        HBox header = new HBox(12, title, restart);
        header.setPadding(new Insets(12, 16, 7, 16));
        header.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(title, Priority.ALWAYS);
        title.setMaxWidth(Double.MAX_VALUE);
        setTop(header);
        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        setCenter(scroll);
        error.visibleProperty().bind(error.textProperty().isNotEmpty());
        error.managedProperty().bind(error.visibleProperty());
        refresh();
    }

    /** Rebuilds the dashboard from the current game state. */
    public void refresh() {
        content.getChildren().clear();
        title.setText(actions.summaryWeek() == 0 ? "Semana " + game.week() + " de 8"
                : "Resumen de la semana " + actions.summaryWeek());
        HBox jars = new HBox(12);
        jars.getChildren().addAll(jar("Para gastar", JarType.SPENDING), jar("Mi meta", JarType.GOAL),
                jar("Colchón", JarType.CUSHION));
        long balance = game.balance(JarType.GOAL).pesos();
        int price = game.goal().getPrice(game.scenario());
        Label target = new Label("Meta " + game.goal().getDisplayName() + ": " + formatPesos(balance)
                + " de " + formatPesos(price));
        ProgressBar progress = new ProgressBar(Math.min(1.0, (double) balance / price));
        progress.setMaxWidth(Double.MAX_VALUE);
        Label debt = new Label("Deuda pendiente: " + formatPesos(game.outstandingDebt().pesos()));
        if (game.outstandingDebt().pesos() > 0) {
            debt.setText("Advertencia: tienes una deuda pendiente de "
                    + formatPesos(game.outstandingDebt().pesos()) + ". Deberás pagar las cuotas.");
            debt.getStyleClass().add("financial-warning");
            debt.setWrapText(true);
        }
        content.getChildren().addAll(jars, target, progress, debt);
        if (!actions.feedback().isEmpty()) {
            Label feedback = new Label(actions.feedback());
            feedback.setWrapText(true);
            if (actions.card() != null && actions.card().getType() == CardType.EMERGENCY) {
                feedback.getStyleClass().add("financial-warning");
            }
            content.getChildren().add(feedback);
        }
        error.setWrapText(true);
        error.getStyleClass().setAll("feedback");
        content.getChildren().add(error);
        if (actions.summaryWeek() != 0) {
            action("Continuar", actions::acknowledgeSummary);
            return;
        }
        switch (game.phase()) {
            case AWAITING_ALLOCATION -> content.getChildren().add(new IncomeAllocationView(
                    "Mesada de esta semana para repartir", game.scenario().getWeeklyAllowance(), allocation,
                    this::refresh));
            case AWAITING_OPPORTUNITY_ALLOCATION -> content.getChildren().add(new IncomeAllocationView(
                    "Ingreso recibido por oportunidad para repartir", game.scenario().getCardAmount(CardKind.OPPORTUNITY), allocation,
                    this::refresh));
            case AWAITING_INSTALLMENTS -> action("Pagar cuotas pendientes", actions::collectInstallments);
            case AWAITING_FIXED_EXPENSE -> {
                content.getChildren().add(new Label("Gasto fijo de esta semana: "
                        + formatPesos(game.scenario().getFixedExpense())));
                action("Pagar gasto fijo", actions::chargeFixedExpense);
            }
            case AWAITING_CARD -> action("Descubrir tarjeta", actions::revealCard);
            case AWAITING_WANT_DECISION -> {
                showCard();
                action("Comprar", () -> actions.decideWant(true));
                action("No comprar", () -> actions.decideWant(false));
            }
            case AWAITING_MANDATORY_PAYMENT -> {
                showCard();
                action("Pagar gasto", actions::payMandatoryCard);
            }
            case AWAITING_FINANCING -> showFinancing();
            case AWAITING_WEEK_END -> action("Terminar semana", actions::finishWeek);
            case FINISHED -> onFinished.accept(game);
        }
    }

    private void confirmRestart() {
        ButtonType confirm = new ButtonType("Reiniciar", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancel = new ButtonType("Cancelar", ButtonBar.ButtonData.CANCEL_CLOSE);
        Alert dialog = new Alert(Alert.AlertType.CONFIRMATION,
                "Se perderá el progreso de esta partida. ¿Quieres volver a configurar el juego?",
                cancel, confirm);
        dialog.setTitle("Reiniciar partida");
        dialog.setHeaderText("¿Reiniciar la partida?");
        if (getScene() != null && getScene().getWindow() != null) {
            dialog.initOwner(getScene().getWindow());
        }
        Button confirmButton = (Button) dialog.getDialogPane().lookupButton(confirm);
        Button cancelButton = (Button) dialog.getDialogPane().lookupButton(cancel);
        confirmButton.setDefaultButton(false);
        cancelButton.setDefaultButton(true);
        cancelButton.setCancelButton(true);
        dialog.setOnShown(event -> Platform.runLater(cancelButton::requestFocus));
        if (dialog.showAndWait().orElse(cancel) == confirm) {
            onRestart.run();
        }
    }

    private void showCard() {
        Card card = actions.card();
        boolean emergency = card.getType() == CardType.EMERGENCY;
        Label details = new Label((emergency ? "¡Emergencia! Gasto obligatorio: " : "Tarjeta: ")
                + card.getKind().getDisplayName() + " · Valor: " + formatPesos(card.getAmount())
                + (emergency ? ". Se usará primero tu Colchón, luego Para gastar y Mi meta." : ""));
        details.setWrapText(true);
        if (emergency) {
            details.getStyleClass().add("financial-alert");
        }
        content.getChildren().add(details);
    }

    private void showFinancing() {
        Label explanation = new Label("Atención: faltan " + formatPesos(actions.shortfall().pesos())
                + ". Elige cómo financiarlo. Una cuota no tiene interés y vence la próxima semana. "
                + "Dos cuotas tienen 10 % de interés total y vencen en las dos semanas siguientes.");
        explanation.setWrapText(true);
        explanation.getStyleClass().add("financial-alert");
        content.getChildren().add(explanation);
        action("Una cuota sin interés", () -> actions.finance(CreditPlan.ONE_INSTALLMENT));
        action("Dos cuotas con interés", () -> actions.finance(CreditPlan.TWO_INSTALLMENTS));
    }

    private void action(String label, Runnable callback) {
        Button button = new Button(label);
        button.getStyleClass().add("start-button");
        button.setOnAction(event -> {
            try {
                callback.run();
            } catch (IllegalStateException | IllegalArgumentException | ArithmeticException exception) {
                error.setText("No se pudo completar la acción. Revisa el estado de la partida e intenta de nuevo.");
                return;
            }
            error.setText("");
            refresh();
        });
        content.getChildren().add(button);
    }

    private VBox jar(String name, JarType type) {
        Label label = new Label(name);
        Label amount = new Label(formatPesos(game.balance(type).pesos()));
        amount.getStyleClass().add("jar-amount");
        VBox jar = new VBox(4, label, amount);
        jar.getStyleClass().add("jar-card");
        jar.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(jar, Priority.ALWAYS);
        return jar;
    }

    static String formatPesos(long amount) {
        return "COP " + NumberFormat.getIntegerInstance(Locale.forLanguageTag("es-CO")).format(amount);
    }
}
