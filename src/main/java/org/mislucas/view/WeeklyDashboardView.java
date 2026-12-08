package org.mislucas.view;

import java.text.NumberFormat;
import java.util.Locale;
import java.util.Objects;
import javafx.geometry.Insets;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import org.mislucas.controller.AllocationController;
import org.mislucas.model.events.CardKind;
import org.mislucas.model.game.Game;
import org.mislucas.model.game.JarType;

/** Displays the active game's weekly balances and income allocation. */
public final class WeeklyDashboardView extends ScrollPane {
    private final Game game;
    private final AllocationController allocation;
    private final VBox content = new VBox(16);

    /**
     * Creates the dashboard for the existing game.
     *
     * @param game the active game from setup
     */
    public WeeklyDashboardView(Game game) {
        this.game = Objects.requireNonNull(game, "game");
        allocation = new AllocationController(game);
        content.setPadding(new Insets(24));
        content.getStyleClass().add("dashboard");
        setFitToWidth(true);
        setContent(content);
        refresh();
    }

    /** Rebuilds the dashboard from the current game state. */
    public void refresh() {
        content.getChildren().clear();
        Label title = new Label("Semana " + game.week() + " de 8");
        title.getStyleClass().add("title");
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
        content.getChildren().addAll(title, jars, target, progress, debt);
        switch (game.phase()) {
            case AWAITING_ALLOCATION -> content.getChildren().add(new IncomeAllocationView(
                    "Mesada de esta semana para repartir", game.scenario().getWeeklyAllowance(), allocation,
                    this::refresh));
            case AWAITING_OPPORTUNITY_ALLOCATION -> content.getChildren().add(new IncomeAllocationView(
                    "Ingreso recibido por oportunidad para repartir", game.scenario().getCardAmount(CardKind.OPPORTUNITY), allocation,
                    this::refresh));
            default -> {
                String message = switch (game.phase()) {
                    case AWAITING_INSTALLMENTS -> "Reparto confirmado. Sigue el cobro de las cuotas pendientes.";
                    case AWAITING_FIXED_EXPENSE -> "Reparto confirmado. Sigue el pago del gasto fijo.";
                    case AWAITING_CARD -> "Reparto confirmado. Sigue descubrir la tarjeta de esta semana.";
                    default -> "Continúa con la siguiente acción de la partida.";
                };
                Label next = new Label(message + " Esta acción estará disponible próximamente.");
                next.setWrapText(true);
                content.getChildren().add(next);
            }
        }
    }

    private VBox jar(String name, JarType type) {
        Label label = new Label(name);
        Label amount = new Label(formatPesos(game.balance(type).pesos()));
        amount.getStyleClass().add("jar-amount");
        VBox jar = new VBox(8, label, amount);
        jar.getStyleClass().add("jar-card");
        jar.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(jar, Priority.ALWAYS);
        return jar;
    }

    static String formatPesos(long amount) {
        return "COP " + NumberFormat.getIntegerInstance(Locale.forLanguageTag("es-CO")).format(amount);
    }
}
