package org.mislucas.view;

import java.util.Objects;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import org.mislucas.model.game.Game;

/** Temporary destination until the weekly game screen is integrated. */
public final class PendingGameView extends StackPane {
    private final Game game;

    /**
     * Holds the new game until the weekly screen is available.
     * @param game the current game
     */
    public PendingGameView(Game game) {
        this.game = Objects.requireNonNull(game, "game");
        getChildren().add(new Label("Semana " + game.week() + " · El tablero está en desarrollo."));
    }

    /**
     * Returns the active game for integration.
     * @return the game created by setup
     */
    public Game game() {
        return game;
    }
}
