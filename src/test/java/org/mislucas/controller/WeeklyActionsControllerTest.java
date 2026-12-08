package org.mislucas.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.mislucas.model.config.Goal;
import org.mislucas.model.config.Scenario;
import org.mislucas.model.events.CardKind;
import org.mislucas.model.game.Game;
import org.mislucas.model.game.GamePhase;
import org.mislucas.model.game.Money;
import org.mislucas.model.rules.CreditPlan;

class WeeklyActionsControllerTest {
    @Test
    void financesFixedExpenseAndReportsInstallmentPaymentFromActualBalances() {
        Game game = game(CardKind.NEED);
        WeeklyActionsController actions = new WeeklyActionsController(game);
        game.allocateAllowance(money(10_000), money(0), money(0));
        actions.chargeFixedExpense();
        actions.revealCard();
        actions.payMandatoryCard();
        assertEquals(GamePhase.AWAITING_FINANCING, game.phase());
        assertEquals(money(4_000), actions.shortfall());
        actions.finance(CreditPlan.TWO_INSTALLMENTS);
        assertTrue(actions.feedback().contains("COP 400"));
        assertTrue(actions.feedback().contains("Semana 2: COP 2.200"));
        actions.finishWeek();

        game.allocateAllowance(money(3_000), money(7_000), money(0));
        actions.collectInstallments();
        assertEquals(money(2_200), game.outstandingDebt());
        assertTrue(actions.feedback().contains("Para gastar: COP 2.200"));
        assertTrue(actions.feedback().contains("Mi meta: COP 0"));
    }

    @Test
    void preservesCardAndPhaseWhenAnActionIsRejected() {
        Game game = game(CardKind.WANT_1);
        WeeklyActionsController actions = new WeeklyActionsController(game);
        game.allocateAllowance(money(6_000), money(4_000), money(0));
        actions.chargeFixedExpense();
        actions.revealCard();
        assertThrows(IllegalStateException.class, actions::payMandatoryCard);
        assertEquals(CardKind.WANT_1, actions.card().getKind());
        assertEquals(GamePhase.AWAITING_WANT_DECISION, game.phase());
        actions.decideWant(true);
        assertTrue(actions.feedback().contains("No hay suficiente"));
        assertEquals(GamePhase.AWAITING_WEEK_END, game.phase());
    }

    @Test
    void retainsWeeklySummaryAndFinalReturnUntilAcknowledged() {
        Game game = game(CardKind.OPPORTUNITY);
        WeeklyActionsController actions = new WeeklyActionsController(game);
        for (int week = 1; week <= 8; week++) {
            game.allocateAllowance(money(0), money(10_000), money(0));
            if (game.phase() == GamePhase.AWAITING_INSTALLMENTS) {
                actions.collectInstallments();
            }
            if (game.phase() == GamePhase.AWAITING_FIXED_EXPENSE) {
                actions.chargeFixedExpense();
                if (game.phase() == GamePhase.AWAITING_FINANCING) {
                    actions.finance(CreditPlan.ONE_INSTALLMENT);
                }
            }
            actions.revealCard();
            if (actions.card().getKind() == CardKind.OPPORTUNITY) {
                assertTrue(actions.feedback().contains("COP 10.000 adicionales"));
            }
            if (actions.card().getKind() == CardKind.QUIET_WEEK) {
                assertTrue(actions.feedback().contains("ningún efecto"));
            }
            switch (game.phase()) {
                case AWAITING_WANT_DECISION -> actions.decideWant(false);
                case AWAITING_MANDATORY_PAYMENT -> {
                    actions.payMandatoryCard();
                    if (game.phase() == GamePhase.AWAITING_FINANCING) {
                        actions.finance(CreditPlan.ONE_INSTALLMENT);
                    }
                }
                case AWAITING_OPPORTUNITY_ALLOCATION -> game.allocateOpportunity(money(0), money(10_000), money(0));
                default -> { }
            }
            actions.finishWeek();
            assertEquals(week, actions.summaryWeek());
            if (week == 4 || week == 8) {
                assertTrue(actions.feedback().contains("Rendimientos acreditados: COP"));
            }
            if (week == 8) {
                assertEquals(GamePhase.FINISHED, game.phase());
                assertTrue(game.totalReturns().pesos() > 0);
            }
            actions.acknowledgeSummary();
            assertEquals(0, actions.summaryWeek());
        }
    }

    @Test
    void singleInstallmentReportsNoInterestAndTheFollowingWeek() {
        Game game = game(CardKind.NEED);
        WeeklyActionsController actions = new WeeklyActionsController(game);
        game.allocateAllowance(money(10_000), money(0), money(0));
        actions.chargeFixedExpense();
        actions.revealCard();
        actions.payMandatoryCard();
        assertEquals(money(4_000), actions.shortfall());
        actions.finance(CreditPlan.ONE_INSTALLMENT);
        assertEquals(money(4_000), game.outstandingDebt());
        assertTrue(actions.feedback().contains("Interés: COP 0"));
        assertTrue(actions.feedback().contains("Semana 2: COP 4.000"));
    }

    private static Game game(CardKind first) {
        List<CardKind> remaining = new java.util.ArrayList<>(List.of(CardKind.values()));
        remaining.remove(first);
        remaining.add(0, first);
        return new Game(Scenario.TIGHT, Goal.HEADPHONES, remaining);
    }

    private static Money money(int amount) { return new Money(amount); }
}
