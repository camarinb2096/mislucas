package org.mislucas.controller;

import java.util.Objects;
import java.util.function.Consumer;
import org.mislucas.model.config.Goal;
import org.mislucas.model.config.Scenario;
import org.mislucas.model.game.Game;

/** Creates a game from the player's setup choices. */
public final class SetupController {
    private final Consumer<Game> onStart;

    /**
     * Creates a controller that hands off each new game.
     * @param onStart receives the newly created game
     */
    public SetupController(Consumer<Game> onStart) {
        this.onStart = Objects.requireNonNull(onStart, "onStart");
    }

    /**
     * Starts a new game with the selected configuration.
     * @param scenario the selected scenario
     * @param goal the selected goal
     */
    public void start(Scenario scenario, Goal goal) {
        onStart.accept(new Game(Objects.requireNonNull(scenario, "scenario"),
                Objects.requireNonNull(goal, "goal")));
    }
}
