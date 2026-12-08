package org.mislucas.model.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.mislucas.model.config.Goal;
import org.mislucas.model.config.Scenario;
import org.mislucas.model.events.CardKind;
import org.mislucas.model.result.GameResult;
import org.mislucas.model.rules.CreditPlan;
import org.mislucas.model.rules.Debt;
import org.mislucas.model.rules.MandatoryPayment;

class GoalBalanceIntegrationTest {
    private static final List<CardKind> LATE_OPPORTUNITY = List.of(CardKind.EMERGENCY_2, CardKind.EMERGENCY_1,
            CardKind.NEED, CardKind.WANT_1, CardKind.WANT_2, CardKind.WANT_3,
            CardKind.QUIET_WEEK, CardKind.OPPORTUNITY);
    private static final List<CardKind> EARLY_OPPORTUNITY = List.of(CardKind.OPPORTUNITY, CardKind.WANT_1,
            CardKind.WANT_2, CardKind.WANT_3, CardKind.QUIET_WEEK, CardKind.NEED,
            CardKind.EMERGENCY_1, CardKind.EMERGENCY_2);

    @ParameterizedTest
    @MethodSource("allGoals")
    void reachesEachGoalWithThreeStarsInAFullGame(Scenario scenario, Goal goal) {
        Game game = new Game(scenario, goal, LATE_OPPORTUNITY);
        int scale = scenario.getWeeklyAllowance() / 10_000;
        int[][] allocations = {{10, 0, 0}, {10, 0, 0}, {10, 0, 0}, {2, 8, 0},
                {6, 4, 0}, {0, 10, 0}, {0, 0, 10}, {0, 10, 0}};
        int principal = 0;
        for (int week = 1; week <= 8; week++) {
            int[] allocation = allocations[week - 1];
            game.allocateAllowance(money(allocation[0], scale), money(allocation[1], scale), money(allocation[2], scale));
            if (game.phase() == GamePhase.AWAITING_INSTALLMENTS) {
                assertEquals(new Money(0), game.collectInstallments());
            }
            if (game.phase() == GamePhase.AWAITING_FIXED_EXPENSE) {
                assertEquals(new Money(0), game.chargeFixedExpense().paidFromGoal());
            }
            game.revealCard();
            switch (game.phase()) {
                case AWAITING_WANT_DECISION -> game.decideWant(false);
                case AWAITING_MANDATORY_PAYMENT -> {
                    MandatoryPayment payment = game.payMandatoryCard();
                    assertEquals(new Money(0), payment.paidFromGoal());
                    if (game.phase() == GamePhase.AWAITING_FINANCING) {
                        Debt debt = game.financeShortfall(CreditPlan.ONE_INSTALLMENT);
                        principal += debt.principal().pesos();
                        assertEquals(new Money(0), debt.interest());
                    }
                }
                case AWAITING_OPPORTUNITY_ALLOCATION ->
                        game.allocateOpportunity(money(0, scale), money(10, scale), money(0, scale));
                default -> { }
            }
            game.finishWeek();
        }
        GameResult result = game.result();
        assertEquals(12_000 * scale, principal);
        assertEquals(new Money(0), game.outstandingDebt());
        assertEquals(0, result.remainingDebtPesos());
        assertTrue(result.goal().pesos() >= goal.getPrice(scenario));
        assertTrue(result.cushion().pesos() >= scenario.getWeeklyAllowance());
        assertEquals(3, result.stars());
        assertTrue(result.victory());
        assertTrue(game.totalReturns().pesos() > 0);
    }

    @ParameterizedTest
    @EnumSource(Scenario.class)
    void reachesTheHighestGoalAfterFinancingWithInterestAndUsingGoal(Scenario scenario) {
        Game game = new Game(scenario, Goal.CLASS_TRIP, LATE_OPPORTUNITY);
        int scale = scenario.getWeeklyAllowance() / 10_000;
        int[][] allocations = {{10, 0, 0}, {10, 0, 0}, {10, 0, 0}, {2, 8, 0},
                {6, 4, 0}, {0, 10, 0}, {0, 0, 10}, {0, 10, 0}};
        int interest = 0;
        boolean usedGoal = false;
        for (int week = 1; week <= 8; week++) {
            int[] allocation = allocations[week - 1];
            game.allocateAllowance(money(allocation[0], scale), money(allocation[1], scale), money(allocation[2], scale));
            if (game.phase() == GamePhase.AWAITING_INSTALLMENTS) {
                usedGoal |= game.collectInstallments().pesos() > 0;
            }
            if (game.phase() == GamePhase.AWAITING_FIXED_EXPENSE) {
                usedGoal |= game.chargeFixedExpense().paidFromGoal().pesos() > 0;
            }
            game.revealCard();
            switch (game.phase()) {
                case AWAITING_WANT_DECISION -> game.decideWant(false);
                case AWAITING_MANDATORY_PAYMENT -> {
                    usedGoal |= game.payMandatoryCard().paidFromGoal().pesos() > 0;
                    if (game.phase() == GamePhase.AWAITING_FINANCING) {
                        interest += game.financeShortfall(CreditPlan.TWO_INSTALLMENTS).interest().pesos();
                    }
                }
                case AWAITING_OPPORTUNITY_ALLOCATION ->
                        game.allocateOpportunity(money(0, scale), money(10, scale), money(0, scale));
                default -> { }
            }
            game.finishWeek();
        }
        assertEquals(switch (scenario) {
            case TIGHT -> 932;
            case MEDIUM -> 1_863;
            case COMFORTABLE -> 3_726;
        }, interest);
        assertTrue(usedGoal);
        assertEquals(new Money(0), game.outstandingDebt());
        assertTrue(game.result().victory());
        assertEquals(1, game.result().stars());
    }

    @ParameterizedTest
    @EnumSource(Scenario.class)
    void reachesHighestGoalWithThreeStarsWhenOpportunityAppearsFirst(Scenario scenario) {
        Game game = new Game(scenario, Goal.CLASS_TRIP, EARLY_OPPORTUNITY);
        int scale = scenario.getWeeklyAllowance() / 10_000;
        int[][] allocations = {{8, 1, 1}, {3, 5, 2}, {1, 3, 6}, {0, 10, 0},
                {4, 6, 0}, {1, 6, 3}, {0, 4, 6}, {1, 5, 4}};
        for (int week = 1; week <= 8; week++) {
            int[] allocation = allocations[week - 1];
            game.allocateAllowance(money(allocation[0], scale), money(allocation[1], scale), money(allocation[2], scale));
            if (game.phase() == GamePhase.AWAITING_FIXED_EXPENSE) {
                assertEquals(new Money(0), game.chargeFixedExpense().paidFromGoal());
            }
            game.revealCard();
            switch (game.phase()) {
                case AWAITING_WANT_DECISION -> game.decideWant(false);
                case AWAITING_MANDATORY_PAYMENT -> {
                    MandatoryPayment payment = game.payMandatoryCard();
                    assertEquals(new Money(0), payment.paidFromGoal());
                    assertEquals(new Money(0), payment.shortfall());
                }
                case AWAITING_OPPORTUNITY_ALLOCATION ->
                        game.allocateOpportunity(money(1, scale), money(1, scale), money(8, scale));
                default -> { }
            }
            game.finishWeek();
        }
        assertEquals(new Money(0), game.outstandingDebt());
        assertTrue(game.result().victory());
        assertEquals(3, game.result().stars());
        assertTrue(game.result().cushion().pesos() >= scenario.getWeeklyAllowance());
    }

    private static Stream<Arguments> allGoals() {
        return Stream.of(Scenario.values()).flatMap(scenario -> Stream.of(Goal.values())
                .map(goal -> Arguments.of(scenario, goal)));
    }

    private static Money money(int thousands, int scale) {
        return new Money(thousands * 1_000 * scale);
    }
}
