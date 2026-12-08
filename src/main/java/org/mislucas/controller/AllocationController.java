package org.mislucas.controller;

import java.util.Objects;
import org.mislucas.model.game.Game;
import org.mislucas.model.game.GamePhase;
import org.mislucas.model.game.Money;

/** Sends an income allocation to the current game. */
public final class AllocationController {
    private final Game game;

    /**
     * Creates a controller for the active game.
     *
     * @param game the active game
     */
    public AllocationController(Game game) {
        this.game = Objects.requireNonNull(game, "game");
    }

    /**
     * Applies the allocation for the income currently awaiting distribution.
     *
     * @param spending pesos assigned to Spending
     * @param goal pesos assigned to Goal
     * @param cushion pesos assigned to Cushion
     * @throws IllegalStateException when no income is awaiting allocation
     * @throws IllegalArgumentException when the model rejects the allocation
     */
    public void allocate(Money spending, Money goal, Money cushion) {
        if (game.phase() == GamePhase.AWAITING_ALLOCATION) {
            game.allocateAllowance(spending, goal, cushion);
        } else if (game.phase() == GamePhase.AWAITING_OPPORTUNITY_ALLOCATION) {
            game.allocateOpportunity(spending, goal, cushion);
        } else {
            throw new IllegalStateException("No hay ingresos pendientes por repartir.");
        }
    }
}
