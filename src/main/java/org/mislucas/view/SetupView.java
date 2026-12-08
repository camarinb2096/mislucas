package org.mislucas.view;

import java.text.NumberFormat;
import java.util.Locale;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.util.StringConverter;
import org.mislucas.controller.SetupController;
import org.mislucas.model.config.Goal;
import org.mislucas.model.config.Scenario;

/** Setup screen for choosing a scenario and savings goal. */
public final class SetupView extends VBox {
    private final ComboBox<Scenario> scenarios = new ComboBox<>();
    private final ComboBox<Goal> goals = new ComboBox<>();
    private final Label allowance = new Label();
    private final Label price = new Label();
    private final NumberFormat pesos = NumberFormat.getIntegerInstance(Locale.forLanguageTag("es-CO"));

    /**
     * Creates the setup screen.
     * @param controller receives the selected configuration
     */
    public SetupView(SetupController controller) {
        setAlignment(Pos.CENTER);
        setPadding(new Insets(32));
        setSpacing(14);
        setMaxWidth(440);
        getStyleClass().add("setup");

        Label title = new Label("Mis Lucas");
        title.getStyleClass().add("title");
        Label intro = new Label("Elige tus recursos y la meta para tu partida.");
        intro.setWrapText(true);
        Label scenarioLabel = new Label("Escenario");
        scenarioLabel.setLabelFor(scenarios);
        Label goalLabel = new Label("Meta de ahorro");
        goalLabel.setLabelFor(goals);
        scenarios.getItems().setAll(Scenario.values());
        goals.getItems().setAll(Goal.values());
        scenarios.setConverter(new StringConverter<>() {
            @Override public String toString(Scenario value) {
                return value == null ? "" : value.getSpanishName();
            }
            @Override public Scenario fromString(String value) { return null; }
        });
        goals.setConverter(new StringConverter<>() {
            @Override public String toString(Goal value) {
                return value == null ? "" : value.getDisplayName();
            }
            @Override public Goal fromString(String value) { return null; }
        });
        scenarios.setMaxWidth(Double.MAX_VALUE);
        goals.setMaxWidth(Double.MAX_VALUE);
        scenarios.valueProperty().addListener((observable, oldValue, newValue) -> updateAmounts());
        goals.valueProperty().addListener((observable, oldValue, newValue) -> updateAmounts());
        scenarios.setValue(Scenario.TIGHT);
        goals.setValue(Goal.HEADPHONES);

        Button start = new Button("Empezar partida");
        start.setDefaultButton(true);
        start.setOnAction(event -> controller.start(scenarios.getValue(), goals.getValue()));
        start.disableProperty().bind(scenarios.valueProperty().isNull().or(goals.valueProperty().isNull()));
        start.getStyleClass().add("start-button");
        getChildren().addAll(title, intro, scenarioLabel, scenarios, allowance, goalLabel, goals, price, start);
    }

    private void updateAmounts() {
        Scenario scenario = scenarios.getValue();
        Goal goal = goals.getValue();
        allowance.setText(scenario == null ? "" : "Mesada semanal: COP " + pesos.format(scenario.getWeeklyAllowance()));
        price.setText(scenario == null || goal == null ? "" : "Precio de la meta: COP " + pesos.format(goal.getPrice(scenario)));
    }
}
