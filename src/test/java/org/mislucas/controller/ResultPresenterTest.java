package org.mislucas.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mislucas.model.config.Goal;
import org.mislucas.model.config.Scenario;
import org.mislucas.model.game.Game;
import org.mislucas.model.game.GamePhase;
import org.mislucas.model.game.JarType;
import org.mislucas.model.game.Money;
import org.mislucas.model.result.GameResult;

class ResultPresenterTest {
    @Test
    void formatsVictoryWithTheSelectedGoalAndActualIndicators() {
        GameResult result = new GameResult(new Money(1_000), new Money(42_000), new Money(10_200),
                0, 53_200, true, true, 3, new BigDecimal("58.52"));
        ResultPresenter presenter = new ResultPresenter(result, Goal.CLASS_TRIP, Scenario.TIGHT, new Money(1_200));
        assertEquals("¡Ganaste!", presenter.outcome());
        assertEquals("Viaje de curso · COP 42.000", presenter.goal());
        assertEquals("Alcanzada", presenter.goalStatus());
        assertEquals("COP 1.000", presenter.spending());
        assertEquals("COP 42.000", presenter.goalBalance());
        assertEquals("COP 10.200", presenter.cushion());
        assertEquals("COP 0", presenter.debt());
        assertEquals("COP 53.200", presenter.netBalance());
        assertEquals("3 de 3", presenter.stars());
        assertEquals("58,52 %", presenter.savings());
        assertEquals("COP 1.200", presenter.returns());
    }

    @Test
    void formatsDefeatAndSignedRemainingDebtSeparately() {
        GameResult result = new GameResult(new Money(0), new Money(0), new Money(0),
                -2_000, -2_000, false, false, 0, new BigDecimal("0.00"));
        ResultPresenter presenter = new ResultPresenter(result, Goal.HEADPHONES, Scenario.TIGHT, new Money(0));
        assertEquals("La partida terminó sin victoria", presenter.outcome());
        assertEquals("No alcanzada", presenter.goalStatus());
        assertEquals("COP -2.000", presenter.debt());
        assertEquals("COP -2.000", presenter.netBalance());
        assertEquals("0 de 3", presenter.stars());
        assertEquals("0,00 %", presenter.savings());
    }

    @Test
    void reportsDefeatWhenTheGoalWasNotReachedDespitePositiveNetBalance() {
        GameResult result = new GameResult(new Money(2_000), new Money(29_999), new Money(0),
                0, 31_999, false, false, 0, new BigDecimal("33.33"));
        ResultPresenter presenter = new ResultPresenter(result, Goal.HEADPHONES, Scenario.TIGHT, new Money(0));
        assertEquals("No alcanzada", presenter.goalStatus());
        assertEquals("La partida terminó sin victoria", presenter.outcome());
    }

    @Test
    void startingAgainCreatesANewGameWithEmptyJarsAndSelectedConfiguration() {
        List<Game> games = new ArrayList<>();
        SetupController setup = new SetupController(games::add);
        setup.start(Scenario.TIGHT, Goal.HEADPHONES);
        games.get(0).allocateAllowance(new Money(0), new Money(10_000), new Money(0));
        setup.start(Scenario.MEDIUM, Goal.SNEAKERS);
        Game fresh = games.get(1);
        assertNotSame(games.get(0), fresh);
        assertEquals(Scenario.MEDIUM, fresh.scenario());
        assertEquals(Goal.SNEAKERS, fresh.goal());
        assertEquals(1, fresh.week());
        assertEquals(GamePhase.AWAITING_ALLOCATION, fresh.phase());
        assertEquals(new Money(0), fresh.balance(JarType.SPENDING));
        assertEquals(new Money(0), fresh.balance(JarType.GOAL));
        assertEquals(new Money(0), fresh.balance(JarType.CUSHION));
        assertThrows(IllegalStateException.class, fresh::result);
    }
}
