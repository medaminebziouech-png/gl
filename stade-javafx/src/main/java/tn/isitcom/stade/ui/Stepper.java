package tn.isitcom.stade.ui;

import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;

/** Indicateur d'étapes du parcours de réservation : 1 Créneau, 2 Options, 3 Paiement, 4 Confirmation. */
public final class Stepper extends HBox {
    public Stepper(int current) {
        super(36);
        String[] names = {"Créneau", "Options", "Paiement", "Confirmation"};
        for (int i = 0; i < names.length; i++) {
            int n = i + 1;
            boolean done = current > n || current == 4;
            Label num = new Label(done ? "✓" : String.valueOf(n));
            HBox circle = new HBox(num);
            circle.setAlignment(Pos.CENTER);
            circle.getStyleClass().add("step-num");
            Label name = new Label(names[i]);
            name.getStyleClass().add("step-label");
            HBox item = new HBox(10, circle, name);
            item.setAlignment(Pos.CENTER_LEFT);
            if (current == n && current != 4) item.getStyleClass().add("step-cur");
            else if (done) item.getStyleClass().add("step-done");
            getChildren().add(item);
        }
    }
}
