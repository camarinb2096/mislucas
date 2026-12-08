package org.mislucas.view;

import java.util.function.Consumer;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import org.mislucas.controller.AllocationController;
import org.mislucas.model.game.Money;

/** Reusable form for a weekly allowance or opportunity. */
public final class IncomeAllocationView extends VBox {
    private final TextField spending = new TextField("0");
    private final TextField goal = new TextField("0");
    private final TextField cushion = new TextField("0");
    private final Label remaining = new Label();
    private final Label feedback = new Label();
    private final int incomePesos;
    private final AllocationController controller;

    /**
     * Creates a form bound to the current game's allocation phase.
     *
     * @param incomeLabel describes the source of this income in Spanish
     * @param incomePesos income available to distribute
     * @param controller applies the allocation through the model
     * @param onSuccess refreshes the containing screen after a valid allocation
     */
    public IncomeAllocationView(String incomeLabel, int incomePesos, AllocationController controller, Runnable onSuccess) {
        this.incomePesos = incomePesos;
        this.controller = controller;
        setSpacing(10);
        setPadding(new Insets(16));
        getStyleClass().add("allocation");
        Label heading = new Label(incomeLabel + ": " + WeeklyDashboardView.formatPesos(incomePesos));
        heading.setWrapText(true);
        heading.getStyleClass().add("section-title");
        Label help = new Label("Usa pesos enteros en cantidades de 1.000 y reparte todo el ingreso.");
        help.setWrapText(true);
        GridPane fields = new GridPane();
        fields.setHgap(12);
        fields.setVgap(8);
        addField(fields, "Para gastar", "Para gastos y compras.", spending, 0);
        addField(fields, "Mi meta", "Ahorro acumulado para tu objetivo elegido.", goal, 1);
        addField(fields, "Colchón", "Reserva para emergencias.", cushion, 2);
        Consumer<TextField> listen = field -> field.textProperty().addListener((observable, oldValue, newValue) -> updateRemaining());
        listen.accept(spending);
        listen.accept(goal);
        listen.accept(cushion);
        feedback.setWrapText(true);
        feedback.getStyleClass().add("feedback");
        Button submit = new Button("Confirmar reparto");
        submit.getStyleClass().add("start-button");
        submit.setOnAction(event -> submit(onSuccess));
        getChildren().addAll(heading, help, fields, remaining, feedback, submit);
        updateRemaining();
    }

    private static void addField(GridPane fields, String name, String description, TextField field, int row) {
        Label label = new Label(name);
        label.setLabelFor(field);
        Label hint = new Label(description);
        hint.setWrapText(true);
        hint.getStyleClass().add("allocation-hint");
        field.setAccessibleText(name + " en pesos. " + description);
        VBox fieldDescription = new VBox(2, label, hint);
        fields.add(fieldDescription, 0, row);
        fields.add(field, 1, row);
    }

    private void updateRemaining() {
        try {
            long total = (long) parse(spending) + parse(goal) + parse(cushion);
            long difference = incomePesos - total;
            remaining.setText(difference >= 0
                    ? "Por repartir: " + WeeklyDashboardView.formatPesos(difference)
                    : "Exceso repartido: " + WeeklyDashboardView.formatPesos(-difference));
        } catch (NumberFormatException exception) {
            remaining.setText("Ingresa cantidades enteras para calcular el saldo por repartir.");
        }
    }

    private void submit(Runnable onSuccess) {
        try {
            Money spendingAmount = new Money(parse(spending));
            Money goalAmount = new Money(parse(goal));
            Money cushionAmount = new Money(parse(cushion));
            controller.allocate(spendingAmount, goalAmount, cushionAmount);
        } catch (NumberFormatException exception) {
            feedback.setText("Ingresa cantidades enteras válidas en pesos, sin separadores.");
            return;
        } catch (IllegalArgumentException exception) {
            feedback.setText("Revisa que las cantidades no sean negativas, estén en múltiplos de 1.000 y sumen el ingreso.");
            return;
        } catch (ArithmeticException exception) {
            feedback.setText("El reparto supera el saldo máximo permitido.");
            return;
        } catch (IllegalStateException exception) {
            feedback.setText("En este momento no hay ingresos pendientes por repartir.");
            return;
        }
        feedback.setText("");
        onSuccess.run();
    }

    private static int parse(TextField field) {
        return Integer.parseInt(field.getText().trim());
    }
}
