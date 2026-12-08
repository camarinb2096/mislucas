package org.mislucas.controller;

import java.util.Objects;
import java.text.NumberFormat;
import java.util.Locale;
import org.mislucas.model.events.Card;
import org.mislucas.model.game.Game;
import org.mislucas.model.game.JarType;
import org.mislucas.model.game.Money;
import org.mislucas.model.rules.CreditPlan;
import org.mislucas.model.rules.Debt;
import org.mislucas.model.rules.MandatoryPayment;

/** Coordinates weekly actions while the game owns their rules and state. */
public final class WeeklyActionsController {
    private final Game game;
    private Card card;
    private Money shortfall = new Money(0);
    private String feedback = "";
    private int summaryWeek;

    /** Creates a controller for the active game.
     * @param game the active game
     */
    public WeeklyActionsController(Game game) {
        this.game = Objects.requireNonNull(game, "game");
    }

    /** Returns the current card.
     * @return the card revealed during this week, if any
     */
    public Card card() { return card; }

    /** Returns the pending shortfall.
     * @return the amount awaiting financing
     */
    public Money shortfall() { return shortfall; }

    /** Returns the last action's feedback.
     * @return the feedback for the last action
     */
    public String feedback() { return feedback; }

    /**
     * Returns the completed week awaiting acknowledgement.
     * @return the completed week, or zero if no summary is pending
     */
    public int summaryWeek() { return summaryWeek; }

    /** Allows the next phase to be displayed after the weekly summary. */
    public void acknowledgeSummary() { summaryWeek = 0; }

    /** Collects installments and reports how much was paid. */
    public void collectInstallments() {
        int before = game.outstandingDebt().pesos();
        int spending = game.balance(JarType.SPENDING).pesos();
        int cushion = game.balance(JarType.CUSHION).pesos();
        Money goalPaid = game.collectInstallments();
        int paid = before - game.outstandingDebt().pesos();
        feedback = "Cuotas pagadas: " + pesos(paid) + ". Para gastar: "
                + pesos(spending - game.balance(JarType.SPENDING).pesos()) + ", Colchón: "
                + pesos(cushion - game.balance(JarType.CUSHION).pesos()) + ", Mi meta: "
                + pesos(goalPaid.pesos()) + ". Deuda pendiente: " + pesos(game.outstandingDebt().pesos()) + ".";
    }

    /** Pays the fixed expense. */
    public void chargeFixedExpense() {
        applyPayment("Gasto fijo", game.scenario().getFixedExpense(), game.chargeFixedExpense());
    }

    /** Reveals and retains the card for the current view. */
    public void revealCard() {
        card = game.revealCard();
        feedback = switch (card.getType()) {
            case OPPORTUNITY -> "Oportunidad: recibiste " + pesos(card.getAmount()) + " adicionales para repartir.";
            case QUIET_WEEK -> "Semana tranquila: esta tarjeta no tiene ningún efecto.";
            default -> "Tarjeta: " + card.getKind().getDisplayName() + ".";
        };
    }

    /** Resolves the player's purchase decision.
     * @param accept whether the player accepts the purchase
     */
    public void decideWant(boolean accept) {
        boolean purchased = game.decideWant(accept);
        feedback = purchased ? "Compra realizada."
                : accept ? "No hay suficiente dinero en Para gastar. No se realizó la compra."
                : "Decidiste no comprar.";
    }

    /** Pays the revealed need or emergency. */
    public void payMandatoryCard() {
        applyPayment(card.getKind().getDisplayName(), card.getAmount(), game.payMandatoryCard());
    }

    /**
     * Finances the pending shortfall and retains the returned schedule.
     * @param plan the selected payment plan
     */
    public void finance(CreditPlan plan) {
        Debt debt = game.financeShortfall(plan);
        StringBuilder message = new StringBuilder("Financiado: ").append(pesos(debt.principal().pesos()))
                .append(". Interés: ").append(pesos(debt.interest().pesos())).append(".");
        debt.installments().forEach(installment -> message.append(" Semana ").append(installment.dueWeek())
                .append(": ").append(pesos(installment.amount().pesos())).append("."));
        shortfall = new Money(0);
        feedback = message.toString();
    }

    /** Closes the week, reporting the credited return. */
    public void finishWeek() {
        int closedWeek = game.week();
        int before = game.totalReturns().pesos();
        game.finishWeek();
        int credited = game.totalReturns().pesos() - before;
        summaryWeek = closedWeek;
        feedback = closedWeek == 4 || closedWeek == 8
                ? "Rendimientos acreditados: " + pesos(credited) + "." : "Semana finalizada.";
        card = null;
    }

    private void applyPayment(String name, int amount, MandatoryPayment payment) {
        shortfall = payment.shortfall();
        feedback = name + ": " + pesos(amount) + ". Pagado: " + pesos(amount - shortfall.pesos())
                + ", de los cuales " + pesos(payment.paidFromGoal().pesos())
                + " salieron de Mi meta. Faltante: " + pesos(shortfall.pesos()) + ".";
    }

    private static String pesos(int amount) {
        return "COP " + NumberFormat.getIntegerInstance(Locale.forLanguageTag("es-CO")).format(amount);
    }
}
