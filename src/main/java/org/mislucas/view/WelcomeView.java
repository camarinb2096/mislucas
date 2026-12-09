package org.mislucas.view;

import java.util.Objects;
import javafx.geometry.Insets;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.VBox;

/** Introduces the educational game before the player configures a match. */
public final class WelcomeView extends ScrollPane {
    /** Creates the introduction and opens setup when the player is ready.
     * @param onStart navigates to the game configuration
     */
    public WelcomeView(Runnable onStart) {
        Objects.requireNonNull(onStart, "onStart");
        VBox content = new VBox(12);
        content.setPadding(new Insets(24));
        content.getStyleClass().add("dashboard");
        Label title = new Label("Bienvenido a Mis Lucas");
        title.getStyleClass().add("title");
        title.setWrapText(true);
        content.getChildren().add(title);
        content.getChildren().add(paragraph("Aprende a tomar decisiones financieras: administra tu dinero, "
                + "ahorra para una meta y prepárate para imprevistos. Es una simulación, no dinero real."));
        content.getChildren().add(paragraph("Tu partida dura 8 semanas. Elige un escenario con una mesada "
                + "y una meta de ahorro; después reparte tus ingresos entre tres frascos:"));
        content.getChildren().add(paragraph("• Para gastar: compras y gastos.\n"
                + "• Mi meta: ahorro para alcanzar tu objetivo.\n"
                + "• Colchón: reserva para emergencias."));
        content.getChildren().add(paragraph("Cada semana enfrentarás gastos y una tarjeta: puede traer "
                + "una compra opcional, una necesidad, una emergencia, una oportunidad o una semana tranquila. "
                + "Si no alcanza para un gasto obligatorio, tendrás que financiar el faltante."));
        content.getChildren().add(paragraph("Al terminar, revisa tu meta, tus saldos, la deuda y las estrellas "
                + "obtenidas. Tus decisiones durante las ocho semanas determinan el resultado."));
        Button start = new Button("Comenzar juego");
        start.getStyleClass().add("start-button");
        start.setOnAction(event -> onStart.run());
        content.getChildren().add(start);
        setFitToWidth(true);
        setHbarPolicy(ScrollBarPolicy.NEVER);
        setContent(content);
    }

    private static Label paragraph(String text) {
        Label label = new Label(text);
        label.setWrapText(true);
        label.setMaxWidth(760);
        return label;
    }
}
