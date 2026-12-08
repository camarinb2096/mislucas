package org.mislucas.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.mislucas.model.config.Goal;
import org.mislucas.model.config.Scenario;
import org.mislucas.model.events.CardKind;
import org.mislucas.model.game.Game;
import org.mislucas.model.game.GamePhase;
import org.mislucas.model.game.JarType;
import org.mislucas.model.game.Money;

class AllocationControllerTest {
    @Test
    void rejectsInvalidAllowanceWithoutChangingTheGameAndAcceptsRetry() {
        Game game = new Game(Scenario.TIGHT, Goal.HEADPHONES);
        AllocationController controller = new AllocationController(game);
        assertThrows(IllegalArgumentException.class, () -> controller.allocate(money(0), money(1_000), money(0)));
        assertEquals(GamePhase.AWAITING_ALLOCATION, game.phase());
        assertEquals(money(0), game.balance(JarType.GOAL));

        controller.allocate(money(6_000), money(3_000), money(1_000));
        assertEquals(GamePhase.AWAITING_FIXED_EXPENSE, game.phase());
        assertEquals(money(3_000), game.balance(JarType.GOAL));
        assertThrows(IllegalStateException.class, () -> controller.allocate(money(0), money(10_000), money(0)));
    }

    @Test
    void allocatesOpportunityThroughTheSameController() {
        Game game = new Game(Scenario.TIGHT, Goal.HEADPHONES, List.of(CardKind.OPPORTUNITY,
                CardKind.WANT_1, CardKind.WANT_2, CardKind.WANT_3, CardKind.NEED,
                CardKind.EMERGENCY_1, CardKind.EMERGENCY_2, CardKind.QUIET_WEEK));
        AllocationController controller = new AllocationController(game);
        controller.allocate(money(6_000), money(4_000), money(0));
        game.chargeFixedExpense();
        game.revealCard();
        assertEquals(GamePhase.AWAITING_OPPORTUNITY_ALLOCATION, game.phase());
        assertThrows(IllegalArgumentException.class, () -> controller.allocate(money(0), money(1_000), money(0)));
        assertEquals(money(4_000), game.balance(JarType.GOAL));
        controller.allocate(money(0), money(5_000), money(5_000));
        assertEquals(GamePhase.AWAITING_WEEK_END, game.phase());
        assertEquals(money(9_000), game.balance(JarType.GOAL));
        assertEquals(money(5_000), game.balance(JarType.CUSHION));
    }

    private static Money money(int pesos) {
        return new Money(pesos);
    }
}
