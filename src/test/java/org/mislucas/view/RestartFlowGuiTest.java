package org.mislucas.view;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import javafx.application.Platform;
import javafx.event.Event;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import javafx.stage.Window;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.mislucas.controller.SetupController;
import org.mislucas.model.config.Goal;
import org.mislucas.model.config.Scenario;
import org.mislucas.model.events.CardKind;
import org.mislucas.model.game.Game;
import org.mislucas.model.game.GamePhase;
import org.mislucas.model.game.JarType;
import org.mislucas.model.game.Money;

/** Opt-in integration test requiring a graphical desktop. */
@EnabledIfEnvironmentVariable(named = "MISLUCAS_UI_TESTS", matches = "true")
class RestartFlowGuiTest {
    @Test
    void confirmsAndCancelsRestartAcrossGamePhases() throws Exception {
        CountDownLatch done = new CountDownLatch(1);
        AtomicReference<Throwable> failure = new AtomicReference<>();
        Platform.startup(() -> {
            try {
                verifyWelcomeAndEmergency();
                for (String phase : List.of("allocation", "card", "financing", "summary")) {
                    verifyPhase(phase, 900, 600, failure);
                }
                verifyPhase("allocation", 640, 480, failure);
            } catch (Throwable error) {
                failure.set(error);
            } finally {
                done.countDown();
            }
        });
        assertTrue(done.await(30, TimeUnit.SECONDS), "JavaFX restart test timed out");
        Platform.exit();
        if (failure.get() != null) {
            throw new AssertionError("JavaFX restart test failed", failure.get());
        }
    }

    private static void verifyWelcomeAndEmergency() {
        Stage stage = new Stage();
        WelcomeView welcome = new WelcomeView(() -> stage.getScene().setRoot(new StackPane(new SetupView(
                new SetupController(game -> { })))));
        stage.setScene(new Scene(welcome, 640, 480));
        stage.show();
        assertTrue(button(welcome, "Comenzar juego").isFocusTraversable());
        action(stage, "Comenzar juego");
        button(stage.getScene().getRoot(), "Empezar partida");

        Game game = new Game(Scenario.TIGHT, Goal.HEADPHONES,
                List.of(CardKind.EMERGENCY_1, CardKind.NEED, CardKind.WANT_1, CardKind.WANT_2,
                        CardKind.WANT_3, CardKind.QUIET_WEEK, CardKind.EMERGENCY_2, CardKind.OPPORTUNITY));
        WeeklyDashboardView dashboard = new WeeklyDashboardView(game, ignored -> { }, () -> { });
        stage.getScene().setRoot(dashboard);
        dashboard.applyCss();
        dashboard.layout();
        TextField spending = nodes(dashboard).stream().filter(node -> node instanceof TextField)
                .map(node -> (TextField) node).filter(field -> field.getAccessibleText().startsWith("Para gastar"))
                .findFirst().orElseThrow();
        spending.setText("10000");
        action(stage, "Confirmar reparto");
        action(stage, "Pagar gasto fijo");
        action(stage, "Descubrir tarjeta");
        assertTrue(hasAlert(dashboard, "¡Emergencia!"));
        action(stage, "Pagar gasto");
        assertTrue(hasAlert(dashboard, "Atención: faltan"));
        assertTrue(hasAlert(dashboard, "Faltante:"));
        action(stage, "Una cuota sin interés");
        assertTrue(hasAlert(dashboard, "Advertencia: tienes una deuda"));
        action(stage, "Terminar semana");
        action(stage, "Continuar");
        assertFalse(hasAlert(dashboard, "¡Emergencia!"));
        stage.close();
    }

    private static boolean hasAlert(Parent root, String text) {
        return nodes(root).stream().filter(node -> node instanceof Label).map(node -> (Label) node)
                .anyMatch(label -> label.getText().contains(text)
                        && (label.getStyleClass().contains("financial-alert")
                        || label.getStyleClass().contains("financial-warning")));
    }

    private static void verifyPhase(String phase, int width, int height, AtomicReference<Throwable> failure) {
        boolean summary = phase.equals("summary");
        List<CardKind> order = summary
                ? List.of(CardKind.QUIET_WEEK, CardKind.NEED, CardKind.WANT_1, CardKind.WANT_2,
                        CardKind.WANT_3, CardKind.EMERGENCY_1, CardKind.EMERGENCY_2, CardKind.OPPORTUNITY)
                : List.of(CardKind.NEED, CardKind.QUIET_WEEK, CardKind.WANT_1, CardKind.WANT_2,
                        CardKind.WANT_3, CardKind.EMERGENCY_1, CardKind.EMERGENCY_2, CardKind.OPPORTUNITY);
        Game game = new Game(Scenario.TIGHT, Goal.HEADPHONES, order);
        Stage stage = new Stage();
        AtomicReference<Game> restarted = new AtomicReference<>();
        Runnable restart = () -> stage.getScene().setRoot(new StackPane(new SetupView(
                new SetupController(restarted::set))));
        WeeklyDashboardView dashboard = new WeeklyDashboardView(game, ignored -> { }, restart);
        stage.setScene(new Scene(dashboard, width, height));
        stage.getScene().getStylesheets().add(RestartFlowGuiTest.class.getResource("/styles/setup.css").toExternalForm());
        stage.show();
        dashboard.applyCss();
        dashboard.layout();
        Button restartButton = button(dashboard, "Reiniciar partida");
        assertTrue(restartButton.isFocusTraversable());
        var bounds = restartButton.localToScene(restartButton.getBoundsInLocal());
        assertTrue(bounds.getMaxX() <= stage.getScene().getWidth());
        assertTrue(bounds.getMaxY() <= stage.getScene().getHeight());

        TextField spending = nodes(dashboard).stream().filter(node -> node instanceof TextField)
                .map(node -> (TextField) node).filter(field -> field.getAccessibleText().startsWith("Para gastar"))
                .findFirst().orElseThrow();
        if (phase.equals("allocation")) {
            spending.setText("1234");
        } else {
            spending.setText("10000");
            action(stage, "Confirmar reparto");
            action(stage, "Pagar gasto fijo");
            action(stage, "Descubrir tarjeta");
            if (phase.equals("financing")) {
                action(stage, "Pagar gasto");
                assertEquals(GamePhase.AWAITING_FINANCING, game.phase());
            } else if (summary) {
                action(stage, "Terminar semana");
                button(dashboard, "Continuar");
            } else {
                assertEquals(GamePhase.AWAITING_MANDATORY_PAYMENT, game.phase());
            }
        }
        GamePhase phaseBefore = game.phase();
        List<Money> balances = List.of(game.balance(JarType.SPENDING), game.balance(JarType.GOAL),
                game.balance(JarType.CUSHION), game.outstandingDebt());
        respond(stage, "Cancelar", failure);
        assertSame(dashboard, stage.getScene().getRoot());
        assertEquals(phaseBefore, game.phase());
        assertEquals(balances, List.of(game.balance(JarType.SPENDING), game.balance(JarType.GOAL),
                game.balance(JarType.CUSHION), game.outstandingDebt()));
        if (phase.equals("allocation")) {
            assertEquals("1234", spending.getText());
            respond(stage, "close", failure);
            respond(stage, "escape", failure);
            assertSame(dashboard, stage.getScene().getRoot());
            assertEquals("1234", spending.getText());
        }
        respond(stage, "Reiniciar", failure);
        action(stage, "Empezar partida");
        Game fresh = restarted.get();
        assertNotSame(game, fresh);
        assertEquals(1, fresh.week());
        assertEquals(GamePhase.AWAITING_ALLOCATION, fresh.phase());
        for (JarType type : JarType.values()) {
            assertEquals(new Money(0), fresh.balance(type));
        }
        assertEquals(new Money(0), fresh.outstandingDebt());
        stage.close();
    }

    private static void respond(Stage owner, String answer, AtomicReference<Throwable> failure) {
        Platform.runLater(() -> {
            Stage dialog = null;
            try {
                dialog = (Stage) Window.getWindows().stream().filter(window -> window != owner && window.isShowing())
                        .findFirst().orElseThrow();
                Button cancel = button(dialog.getScene().getRoot(), "Cancelar");
                Button confirm = button(dialog.getScene().getRoot(), "Reiniciar");
                assertTrue(cancel.isDefaultButton());
                assertTrue(cancel.isCancelButton());
                assertFalse(confirm.isDefaultButton());
                if (answer.equals("close")) {
                    dialog.close();
                } else if (answer.equals("escape")) {
                    Event.fireEvent(dialog.getScene(), new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.ESCAPE,
                            false, false, false, false));
                } else {
                    button(dialog.getScene().getRoot(), answer).fire();
                }
            } catch (Throwable error) {
                failure.set(error);
                if (dialog != null) {
                    dialog.close();
                }
            }
        });
        action(owner, "Reiniciar partida");
        if (failure.get() != null) {
            throw new AssertionError("Restart dialog failed", failure.get());
        }
    }

    private static void action(Stage stage, String name) {
        Parent root = stage.getScene().getRoot();
        root.applyCss();
        root.layout();
        button(root, name).fire();
    }

    private static Button button(Parent root, String name) {
        return nodes(root).stream().filter(node -> node instanceof Button).map(node -> (Button) node)
                .filter(button -> name.equals(button.getText())).findFirst().orElseThrow();
    }

    private static List<Node> nodes(Parent root) {
        List<Node> result = new ArrayList<>();
        for (Node child : root.getChildrenUnmodifiable()) {
            result.add(child);
            if (child instanceof Parent parent) {
                result.addAll(nodes(parent));
            }
        }
        return result;
    }
}
