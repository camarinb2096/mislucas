package org.mislucas.controller;

import java.text.NumberFormat;
import java.util.Locale;
import java.util.Objects;
import org.mislucas.model.config.Goal;
import org.mislucas.model.config.Scenario;
import org.mislucas.model.game.Money;
import org.mislucas.model.result.GameResult;

/** Formats completed-game values for the result screen. */
public final class ResultPresenter {
    private final GameResult result;
    private final Goal goal;
    private final Scenario scenario;
    private final Money returns;

    /**
     * Creates a presenter for the outcome and the selected game configuration.
     *
     * @param result final outcome supplied by the model
     * @param goal the selected goal
     * @param scenario the selected scenario
     * @param returns total returns credited during the game
     */
    public ResultPresenter(GameResult result, Goal goal, Scenario scenario, Money returns) {
        this.result = Objects.requireNonNull(result, "result");
        this.goal = Objects.requireNonNull(goal, "goal");
        this.scenario = Objects.requireNonNull(scenario, "scenario");
        this.returns = Objects.requireNonNull(returns, "returns");
    }

    /** Returns the overall outcome text.
     * @return victory or defeat in Spanish
     */
    public String outcome() {
        return result.victory() ? "¡Ganaste!" : "La partida terminó sin victoria";
    }

    /** Returns the selected goal and its price.
     * @return the localized goal and price
     */
    public String goal() {
        return goal.getDisplayName() + " · " + pesos(goal.getPrice(scenario));
    }

    /** Returns the goal status.
     * @return whether the goal was met
     */
    public String goalStatus() {
        return result.goalMet() ? "Alcanzada" : "No alcanzada";
    }

    /** Returns the final Spending balance.
     * @return the formatted balance
     */
    public String spending() { return pesos(result.spending().pesos()); }

    /** Returns the final Goal balance.
     * @return the formatted balance
     */
    public String goalBalance() { return pesos(result.goal().pesos()); }

    /** Returns the final Cushion balance.
     * @return the formatted balance
     */
    public String cushion() { return pesos(result.cushion().pesos()); }

    /** Returns the remaining debt.
     * @return the outstanding debt as a nonpositive amount
     */
    public String debt() { return pesos(result.remainingDebtPesos()); }

    /** Returns the final net balance.
     * @return the formatted net balance
     */
    public String netBalance() { return pesos(result.netBalancePesos()); }

    /** Returns the earned stars.
     * @return the star rating
     */
    public String stars() { return result.stars() + " de 3"; }

    /** Returns the savings percentage.
     * @return the percentage with two decimals
     */
    public String savings() {
        NumberFormat number = NumberFormat.getNumberInstance(Locale.forLanguageTag("es-CO"));
        number.setMinimumFractionDigits(2);
        number.setMaximumFractionDigits(2);
        return number.format(result.savingsPercentage()) + " %";
    }

    /** Returns the total returns credited.
     * @return the formatted returns
     */
    public String returns() { return pesos(returns.pesos()); }

    private static String pesos(long amount) {
        return "COP " + NumberFormat.getIntegerInstance(Locale.forLanguageTag("es-CO")).format(amount);
    }
}
